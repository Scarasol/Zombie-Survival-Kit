package com.scarasol.zombiekit.mixin.sbw;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.atsuishio.superbwarfare.client.model.entity.VehicleModelInstance;
import com.atsuishio.superbwarfare.client.renderer.SmartTextureBrightener;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.EntityHeatGeometry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.atsuishio.superbwarfare.client.renderer.entity.GeoVehicleRenderer", remap = false)
public abstract class WarfareVehicleHeatMixin {
    @Unique private ResourceLocation zombiekit$bodyTexture;

    @ModifyArg(method = {"render", "m_7392_"}, at = @At(value = "INVOKE",
            target = "Lcom/github/mcmodderanchor/simplebedrockmodel/v1/client/renderer/BedrockModelRenderTypes;polyMeshCutout(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;"))
    private ResourceLocation zombiekit$rememberTexture(ResourceLocation texture) {
        zombiekit$bodyTexture = texture;
        return texture;
    }

    @WrapOperation(method = {"render", "m_7392_"}, at = @At(value = "INVOKE", target =
            "Lcom/atsuishio/superbwarfare/client/model/entity/VehicleModelInstance;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/RenderType;II)V"))
    private void zombiekit$captureBody(VehicleModelInstance model, PoseStack pose, MultiBufferSource source,
                                       RenderType body, RenderType polygons, int light, int overlay, Operation<Void> render,
                                       VehicleEntity entity) {
        ResourceLocation texture = zombiekit$bodyTexture;
        if (texture == null || !EntityHeatGeometry.eligible(entity)) {
            render.call(model, pose, source, body, polygons, light, overlay);
            return;
        }
        ResourceLocation material = ClientEventHandler.activeThermalImaging ? texture : SmartTextureBrightener.getSmartBrightenedTexture(texture, 3f);
        EntityHeatGeometry.Capture capture = new EntityHeatGeometry.Capture(source, texture, body, polygons);
        boolean success = false;
        try {
            render.call(model, pose, capture, body, polygons, light, overlay);
            success = true;
        } finally {
            capture.finish(success ? entity : null, material);
        }
    }

    @ModifyExpressionValue(method = {"render", "m_7392_"}, at = @At(value = "FIELD",
            target = "Lcom/atsuishio/superbwarfare/event/ClientEventHandler;activeThermalImaging:Z"))
    private boolean zombiekit$brightenVehicle(boolean active) {
        return active || ThermalShader.isRenderingEntities();
    }
}
