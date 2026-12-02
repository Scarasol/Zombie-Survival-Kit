package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import com.scarasol.zombiekit.client.shaders.EntityHeatGeometry;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class ThermalSectionPublishMixin {
    @WrapOperation(method = "renderEntity", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void zombiekit$worldEntity(EntityRenderDispatcher dispatcher, Entity entity, double x, double y, double z,
                                       float yaw, float tick, PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> render) {
        Entity previous = EntityHeatGeometry.mainEntity(entity);
        try {
            render.call(dispatcher, entity, x, y, z, yaw, tick, pose, buffers, light);
        } finally {
            EntityHeatGeometry.mainEntity(previous);
        }
    }

    @Inject(method = "addRecentlyCompiledChunk", at = @At("HEAD"))
    private void zombiekit$publish(ChunkRenderDispatcher.RenderChunk chunk, CallbackInfo ci) {
        CompiledHeatFaces.published(chunk);
    }
}
