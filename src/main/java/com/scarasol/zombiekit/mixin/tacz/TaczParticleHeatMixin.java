package com.scarasol.zombiekit.mixin.tacz;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.client.shaders.TaczFlashParticles;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.mcmodderanchor.simplebedrockmodel.v1.particle.render.ParticleRenderer", remap = false)
public class TaczParticleHeatMixin {
    @ModifyVariable(method = "render", at = @At("STORE"), ordinal = 0)
    private static VertexConsumer zombiekit$capture(VertexConsumer original, @Coerce Object emitter,
                                                  @Local ResourceLocation texture, @Share("flash") LocalBooleanRef flash) {
        VertexConsumer out = TaczFlashParticles.capture(emitter, texture, original);
        flash.set(out != original);
        return out;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private static void zombiekit$finish(CallbackInfo ci, @Share("flash") LocalBooleanRef flash) {
        if (flash.get()) TaczFlashParticles.finish();
    }
}
