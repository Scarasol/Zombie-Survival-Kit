package com.scarasol.zombiekit.api;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;

import javax.annotation.Nullable;

public interface UvLightLayers {
    static UvLightLayers of(Level level) {
        return (UvLightLayers) level.getChunkSource().getLightEngine().getLayerListener(LightLayer.BLOCK);
    }

    @Nullable
    DataLayer getUvLayer(long section);

    // Published layers are read-only.
    void setUvLayer(long section, @Nullable DataLayer layer);

    static void merge(DataLayer target, DataLayer source) {
        byte[] result = target.getData();
        byte[] overlay = source.getData();
        for (int i = 0; i < result.length; i++) {
            int low = Math.max(result[i] & 15, overlay[i] & 15);
            int high = Math.max(result[i] & 240, overlay[i] & 240);
            result[i] = (byte) (high | low);
        }
    }
}
