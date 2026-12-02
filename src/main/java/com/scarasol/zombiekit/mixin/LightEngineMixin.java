package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.api.UvLightLayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(LightEngine.class)
public abstract class LightEngineMixin implements UvLightLayers {
    @Shadow @Final protected LightChunkGetter chunkSource;

    @Unique
    private final Map<Long, DataLayer> zombiekit$uvLayers = new ConcurrentHashMap<>();

    @Override
    @Nullable
    public DataLayer getUvLayer(long section) {
        return zombiekit$uvLayers.get(section);
    }

    @Override
    public void setUvLayer(long section, @Nullable DataLayer layer) {
        if (layer == null) {
            zombiekit$uvLayers.remove(section);
        } else {
            zombiekit$uvLayers.put(section, layer);
        }
    }

    @Inject(method = "getLightValue", at = @At("RETURN"), cancellable = true)
    private void zombiekit$includeUvLight(BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (zombiekit$uvLayers.isEmpty() || cir.getReturnValueI() == 15) {
            return;
        }
        DataLayer layer = getUvLayer(SectionPos.asLong(pos));
        if (layer != null) {
            int uv = layer.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
            if (uv > cir.getReturnValueI()) {
                cir.setReturnValue(uv);
            }
        }
    }

    @Inject(method = "getDataLayerData", at = @At("RETURN"), cancellable = true)
    private void zombiekit$includeUvRenderLayer(SectionPos section, CallbackInfoReturnable<DataLayer> cir) {
        if (zombiekit$uvLayers.isEmpty() || !((Object) this instanceof BlockLightEngine)
                || !(chunkSource.getLevel() instanceof Level level) || !level.isClientSide()) {
            return;
        }
        DataLayer uv = getUvLayer(section.asLong());
        if (uv == null) {
            return;
        }
        DataLayer vanilla = cir.getReturnValue();
        if (vanilla == null) {
            cir.setReturnValue(uv.copy());
        } else {
            DataLayer combined = vanilla.copy();
            UvLightLayers.merge(combined, uv);
            cir.setReturnValue(combined);
        }
    }
}
