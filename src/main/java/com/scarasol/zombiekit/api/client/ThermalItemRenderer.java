package com.scarasol.zombiekit.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Implement on an item's IClientItemExtensions or custom item renderer. */
public interface ThermalItemRenderer {
    /** Draw heat geometry using ThermalEntityMaterial.mask(texture), in the transformed item's model coordinates. */
    void renderThermal(ItemStack stack, LivingEntity holder, ItemDisplayContext context, float partialTick,
                       PoseStack pose, MultiBufferSource buffers);
}
