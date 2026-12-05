package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.api.client.ThermalEntityRenderer;
import com.scarasol.zombiekit.init.ZombieKitTags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;

public final class EntityHeatGeometry {
    private record Mesh(RenderType material, BufferBuilder.RenderedBuffer vertices, BufferBuilder.RenderedBuffer polygons) {}
    private static final Map<Entity, Mesh> meshes = new IdentityHashMap<>();
    private static final ArrayDeque<BufferBuilder> pool = new ArrayDeque<>();
    private static final ArrayDeque<BufferBuilder> used = new ArrayDeque<>();
    private static boolean collecting;
    private static Entity mainEntity;
    static int reused, fallback;

    static void begin(boolean active) {
        for (Mesh mesh : meshes.values()) {
            if (mesh.vertices != null) mesh.vertices.release();
            if (mesh.polygons != null) mesh.polygons.release();
        }
        meshes.clear();
        pool.addAll(used);
        used.clear();
        collecting = active;
        reused = fallback = 0;
    }

    public static boolean eligible(Entity entity) {
        return collecting && mainEntity == entity && meshes.size() < 128 && !entity.isInvisible() && !entity.isOnFire()
                && !entity.getType().is(ZombieKitTags.THERMAL_ENTITY_BLACKLIST);
    }

    public static Entity mainEntity(Entity entity) {
        Entity previous = mainEntity;
        mainEntity = entity;
        return previous;
    }

    public static boolean ordinary(Entity entity, EntityRenderer<?> renderer) {
        if (!eligible(entity) || !(renderer instanceof MobRenderer<?, ?>) || renderer instanceof ThermalEntityRenderer<?>
                || entity instanceof ThermalRegionProvider || !(entity instanceof LivingEntity living)) return false;
        for (ItemStack item : living.getAllSlots()) if (!item.isEmpty()) return false;
        return true;
    }

    public static final class Capture implements MultiBufferSource {
        private final MultiBufferSource original;
        private final ResourceLocation texture;
        private final BufferBuilder builder;
        private boolean complete = true;
        private final RenderType body;
        private final RenderType polygons;
        private BufferBuilder extra;

        public Capture(MultiBufferSource original, ResourceLocation texture, RenderType body) {
            this(original, texture, body, null);
        }

        public Capture(MultiBufferSource original, ResourceLocation texture, RenderType body, RenderType polygons) {
            this.original = original;
            this.texture = texture;
            this.body = body;
            this.polygons = polygons;
            builder = pool.isEmpty() ? new BufferBuilder(1024) : pool.pop();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            VertexConsumer normal = original.getBuffer(type);
            if (type == polygons && type.format() == DefaultVertexFormat.NEW_ENTITY) {
                if (extra == null) {
                    extra = pool.isEmpty() ? new BufferBuilder(1024) : pool.pop();
                    extra.begin(type.mode(), type.format());
                }
                return VertexMultiConsumer.create(normal, extra);
            }
            if (body != null ? body == type : type == RenderType.entityCutoutNoCull(texture) ||
                    type == RenderType.entitySolid(texture) || type == RenderType.entityCutout(texture)
                    || type == RenderType.entityTranslucent(texture))
                return VertexMultiConsumer.create(normal, builder);
            complete = false;
            return normal;
        }

        public void finish(Entity entity, ResourceLocation mask) {
            BufferBuilder.RenderedBuffer vertices = builder.endOrDiscardIfEmpty();
            BufferBuilder.RenderedBuffer poly = extra == null ? null : extra.endOrDiscardIfEmpty();
            if ((vertices != null || poly != null) && complete && entity != null && !meshes.containsKey(entity)) {
                meshes.put(entity, new Mesh(ThermalEntityMaterial.surface(mask), vertices, poly));
                used.push(builder);
                if (extra != null) used.push(extra);
            } else {
                if (vertices != null) vertices.release();
                if (poly != null) poly.release();
                pool.push(builder);
                if (extra != null) pool.push(extra);
            }
        }
    }

    static boolean has(Entity entity) {
        return meshes.containsKey(entity);
    }

    static boolean draw(RenderTarget main, RenderTarget target, boolean throughWalls) {
        collecting = false;
        if (meshes.isEmpty()) return false;
        int attachment = target.isStencilEnabled() ? GL30.GL_DEPTH_STENCIL_ATTACHMENT : GL30.GL_DEPTH_ATTACHMENT;
        boolean borrow = !throughWalls && main.width == target.width && main.height == target.height
                && main.isStencilEnabled() == target.isStencilEnabled();
        target.bindWrite(false);
        try {
            if (borrow) {
                attach(attachment, main.getDepthTextureId());
                if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                    attach(attachment, target.getDepthTextureId());
                    borrow = false;
                }
            }
            if (!borrow && !throughWalls) {
                ThermalShader.copyDepth(main, target);
                target.bindWrite(false);
            }
            for (Mesh mesh : meshes.values()) {
                mesh.material.setupRenderState();
                try {
                    RenderSystem.depthMask(!borrow);
                    if (mesh.vertices != null) BufferUploader.drawWithShader(mesh.vertices);
                    if (mesh.polygons != null) BufferUploader.drawWithShader(mesh.polygons);
                    reused++;
                } finally {
                    mesh.material.clearRenderState();
                }
            }
        } finally {
            RenderSystem.depthMask(true);
            if (borrow) attach(attachment, target.getDepthTextureId());
        }
        return !borrow;
    }

    private static void attach(int attachment, int texture) {
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, texture, 0);
    }

    static void end() {
        // BufferUploader consumes the submitted buffers.
        meshes.clear();
        collecting = false;
    }
}
