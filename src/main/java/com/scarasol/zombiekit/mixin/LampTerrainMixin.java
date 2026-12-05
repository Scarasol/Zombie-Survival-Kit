package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.HelmetLampShader;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 捕获不透明地形的材质，在实体和透明层绘制前应用盔灯。 */
@Mixin(LevelRenderer.class)
public class LampTerrainMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/renderer/LevelRenderer;renderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V"))
    private void zombiekit$solid(LevelRenderer renderer, RenderType type, PoseStack poses, double x, double y, double z,
                                Matrix4f projection, Operation<Void> draw) {
        boolean capture = HelmetLampShader.beginTerrain(type);
        try {
            draw.call(renderer, type, poses, x, y, z, projection);
        } finally {
            if (capture) HelmetLampShader.endTerrain(poses, projection);
        }
    }
}
