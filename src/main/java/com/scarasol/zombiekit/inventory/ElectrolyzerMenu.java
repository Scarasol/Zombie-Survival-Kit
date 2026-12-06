package com.scarasol.zombiekit.inventory;

import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.init.ZombieKitBlocks;
import com.scarasol.zombiekit.init.ZombieKitMenus;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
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

public class ElectrolyzerMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 33;
    public static final int SLOT_PITCH = 18;
    public static final int INVENTORY_SHIFT = 40;

    private static final int LANE_COUNT = ElectrolyzerBlockEntity.LANE_COUNT;
    private static final int ENERGY = LANE_COUNT * 2;
    private static final int CAPACITY = ENERGY + 2;
    private static final int POWER = CAPACITY + 2;
    private static final int DATA_COUNT = POWER + 2;
    private static final int PLAYER_SLOTS = ElectrolyzerBlockEntity.SLOT_COUNT;
    private static final int HOTBAR = PLAYER_SLOTS + 27;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public ElectrolyzerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), new ItemStackHandler(PLAYER_SLOTS), new SimpleContainerData(DATA_COUNT));
    }

    public ElectrolyzerMenu(int id, Inventory inventory, ElectrolyzerBlockEntity furnace) {
        this(id, inventory, furnace.getBlockPos(), furnace.getItems(), new ContainerData() {
            @Override
            public int get(int index) {
                if (index < LANE_COUNT)
                    return furnace.getProgress(index);
                if (index < ENERGY)
                    return furnace.getDuration(index - LANE_COUNT);
                return switch (index) {
                    case ENERGY -> furnace.getEnergy() & 65535;
                    case ENERGY + 1 -> furnace.getEnergy() >>> 16;
                    case CAPACITY -> furnace.getMaxEnergy() & 65535;
                    case CAPACITY + 1 -> furnace.getMaxEnergy() >>> 16;
                    case POWER -> furnace.getPowerUsage() & 65535;
                    case POWER + 1 -> furnace.getPowerUsage() >>> 16;
                    default -> 0;
                };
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

    private ElectrolyzerMenu(int id, Inventory inventory, BlockPos pos, ItemStackHandler items, ContainerData data) {
        super(ZombieKitMenus.ELECTROLYZER_GUI.get(), id);
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        this.data = data;
        for (int lane = 0; lane < LANE_COUNT; lane++)
            addSlot(new SlotItemHandler(items, lane, INPUT_X, getLaneY(lane)));
        for (int lane = 0; lane < LANE_COUNT; lane++) {
            for (int column = 0; column < ElectrolysisRecipe.MAX_RESULTS; column++) {
                addSlot(new SlotItemHandler(items, ElectrolyzerBlockEntity.getOutputSlot(lane, column),
                        getOutputX(column), getLaneY(lane)) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + (row + 1) * 9, 10 + column * 18, 93 + INVENTORY_SHIFT + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, 10 + column * 18, 151 + INVENTORY_SHIFT));
        addDataSlots(data);
    }

    public static int getLaneY(int lane) {
        return 20 + lane * 24;
    }

    public static int getOutputX(int column) {
        return 95 + column * SLOT_PITCH;
    }

    public int getProgress(int lane) {
        return data.get(lane);
    }

    public int getDuration(int lane) {
        return data.get(LANE_COUNT + lane);
    }

    public boolean isRunning() {
        return getPower() > 0;
    }

    public int getEnergy() {
        return getPackedData(ENERGY);
    }

    public int getCapacity() {
        return getPackedData(CAPACITY);
    }

    public int getPower() {
        return getPackedData(POWER);
    }

    private int getPackedData(int index) {
        return (data.get(index) & 65535) | ((data.get(index + 1) & 65535) << 16);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ZombieKitBlocks.ELECTROLYZER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PLAYER_SLOTS) {
            if (!moveItemStackTo(stack, PLAYER_SLOTS, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, LANE_COUNT, false)
                && !(index < HOTBAR ? moveItemStackTo(stack, HOTBAR, slots.size(), false)
                : moveItemStackTo(stack, PLAYER_SLOTS, HOTBAR, false))) {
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
