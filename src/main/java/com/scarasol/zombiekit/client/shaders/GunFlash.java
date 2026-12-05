package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

public final class GunFlash {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/particle/flash.png");

    public static void draw(PoseStack pose, MultiBufferSource buffers, float heat, boolean firstPerson) {
        draw(pose, buffers, heat, firstPerson, TEXTURE, 0.12f, false);
    }

    public static void draw(PoseStack pose, MultiBufferSource buffers, float heat, boolean firstPerson,
                            ResourceLocation texture, float size, boolean flipV) {
        VertexConsumer out = buffers.getBuffer(ThermalEntityMaterial.gun(texture, firstPerson));
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0;
            int v = i >= 2 ? 1 : 0;
            out.vertex(pose.last().pose(), (u - 0.5f) * size, (v - 0.5f) * size, 0)
                    .color(1f, 0f, 1f, heat).uv(u, flipV ? 1 - v : v).overlayCoords(0).uv2(15728880).normal(0, 0, 1).endVertex();
        }
    }
}
