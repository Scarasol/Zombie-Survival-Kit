package com.scarasol.zombiekit.mixin.tacz;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.TaczHeat;
import com.tacz.guns.client.model.BedrockGunModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tacz.guns.client.model.BedrockGunModel", remap = false)
public abstract class TaczGunHeatMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;IIFFFFLnet/minecraft/client/renderer/MultiBufferSource;)V", at = @At("HEAD"))
    private void zombiekit$drawHeat(PoseStack pose, ItemStack stack, ItemDisplayContext context, RenderType type,
                                    int light, int overlay, float red, float green, float blue, float alpha,
                                    MultiBufferSource buffers, CallbackInfo ci) {
        TaczHeat.firstPerson((BedrockGunModel) (Object) this, stack, context, pose);
    }
}
