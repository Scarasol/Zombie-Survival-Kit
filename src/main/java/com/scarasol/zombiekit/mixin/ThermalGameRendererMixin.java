package com.scarasol.zombiekit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.NightVisionShader;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class ThermalGameRendererMixin {
    @Shadow private boolean renderHand;

    @Inject(method = "renderItemInHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;turnOffLightLayer()V"))
    private void zombiekit$renderShaderPackHand(PoseStack pose, Camera camera, float tick, CallbackInfo ci) {
        ThermalShader.drawShaderPackHand(pose, tick);
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void zombiekit$beginThermalFrame(float partialTick, long finishTime, PoseStack poseStack, CallbackInfo ci) {
        ThermalShader.beginMaterialPass();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void zombiekit$finishVisionFrame(float partialTick, long finishTime, PoseStack poseStack, CallbackInfo ci) {
        ThermalShader.finishFrame(partialTick, renderHand);
        NightVisionShader.render(partialTick);
    }
}
