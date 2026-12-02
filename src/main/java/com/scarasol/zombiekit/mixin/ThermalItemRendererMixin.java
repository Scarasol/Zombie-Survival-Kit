package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public class ThermalItemRendererMixin {
    @Unique private LivingEntity zombiekit$holder;

    @WrapOperation(method = "renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"))
    private void zombiekit$withHolder(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, boolean left,
                                     PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model,
                                     Operation<Void> original, LivingEntity holder) {
        LivingEntity previous = zombiekit$holder;
        zombiekit$holder = holder;
        try {
            original.call(renderer, stack, context, left, pose, buffers, light, overlay, model);
        } finally {
            zombiekit$holder = previous;
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/BakedModel;isCustomRenderer()Z"), cancellable = true)
    private void zombiekit$drawHeldHeat(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose,
                                       MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (zombiekit$holder != null && ThermalShader.drawHeldItem(stack, zombiekit$holder, context, pose, buffers, model)) {
            pose.popPose();
            ci.cancel();
        }
    }
}
