package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.block.ElectrolyzerBlock;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import com.scarasol.zombiekit.inventory.ElectrolyzerMenu;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class ElectrolyzerBlockEntity extends EnergyBlockEntity implements MenuProvider, GeoBlockEntity {
    public static final int LANE_COUNT = 3;
    public static final int SLOT_COUNT = LANE_COUNT * (1 + ElectrolysisRecipe.MAX_RESULTS);
    private static final int OUTPUT_START = LANE_COUNT;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final Batch[] batches = {new Batch(), new Batch(), new Batch()};
    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < OUTPUT_START && acceptsInput(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot < OUTPUT_START && !ItemStack.isSameItemSameTags(getStackInSlot(slot), batches[slot].input))
                batches[slot].reset();
            setChanged();
        }
    };
    private final RangedWrapper inputItems = new RangedWrapper(items, 0, OUTPUT_START) {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    };
    private final RangedWrapper outputItems = new RangedWrapper(items, OUTPUT_START, SLOT_COUNT);
    private LazyOptional<IItemHandler> inputCapability = LazyOptional.of(() -> inputItems);
    private LazyOptional<IItemHandler> outputCapability = LazyOptional.of(() -> outputItems);
    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> new CombinedInvWrapper(inputItems, outputItems));

    private int nextLane;
    private int powerUsage;

    public ElectrolyzerBlockEntity(BlockPos pos, BlockState state) {
        super(ZombieKitBlockEntities.ELECTROLYZER.get(), pos, state, CommonConfig.ELECTROLYSIS_CAPACITY::get,
                CommonConfig.ELECTROLYSIS_RECEIVE_RATE::get);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public static int getOutputSlot(int lane, int column) {
        return OUTPUT_START + lane * ElectrolysisRecipe.MAX_RESULTS + column;
    }

    private boolean acceptsInput(ItemStack stack) {
        return level == null || ElectrolysisRecipes.getRecipes(level).stream()
                .anyMatch(recipe -> recipe.ingredient().test(stack));
    }

    public int getProgress(int lane) {
        return batches[lane].progress;
    }

    public int getDuration(int lane) {
        return batches[lane].duration;
    }

    public int getPowerUsage() {
        return powerUsage;
    }

    public boolean isRunning() {
        return getBlockState().getValue(ElectrolyzerBlock.RUNNING);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectrolyzerBlockEntity furnace) {
        furnace.powerUsage = 0;
        if (ElectrolyzerBlock.hasPartner(level, pos, state))
            furnace.processBatches(level);
        boolean running = furnace.powerUsage > 0;
        if (state.getValue(ElectrolyzerBlock.RUNNING) != running)
            level.setBlock(pos, state.setValue(ElectrolyzerBlock.RUNNING, running), Block.UPDATE_CLIENTS);
    }

    private void processBatches(Level level) {
        List<ElectrolysisRecipe> recipes = List.of();
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        int start = nextLane;
        for (int offset = 0; offset < LANE_COUNT; offset++) {
            int lane = (start + offset) % LANE_COUNT;
            ItemStack input = items.getStackInSlot(lane);
            if (recipes.isEmpty() && !input.isEmpty())
                recipes = ElectrolysisRecipes.getRecipes(level);
            ElectrolysisRecipe recipe = input.isEmpty() ? null : recipes.stream()
                    .filter(entry -> entry.matchesInput(input)).findFirst().orElse(null);
            if (processBatch(lane, input, recipe, cost)) {
                powerUsage += cost;
                nextLane = (lane + 1) % LANE_COUNT;
            }
        }
    }

    private boolean processBatch(int lane, ItemStack input, @Nullable ElectrolysisRecipe recipe, int cost) {
        Batch batch = batches[lane];
        if (recipe == null) {
            if (batch.recipe != null) {
                batch.reset();
                setChanged();
            }
            return false;
        }
        if (!recipe.id().equals(batch.recipe) || !ItemStack.isSameItemSameTags(input, batch.input)
                || recipe.ticks() != batch.duration) {
            batch.recipe = recipe.id();
            batch.input = input.copyWithCount(1);
            batch.duration = recipe.ticks();
            batch.progress = 0;
            setChanged();
        }
        ItemStack[] outputs = planOutputs(lane, recipe.results());
        if (outputs == null || !energyStorage.consume(cost, ItemStack.EMPTY))
            return false;

        if (++batch.progress >= batch.duration) {
            batch.progress = 0;
            items.extractItem(lane, recipe.inputCount(), false);
            for (int column = 0; column < outputs.length; column++) {
                int slot = getOutputSlot(lane, column);
                if (!ItemStack.matches(items.getStackInSlot(slot), outputs[column]))
                    items.setStackInSlot(slot, outputs[column]);
            }
        }
        setChanged();
        return true;
    }

    @Nullable
    private ItemStack[] planOutputs(int lane, List<ItemStack> results) {
        ItemStack[] outputs = new ItemStack[ElectrolysisRecipe.MAX_RESULTS];
        for (int column = 0; column < outputs.length; column++)
            outputs[column] = items.getStackInSlot(getOutputSlot(lane, column));

        // Fill existing stacks first and leave the actual inventory untouched unless every result fits.
        for (ItemStack result : results) {
            int remaining = result.getCount();
            int limit = Math.min(items.getSlotLimit(getOutputSlot(lane, 0)), result.getMaxStackSize());
            for (int column = 0; column < outputs.length && remaining > 0; column++) {
                ItemStack output = outputs[column];
                if (!output.isEmpty() && ItemStack.isSameItemSameTags(output, result) && output.getCount() < limit) {
                    int moved = Math.min(remaining, limit - output.getCount());
                    outputs[column] = output.copyWithCount(output.getCount() + moved);
                    remaining -= moved;
                }
            }
            for (int column = 0; column < outputs.length && remaining > 0; column++) {
                if (outputs[column].isEmpty()) {
                    int moved = Math.min(remaining, limit);
                    outputs[column] = result.copyWithCount(moved);
                    remaining -= moved;
                }
            }
            if (remaining > 0)
                return null;
        }
        return outputs;
    }

    public void dropContents() {
        if (level != null) {
            for (int slot = 0; slot < SLOT_COUNT; slot++) {
                ItemStack stack = items.extractItem(slot, items.getSlotLimit(slot), false);
                if (!stack.isEmpty())
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        ListTag savedBatches = new ListTag();
        for (Batch batch : batches)
            savedBatches.add(batch.save());
        tag.put("Batches", savedBatches);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // The serialized handler size must not change the menu's slot layout.
        items.setSize(SLOT_COUNT);
        CompoundTag inventory = tag.getCompound("Items");
        ListTag savedBatches = new ListTag();
        if (inventory.getInt("Size") == SLOT_COUNT) {
            items.deserializeNBT(inventory);
            savedBatches = tag.getList("Batches", Tag.TAG_COMPOUND);
        }
        for (int lane = 0; lane < LANE_COUNT; lane++)
            batches[lane].load(savedBatches.getCompound(lane));
        nextLane = 0;
        powerUsage = 0;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!isRemoved() && capability == ForgeCapabilities.ITEM_HANDLER) {
            if (side == null)
                return itemCapability.cast();
            return side == Direction.DOWN ? outputCapability.cast() : inputCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inputCapability.invalidate();
        outputCapability.invalidate();
        itemCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        inputCapability = LazyOptional.of(() -> inputItems);
        outputCapability = LazyOptional.of(() -> outputItems);
        itemCapability = LazyOptional.of(() -> new CombinedInvWrapper(inputItems, outputItems));
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos other = worldPosition.relative(ElectrolyzerBlock.extensionDirection(getBlockState()));
        return new AABB(worldPosition).minmax(new AABB(other)).expandTowards(0, 1.0 / 16, 0);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.zombiekit.electrolyzer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ElectrolyzerMenu(id, inventory, this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private static class Batch {
        private ItemStack input = ItemStack.EMPTY;
        private ResourceLocation recipe;
        private int progress;
        private int duration;

        private void reset() {
            input = ItemStack.EMPTY;
            recipe = null;
            progress = 0;
            duration = 0;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            if (recipe != null) {
                tag.putString("ProcessingRecipe", recipe.toString());
                tag.put("ProcessingInput", input.save(new CompoundTag()));
                tag.putInt("Progress", progress);
                tag.putInt("Duration", duration);
            }
            return tag;
        }

        private void load(CompoundTag tag) {
            reset();
            if (!tag.contains("ProcessingRecipe", Tag.TAG_STRING))
                return;
            recipe = ResourceLocation.tryParse(tag.getString("ProcessingRecipe"));
            if (recipe == null)
                return;
            input = ItemStack.of(tag.getCompound("ProcessingInput"));
            duration = Math.max(0, tag.getInt("Duration"));
            progress = Math.max(0, Math.min(tag.getInt("Progress"), Math.max(0, duration - 1)));
        }
    }
}
