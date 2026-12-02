package com.scarasol.zombiekit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class ThermalGameRendererMixin {
    @Shadow private boolean renderHand;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void zombiekit$beginThermalFrame(float partialTick, long finishTime, PoseStack poseStack, CallbackInfo ci) {
        ThermalShader.beginMaterialPass();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void zombiekit$finishThermalFrame(float partialTick, long finishTime, PoseStack poseStack, CallbackInfo ci) {
        ThermalShader.finishFrame(partialTick, renderHand);
    }
}
