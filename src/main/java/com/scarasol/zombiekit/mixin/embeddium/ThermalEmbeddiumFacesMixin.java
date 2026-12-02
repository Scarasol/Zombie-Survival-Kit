package com.scarasol.zombiekit.mixin.embeddium;

import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import me.jellysquid.mods.sodium.client.model.color.ColorProvider;
import me.jellysquid.mods.sodium.client.model.light.LightPipeline;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class ThermalEmbeddiumFacesMixin {
    @Inject(method = "renderQuadList", at = @At("HEAD"))
    private void zombiekit$faces(BlockRenderContext context, Material material, LightPipeline light,
                                 ColorProvider<BlockState> colors, Vec3 offset, ChunkModelBuilder builder,
                                 List<BakedQuad> quads, Direction face, CallbackInfo ci) {
        CompiledHeatFaces.record(context.state(), context.pos(), quads);
    }
}
