package com.scarasol.zombiekit.mixin.embeddium;

import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class ThermalEmbeddiumBuildMixin {
    private static final String BUILD = "execute(Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lme/jellysquid/mods/sodium/client/util/task/CancellationToken;)Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;";

    @Inject(method = BUILD, at = @At("HEAD"))
    private void zombiekit$begin(CallbackInfoReturnable<ChunkBuildOutput> ci) {
        CompiledHeatFaces.begin();
    }

    @Inject(method = BUILD, at = @At("RETURN"))
    private void zombiekit$end(CallbackInfoReturnable<ChunkBuildOutput> ci) {
        ChunkBuildOutput output = ci.getReturnValue();
        if (output != null) CompiledHeatFaces.bind(output.info);
        CompiledHeatFaces.end();
    }
}
