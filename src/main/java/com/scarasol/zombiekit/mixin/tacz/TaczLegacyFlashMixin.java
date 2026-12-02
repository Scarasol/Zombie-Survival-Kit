package com.scarasol.zombiekit.mixin.tacz;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.TaczFlashParticles;
import com.scarasol.zombiekit.client.shaders.TaczHeat;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import com.tacz.guns.client.model.SlotModel;
import com.tacz.guns.client.resource.pojo.display.gun.MuzzleFlash;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tacz.guns.client.model.functional.MuzzleFlashRender", remap = false)
public class TaczLegacyFlashMixin {
    @Shadow @Final private static SlotModel MUZZLE_FLASH_MODEL;

    @Inject(method = "doRender", at = @At(value = "INVOKE", target =
            "Lcom/tacz/guns/client/resource/pojo/display/gun/MuzzleFlash;getTexture()Lnet/minecraft/resources/ResourceLocation;"))
    private static void zombiekit$drawFlash(int light, int overlay, MuzzleFlash flash, long time, MultiBufferSource buffers,
                                            CallbackInfo ci, @Local PoseStack pose) {
        float heat = TaczHeat.firstPersonFlashHeat(InteractionHand.MAIN_HAND);
        if (heat > 0) ThermalShader.drawGun(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, source -> MUZZLE_FLASH_MODEL.renderToBuffer(
                pose, TaczFlashParticles.flashBuffer(source, flash.getTexture(), heat), light, overlay, 1, 1, 1, 1));
    }
}
