package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.EntityHeatGeometry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
public abstract class ThermalEntityCaptureMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private <T extends Entity> void zombiekit$capture(EntityRenderer<T> renderer, T entity, float yaw, float tick,
                                                      PoseStack pose, MultiBufferSource source, int light, Operation<Void> render) {
        if (!EntityHeatGeometry.ordinary(entity, renderer)) {
            render.call(renderer, entity, yaw, tick, pose, source, light);
            return;
        }
        ResourceLocation texture = renderer.getTextureLocation(entity);
        EntityHeatGeometry.Capture capture = new EntityHeatGeometry.Capture(source, texture, null);
        boolean success = false;
        try {
            render.call(renderer, entity, yaw, tick, pose, capture, light);
            success = true;
        } finally {
            capture.finish(success ? entity : null, texture);
        }
    }
}
