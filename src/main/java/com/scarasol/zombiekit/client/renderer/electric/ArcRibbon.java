package com.scarasol.zombiekit.client.renderer.electric;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class ArcRibbon {
    static final RenderType TYPE = RenderType.create("zombiekit_electric_discharge",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 65536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("arc_add", () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                    }, () -> { RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend(); }))
                    .setDepthTestState(new RenderStateShard.DepthTestStateShard("arc_depth", 515))
                    .setCullState(new RenderStateShard.CullStateShard(false))
                    .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                    .createCompositeState(false));

    // 白色主干、浅紫内沿和窄电蓝外沿。
    private static final float[] BAND = {-1, -0.80F, -0.39F, -0.28F, 0.28F, 0.39F, 0.80F, 1};
    private static final int[] RED = {82, 103, 183, 247, 247, 183, 103, 82};
    private static final int[] GREEN = {135, 172, 184, 247, 247, 184, 172, 135};
    private static final int[] BLUE = {255, 255, 250, 255, 255, 250, 255, 255};
    private static final int[] OPACITY = {0, 70, 182, 255, 255, 182, 70, 0};

    private ArcRibbon() {}

    static void draw(VertexConsumer out, Matrix4f pose, Vec3[] points, int count, double radius,
                     double brightness, boolean taper) {
        if (count < 2 || brightness <= 0.014) return;
        Vec3[] previous = null;
        Vec3 previousSide = null;
        for (int i = 0; i < count; i++) {
            Vec3 point = points[i];
            Vec3 tangent = points[Math.min(i + 1, count - 1)].subtract(points[Math.max(0, i - 1)]);
            Vec3 side = tangent.cross(point).normalize();
            if (side.lengthSqr() < 0.01) side = previousSide == null ? new Vec3(1, 0, 0) : previousSide;
            if (previousSide != null && side.dot(previousSide) < 0) side = side.scale(-1);
            double width = radius * (taper ? 1 - 0.94 * i / (points.length - 1.0) : 1);
            Vec3[] ring = new Vec3[BAND.length];
            for (int band = 0; band < BAND.length; band++) ring[band] = point.add(side.scale(width * BAND[band]));
            if (previous != null) {
                for (int j = 0; j < BAND.length - 1; j++) {
                    vertex(out, pose, previous[j], j, brightness);
                    vertex(out, pose, previous[j + 1], j + 1, brightness);
                    vertex(out, pose, ring[j + 1], j + 1, brightness);
                    vertex(out, pose, previous[j], j, brightness);
                    vertex(out, pose, ring[j + 1], j + 1, brightness);
                    vertex(out, pose, ring[j], j, brightness);
                }
            }
            previous = ring;
            previousSide = side;
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Vec3 p, int band, double brightness) {
        out.vertex(pose, (float)p.x, (float)p.y, (float)p.z).color(RED[band], GREEN[band], BLUE[band],
                Mth.clamp((int)(OPACITY[band] * brightness), 0, 255)).endVertex();
    }
}
