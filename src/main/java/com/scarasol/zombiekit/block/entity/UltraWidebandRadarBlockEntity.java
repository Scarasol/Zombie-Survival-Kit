package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.block.UltraWidebandRadarBlock;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class UltraWidebandRadarBlockEntity extends BatteryDeviceBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean enabled;
    private int scanTime;

    public UltraWidebandRadarBlockEntity(BlockPos position, BlockState state) {
        super(ZombieKitBlockEntities.ULTRA_WIDEBAND_RADAR.get(), position, state, CommonConfig.RADAR_CAPACITY::get);
    }

    public void toggle() {
        enabled = !enabled;
        setChanged();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, UltraWidebandRadarBlockEntity blockEntity) {
        boolean working = blockEntity.enabled && blockEntity.energyStorage.consume(CommonConfig.RADAR_POWER.get(), blockEntity.battery);
        UltraWidebandRadarBlock block = (UltraWidebandRadarBlock) state.getBlock();
        int percentage = blockEntity.energyStorage.getPercentage(blockEntity.battery);
        int display = working ? Math.min(4, block.updateEle(percentage)) : block.updateEle(percentage);
        BlockState newState = state.setValue(UltraWidebandRadarBlock.RADAR_OPEN, working).setValue(UltraWidebandRadarBlock.RADAR_ELE, display);
        if (newState != state)
            level.setBlock(pos, newState, 3);
        if (working) {
            if (blockEntity.scanTime == 0)
                block.highLightEntity(newState, (ServerLevel) level, pos);
            blockEntity.scanTime = (blockEntity.scanTime + 1) % 60;
        } else {
            blockEntity.scanTime = 0;
        }
    }

    @Override
    public void load(CompoundTag compoundTag) {
        super.load(compoundTag);
        enabled = compoundTag.getBoolean("Enabled");
    }

    @Override
    protected void saveAdditional(CompoundTag compoundTag) {
        super.saveAdditional(compoundTag);
        compoundTag.putBoolean("Enabled", enabled);
    }
}
