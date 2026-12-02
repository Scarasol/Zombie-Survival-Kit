package com.scarasol.zombiekit.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Per-quad heat for baked block models. The queried position is only valid during the call. */
public interface BlockSurfaceHeatProvider extends BlockHeatProvider {
    @Override
    default int getBlockHeat(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return 15;
    }

    /** Return 0..15 for this face and atlas sprite. A zero block heat skips the entire model. */
    int getSurfaceHeat(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction face,
                       ResourceLocation sprite, int blockHeat);
}
