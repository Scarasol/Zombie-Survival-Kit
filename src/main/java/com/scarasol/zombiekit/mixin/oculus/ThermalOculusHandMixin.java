package com.scarasol.zombiekit.mixin.oculus;

import com.scarasol.zombiekit.client.shaders.ThermalShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pathways.HandRenderer", remap = false)
public class ThermalOculusHandMixin {
    @Inject(method = "canRender", at = @At("HEAD"), cancellable = true)
    private void zombiekit$deferHand(CallbackInfoReturnable<Boolean> cir) {
        if (ThermalShader.rendersShaderPackHand()) cir.setReturnValue(false);
    }

    @Inject(method = "isHandTranslucent", at = @At("HEAD"), cancellable = true)
    private void zombiekit$includeBothHands(CallbackInfoReturnable<Boolean> cir) {
        // Outside Oculus' solid pass its item renderer accepts only hands classified as translucent.
        if (ThermalShader.isDrawingShaderPackHand()) cir.setReturnValue(true);
    }
}
