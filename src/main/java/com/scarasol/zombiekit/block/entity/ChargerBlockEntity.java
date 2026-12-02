package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.block.ChargerBlock;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class ChargerBlockEntity extends BatteryDeviceBlockEntity {

    public ChargerBlockEntity(BlockPos position, BlockState state) {
        super(ZombieKitBlockEntities.CHARGER.get(), position, state, CommonConfig.CHARGER_CAPACITY::get);
    }

    public void updateState(boolean charging) {
        BlockState state = getBlockState();
        BlockState newState = state.setValue(ChargerBlock.HAS_BATTERY, hasBattery()).setValue(ChargerBlock.CHARGING, charging);
        if (level != null && newState != state)
            level.setBlock(worldPosition, newState, 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChargerBlockEntity blockEntity) {
        boolean charging = blockEntity.hasBattery() && blockEntity.energyStorage.chargeBattery(blockEntity.battery, CommonConfig.CHARGING_RATE.get()) > 0;
        blockEntity.updateState(charging);
    }
}
