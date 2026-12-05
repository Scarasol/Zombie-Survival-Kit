package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

import java.util.WeakHashMap;

public final class TaczFlashParticles {
    private static final WeakHashMap<Object, Float> emitters = new WeakHashMap<>();
    private static final MultiBufferSource.BufferSource particles = MultiBufferSource.immediate(new BufferBuilder(256));

    public static void mark(Object emitter, float heat) {
        if (heat > 0) emitters.put(emitter, heat);
    }

    public static VertexConsumer capture(Object emitter, ResourceLocation texture, VertexConsumer original) {
        if (!ThermalShader.drawingGun(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) return original;
        Float heat = emitters.get(emitter);
        if (heat == null) return original;
        VertexConsumer mask = flashBuffer(particles, texture, heat);
        return VertexMultiConsumer.create(original, mask);
    }

    public static VertexConsumer flashBuffer(MultiBufferSource buffers, ResourceLocation texture, float heat) {
        return new VertexConsumerWrapper(buffers.getBuffer(ThermalEntityMaterial.gun(texture, true))) {
            @Override
            public VertexConsumer color(int red, int green, int blue, int alpha) {
                return super.color(255, 0, 255, Math.round(alpha * heat));
            }
        };
    }

    public static void finish() {
        ThermalShader.drawGun(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, buffers -> particles.endBatch());
    }
}
