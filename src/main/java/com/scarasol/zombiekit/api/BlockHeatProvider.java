package com.scarasol.zombiekit.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Optional block implementation for a thermal signature in the light emission range 0..15.
 * Values are cached per section. When synchronized block entity data changes without a block state update,
 * call ThermalShader.blockChanged(level, pos) on the client thread to refresh this position.
 */
public interface BlockHeatProvider {
    int getBlockHeat(BlockState state, BlockAndTintGetter level, BlockPos pos);
}
