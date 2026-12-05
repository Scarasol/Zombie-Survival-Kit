package com.scarasol.zombiekit.mixin.tacz;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 在 TaCZ 采样场景、绘制分划之前完成当前帧的热成像。 */
@Pseudo
@Mixin(targets = "com.tacz.guns.client.renderer.scope.ScopeLensRenderer", remap = false)
public class TaczScopeLensMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private static void zombiekit$beforeScope(CallbackInfo ci, @Share("thermalLens") LocalBooleanRef thermalLens) {
        if (ThermalShader.drawingGun(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
            ThermalShader.finishFrame(Minecraft.getInstance().getFrameTime(), true);
            thermalLens.set(ThermalShader.isActive());
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private static void zombiekit$afterScope(CallbackInfo ci, @Share("thermalLens") LocalBooleanRef thermalLens) {
        if (thermalLens.get()) ThermalShader.finishScope(Minecraft.getInstance().getFrameTime());
    }
}
