package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.block.GeneratorBlock;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.energy.GeneratorEnergyStorage;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitSounds;
import com.scarasol.zombiekit.inventory.GeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class GeneratorBlockEntity extends BlockEntity implements MenuProvider, GeoBlockEntity {

    private static final RawAnimation RUNNING = RawAnimation.begin().thenLoop("animation.generator.running");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final GeneratorEnergyStorage energyStorage = new GeneratorEnergyStorage(
            () -> level == null ? 0 : level.getGameTime(),
            () -> enabled() && level instanceof ServerLevel && !isRemoved(), this::setChanged);
    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);
    private final ItemStackHandler fuelSlot = new ItemStackHandler(2) {
        @Override
        public int getSlotLimit(int slot) {
            return 512;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(ZombieKitItems.ALCOHOL.get());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty())
                return ItemStack.EMPTY;
            if (slot < 0 || slot >= getSlots())
                throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + getSlots() + ")");
            if (!isItemValid(slot, stack))
                return stack;

            ItemStack existing = getStackInSlot(slot);
            int currentCount = existing.isEmpty() ? 0 : existing.getCount();
            if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(existing, stack))
                return stack;

            int accepted = Math.min(stack.getCount(), getSlotLimit(slot) - currentCount);
            if (accepted <= 0)
                return stack;
            if (!simulate) {
                ItemStack result = existing.isEmpty() ? stack.copy() : existing.copy();
                result.setCount(currentCount + accepted);
                setStackInSlot(slot, result);
            }
            if (accepted == stack.getCount())
                return ItemStack.EMPTY;
            ItemStack remainder = stack.copy();
            remainder.shrink(accepted);
            return remainder;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final List<BlockPos> wirelessBlocks = new ArrayList<>();
    private final List<UUID> wirelessLamps = new ArrayList<>();
    private long lastRefresh = Long.MIN_VALUE;
    private int receiverOffset;
    private int wirelessTargets;
    private boolean enabled;
    private int burnTime;
    private int generation;
    private int soundTicks;

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ZombieKitBlockEntities.GENERATOR.get(), pos, state);
    }

    public boolean enabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
        lastRefresh = Long.MIN_VALUE;
        setChanged();
    }

    public ItemStackHandler getFuelSlot() {
        return fuelSlot;
    }

    public int getEnergy() {
        return energyStorage.getEnergyStored();
    }

    public int getMaxEnergy() {
        return energyStorage.getMaxEnergyStored();
    }

    public int getBurnTime() {
        return burnTime;
    }

    public int getGeneration() {
        return generation;
    }

    public int getOutput() {
        return energyStorage.getLastOutput();
    }

    public int getWirelessTargets() {
        return wirelessTargets;
    }

    public int getStatus() {
        if (!enabled)
            return GeneratorMenu.OFF;
        if (generation > 0)
            return GeneratorMenu.RUNNING;
        return burnTime == 0 && fuelSlot.getStackInSlot(0).isEmpty() ? GeneratorMenu.NO_FUEL : GeneratorMenu.STANDBY;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity blockEntity) {
        blockEntity.generation = 0;
        if (blockEntity.enabled) {
            blockEntity.generate();
            blockEntity.distributeEnergy((ServerLevel) level);
        } else {
            blockEntity.wirelessTargets = 0;
        }

        boolean running = blockEntity.generation > 0;
        if (blockEntity.soundTicks > 0)
            blockEntity.soundTicks--;
        if (running && blockEntity.soundTicks == 0) {
            level.playSound(null, pos, ZombieKitSounds.generator_running.get(), SoundSource.BLOCKS, 0.35F, 1);
            // Slightly overlap the one-second clips to tolerate tick and packet delays.
            blockEntity.soundTicks = 16;
        }
        if (state.getValue(GeneratorBlock.RUNNING) != running || state.getValue(GeneratorBlock.ENABLED) != blockEntity.enabled)
            level.setBlock(pos, state.setValue(GeneratorBlock.RUNNING, running).setValue(GeneratorBlock.ENABLED, blockEntity.enabled), 3);
    }

    private void generate() {
        int amount = Math.min(CommonConfig.GENERATOR_RATE.get(), getMaxEnergy());
        if (getMaxEnergy() - getEnergy() < amount)
            return;
        if (burnTime == 0) {
            ItemStack fuel = fuelSlot.getStackInSlot(0);
            ItemStack bottles = fuelSlot.getStackInSlot(1);
            if (!fuel.is(ZombieKitItems.ALCOHOL.get()) || (!bottles.isEmpty()
                    && (!bottles.is(Items.GLASS_BOTTLE) || bottles.getCount() >= fuelSlot.getSlotLimit(1))))
                return;
            fuelSlot.extractItem(0, 1, false);
            fuelSlot.setStackInSlot(1, new ItemStack(Items.GLASS_BOTTLE, bottles.getCount() + 1));
            burnTime = CommonConfig.GENERATOR_ALCOHOL_BURN_TIME.get();
        }
        if (energyStorage.generate(amount)) {
            burnTime--;
            generation = amount;
        }
    }

    private void refreshWirelessTargets(ServerLevel level, Vec3 center, int range) {
        wirelessBlocks.clear();
        wirelessLamps.clear();
        int rangeSquared = range * range;
        for (int x = SectionPos.blockToSectionCoord(worldPosition.getX() - range); x <= SectionPos.blockToSectionCoord(worldPosition.getX() + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(worldPosition.getZ() - range); z <= SectionPos.blockToSectionCoord(worldPosition.getZ() + range); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null)
                    continue;
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    BlockPos pos = blockEntity.getBlockPos();
                    if (isWirelessDevice(blockEntity) && center.distanceToSqr(Vec3.atCenterOf(pos)) <= rangeSquared)
                        wirelessBlocks.add(pos);
                }
            }
        }
        for (UvLampEntity lamp : level.getEntitiesOfClass(UvLampEntity.class, new AABB(center, center).inflate(range),
                lamp -> lamp.isAlive() && center.distanceToSqr(lamp.position()) <= rangeSquared)) {
            wirelessLamps.add(lamp.getUUID());
        }
        wirelessBlocks.sort(BlockPos::compareTo);
        wirelessLamps.sort(UUID::compareTo);
        lastRefresh = level.getGameTime();
    }

    private static boolean isWirelessDevice(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof ChargerBlockEntity
                || blockEntity instanceof ElectrolyzerBlockEntity
                || blockEntity instanceof VacuumPackagingMachineBlockEntity
                || blockEntity instanceof UltraWidebandRadarBlockEntity
                || blockEntity instanceof ShortwaveRadioBlockEntity;
    }

    @Nullable
    private static BlockEntity getLoadedBlockEntity(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
    }

    private void distributeEnergy(ServerLevel level) {
        int range = CommonConfig.GENERATOR_RANGE.get();
        int rangeSquared = range * range;
        Vec3 center = Vec3.atCenterOf(worldPosition);
        if (lastRefresh == Long.MIN_VALUE || level.getGameTime() - lastRefresh >= CommonConfig.GENERATOR_REFRESH_INTERVAL.get())
            refreshWirelessTargets(level, center, range);

        List<IEnergyStorage> receivers = new ArrayList<>();
        Set<BlockPos> adjacentReceivers = new HashSet<>();
        for (Direction direction : Direction.values()) {
            BlockPos pos = worldPosition.relative(direction);
            BlockEntity blockEntity = getLoadedBlockEntity(level, pos);
            if (blockEntity != null && !blockEntity.isRemoved()) {
                IEnergyStorage receiver = blockEntity.getCapability(ForgeCapabilities.ENERGY, direction.getOpposite()).orElse(null);
                if (addReceiver(receivers, receiver))
                    adjacentReceivers.add(pos);
            }
        }
        wirelessTargets = 0;
        for (BlockPos pos : wirelessBlocks) {
            if (center.distanceToSqr(Vec3.atCenterOf(pos)) > rangeSquared)
                continue;
            BlockEntity blockEntity = getLoadedBlockEntity(level, pos);
            if (isWirelessDevice(blockEntity) && !blockEntity.isRemoved()) {
                if (adjacentReceivers.contains(pos) || addReceiver(receivers, blockEntity.getCapability(ForgeCapabilities.ENERGY).orElse(null)))
                    wirelessTargets++;
            }
        }
        for (UUID id : wirelessLamps) {
            if (level.getEntity(id) instanceof UvLampEntity lamp && lamp.isAlive() && center.distanceToSqr(lamp.position()) <= rangeSquared
                    && addReceiver(receivers, lamp.getCapability(ForgeCapabilities.ENERGY).orElse(null)))
                wirelessTargets++;
        }

        int budget = energyStorage.extractEnergy(Integer.MAX_VALUE, true);
        if (budget > 0 && !receivers.isEmpty())
            shareEnergy(receivers, budget);
    }

    private static boolean addReceiver(List<IEnergyStorage> receivers, @Nullable IEnergyStorage receiver) {
        if (receiver == null || !receiver.canReceive())
            return false;
        receivers.add(receiver);
        return true;
    }

    private void shareEnergy(List<IEnergyStorage> receivers, int budget) {
        int size = receivers.size();
        int start = receiverOffset % size;
        int[] capacity = new int[size];
        int[] shares = new int[size];
        int waiting = 0;
        for (int i = 0; i < size; i++) {
            capacity[i] = Math.max(0, Math.min(budget, receivers.get((start + i) % size).receiveEnergy(budget, true)));
            if (capacity[i] > 0)
                waiting++;
        }
        // Plan the shares before sending so each receiver is offered energy once per tick.
        int remaining = budget;
        for (int i = 0; i < size && remaining > 0; i++) {
            if (capacity[i] == 0)
                continue;
            shares[i] = Math.min(capacity[i], Math.max(1, remaining / waiting));
            remaining -= shares[i];
            waiting--;
        }
        for (int i = 0; i < size && remaining > 0; i++) {
            int extra = Math.min(capacity[i] - shares[i], remaining);
            shares[i] += extra;
            remaining -= extra;
        }
        for (int i = 0; i < size; i++) {
            if (shares[i] > 0)
                energyStorage.sendEnergy(receivers.get((start + i) % size), shares[i]);
        }
        receiverOffset = (start + 1) % size;
    }

    public void dropFuel() {
        if (level instanceof ServerLevel) {
            for (int slot = 0; slot < fuelSlot.getSlots(); slot++) {
                ItemStack stack = fuelSlot.extractItem(slot, fuelSlot.getSlotLimit(slot), false);
                if (!stack.isEmpty())
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag compoundTag) {
        super.saveAdditional(compoundTag);
        compoundTag.put("Fuel", fuelSlot.serializeNBT());
        compoundTag.putInt("BurnTime", burnTime);
        compoundTag.putBoolean("Enabled", enabled);
        energyStorage.save(compoundTag);
    }

    @Override
    public void load(CompoundTag compoundTag) {
        super.load(compoundTag);
        if (compoundTag.contains("Fuel")) {
            CompoundTag inventory = compoundTag.getCompound("Fuel").copy();
            // Old saves contain a single fuel slot. Deserialize into the current layout.
            inventory.putInt("Size", 2);
            fuelSlot.deserializeNBT(inventory);
        }
        burnTime = Math.max(0, compoundTag.getInt("BurnTime"));
        enabled = compoundTag.getBoolean("Enabled");
        energyStorage.load(compoundTag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
        if (!isRemoved() && capability == ForgeCapabilities.ENERGY)
            return energyCapability.cast();
        return super.getCapability(capability, facing);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        energyCapability = LazyOptional.of(() -> energyStorage);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.zombiekit.generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GeneratorMenu(id, inventory, this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "motor", 0, state ->
                getBlockState().getValue(GeneratorBlock.RUNNING) ? state.setAndContinue(RUNNING) : PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
