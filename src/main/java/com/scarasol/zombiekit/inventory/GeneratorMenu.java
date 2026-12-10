package com.scarasol.zombiekit.inventory;

import com.scarasol.zombiekit.block.entity.GeneratorBlockEntity;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitBlocks;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class GeneratorMenu extends AbstractContainerMenu {

    public static final int OFF = 0;
    public static final int RUNNING = 1;
    public static final int NO_FUEL = 2;
    public static final int STANDBY = 3;
    private static final int DATA_COUNT = 18;

    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final ItemStackHandler fuelSlot;

    public GeneratorMenu(int id, Inventory inventory, FriendlyByteBuf extraData) {
        this(id, inventory, extraData.readBlockPos(), new ItemStackHandler(2), new SimpleContainerData(DATA_COUNT));
    }

    public GeneratorMenu(int id, Inventory inventory, GeneratorBlockEntity blockEntity) {
        this(id, inventory, blockEntity.getBlockPos(), blockEntity.getFuelSlot(), new ContainerData() {
            @Override
            public int get(int index) {
                int value = switch (index / 2) {
                    case 0 -> blockEntity.enabled() ? 1 : 0;
                    case 1 -> blockEntity.getStatus();
                    case 2 -> blockEntity.getEnergy();
                    case 3 -> blockEntity.getMaxEnergy();
                    case 4 -> blockEntity.getBurnTime();
                    case 5 -> blockEntity.getGeneration();
                    case 6 -> blockEntity.getOutput();
                    case 7 -> CommonConfig.GENERATOR_RANGE.get();
                    case 8 -> blockEntity.getWirelessTargets();
                    default -> 0;
                };
                return (value >>> ((index % 2) * 16)) & 65535;
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        });
    }

    private GeneratorMenu(int id, Inventory inventory, BlockPos pos, ItemStackHandler fuelSlot, ContainerData data) {
        super(ZombieKitMenus.GENERATOR_GUI.get(), id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.data = data;
        this.fuelSlot = fuelSlot;
        this.addSlot(new SlotItemHandler(fuelSlot, 0, 29, 26) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ZombieKitItems.ALCOHOL.get());
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 512;
            }
        });
        this.addSlot(new SlotItemHandler(fuelSlot, 1, 150, 76) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 512;
            }
        });
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                this.addSlot(new Slot(inventory, column + (row + 1) * 9, 10 + column * 18, 111 + row * 18));
        for (int column = 0; column < 9; column++)
            this.addSlot(new Slot(inventory, column, 10 + column * 18, 169));
        addDataSlots(data);
    }

    private int getData(int index) {
        return (data.get(index * 2) & 65535) | ((data.get(index * 2 + 1) & 65535) << 16);
    }

    public boolean isEnabled() {
        return getData(0) != 0;
    }

    public int getStatus() {
        return getData(1);
    }

    public int getEnergy() {
        return getData(2);
    }

    public int getMaxEnergy() {
        return getData(3);
    }

    public int getBurnTime() {
        return getData(4);
    }

    public int getGeneration() {
        return getData(5);
    }

    public int getOutput() {
        return getData(6);
    }

    public int getWirelessRange() {
        return getData(7);
    }

    public int getWirelessTargets() {
        return getData(8);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || !stillValid(player))
            return false;
        return access.evaluate((level, pos) -> {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof GeneratorBlockEntity blockEntity) {
                blockEntity.toggle();
                return true;
            }
            return false;
        }, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ZombieKitBlocks.GENERATOR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (stack.is(ZombieKitItems.ALCOHOL.get())) {
            ItemStack remainder = fuelSlot.insertItem(0, stack.copy(), false);
            int moved = stack.getCount() - remainder.getCount();
            if (moved <= 0)
                return ItemStack.EMPTY;
            stack.shrink(moved);
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            if (!(index < 29
                    ? moveItemStackTo(stack, 29, slots.size(), false) : moveItemStackTo(stack, 2, 29, false)))
                return ItemStack.EMPTY;
        }
        if (stack.isEmpty())
            slot.set(ItemStack.EMPTY);
        else
            slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
