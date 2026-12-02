package com.scarasol.zombiekit.mixin.embeddium;

import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.data.BuiltSectionInfo;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class ThermalEmbeddiumPublishMixin {
    @Inject(method = "updateSectionInfo", at = @At("RETURN"))
    private void zombiekit$published(RenderSection section, BuiltSectionInfo info, CallbackInfo ci) {
        CompiledHeatFaces.published(info, new BlockPos(section.getOriginX(), section.getOriginY(), section.getOriginZ()));
    }
}
