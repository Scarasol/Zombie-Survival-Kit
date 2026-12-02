package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.IntSupplier;

public abstract class BatteryDeviceBlockEntity extends EnergyBlockEntity {

    protected ItemStack battery = ItemStack.EMPTY;

    protected BatteryDeviceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, IntSupplier capacity) {
        super(type, pos, state, capacity);
    }

    public boolean hasBattery() {
        return !battery.isEmpty();
    }

    public boolean interactBattery(Player player) {
        if (!player.getOffhandItem().is(ZombieKitItems.WRENCH.get()))
            return false;
        if (hasBattery()) {
            popBattery();
            return true;
        }
        if (player.getMainHandItem().is(ZombieKitItems.BATTERY.get())) {
            battery = player.getMainHandItem().copy();
            battery.setCount(1);
            if (!player.isCreative())
                player.getMainHandItem().shrink(1);
            setChanged();
            return true;
        }
        return false;
    }

    public void popBattery() {
        if (level != null && !level.isClientSide && hasBattery()) {
            ItemStack itemStack = battery;
            battery = ItemStack.EMPTY;
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, itemStack);
            setChanged();
        }
    }

    @Override
    public void load(CompoundTag compoundTag) {
        super.load(compoundTag);
        battery = ItemStack.of(compoundTag.getCompound("Battery"));
    }

    @Override
    protected void saveAdditional(CompoundTag compoundTag) {
        super.saveAdditional(compoundTag);
        if (hasBattery())
            compoundTag.put("Battery", battery.save(new CompoundTag()));
    }
}
