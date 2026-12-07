package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.client.particle.ThermalParticle;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ThermalParticleEngineMixin {
    @Inject(method = "makeParticle", at = @At("RETURN"))
    private void zombiekit$rememberType(ParticleOptions options, double x, double y, double z,
                                        double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (cir.getReturnValue() instanceof ThermalParticle particle) {
            particle.zombiekit$setThermalType(options.getType());
        }
    }

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            remap = false, at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V"))
    private void zombiekit$renderParticle(Particle particle, VertexConsumer consumer, Camera camera, float partialTick,
                                          Operation<Void> original) {
        if (!ThermalShader.isActive() || ThermalShader.shouldDrawParticle(((ThermalParticle) particle).zombiekit$blocksThermalVision())) {
            original.call(particle, consumer, camera, partialTick);
        }
    }
}
