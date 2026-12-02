package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public class ThermalLightTextureMixin {
    @Inject(method = "turnOnLightLayer", at = @At("RETURN"))
    private void zombiekit$bindMaterialLight(CallbackInfo ci) {
        ThermalShader.bindMaterialLight();
    }
}
