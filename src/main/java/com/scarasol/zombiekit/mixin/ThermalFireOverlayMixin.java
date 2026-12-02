package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Supplier;

@Mixin(ScreenEffectRenderer.class)
public class ThermalFireOverlayMixin {
    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShader(Ljava/util/function/Supplier;)V"))
    private static Supplier<ShaderInstance> zombiekit$fireShader(Supplier<ShaderInstance> original) {
        return () -> ThermalShader.fireOverlay(original.get());
    }
}
