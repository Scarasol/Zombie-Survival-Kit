package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public abstract class ThermalSectionBuildMixin {
    @Inject(method = "doTask", at = @At("HEAD"))
    private void zombiekit$begin(CallbackInfoReturnable<?> ci) {
        CompiledHeatFaces.begin();
    }

    @ModifyExpressionValue(method = "doTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/ChunkRenderDispatcher$CompiledChunk"))
    private ChunkRenderDispatcher.CompiledChunk zombiekit$bind(ChunkRenderDispatcher.CompiledChunk compiled) {
        CompiledHeatFaces.bind(compiled);
        return compiled;
    }

    @Inject(method = "doTask", at = @At("RETURN"))
    private void zombiekit$end(CallbackInfoReturnable<?> ci) {
        CompiledHeatFaces.end();
    }
}
