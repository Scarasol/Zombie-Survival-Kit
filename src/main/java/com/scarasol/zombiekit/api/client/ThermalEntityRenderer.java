package com.scarasol.zombiekit.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;

/** Implement on the entity renderer. The pose already includes the interpolated entity position and render offset. */
public interface ThermalEntityRenderer<T extends Entity> {
    /**
     * Draw the animated model or selected parts with ThermalEntityMaterial.mask(texture).
     * The texture's red channel is heat, green is surface detail, alpha is coverage.
     * Model vertex alpha scales heat for this draw. Rendering nothing gives a cold signature.
     */
    void renderThermal(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers);
}
