package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.api.client.ThermalItemRenderer;
import com.scarasol.zombiekit.api.client.ThermalItemRegions;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.model.data.ModelData;

final class HeldItemHeat {
    private static final Direction[] FACES = Direction.values();

    static ThermalItemRenderer renderer(ItemStack stack, BakedModel model) {
        IClientItemExtensions extension = IClientItemExtensions.of(stack);
        if (extension instanceof ThermalItemRenderer provider) return provider;
        if (model.isCustomRenderer() && extension.getCustomRenderer() instanceof ThermalItemRenderer provider) {
            return provider;
        }
        return null;
    }

    static ThermalRegionProvider regions(ItemStack stack, net.minecraft.world.entity.LivingEntity holder, ItemDisplayContext context) {
        if (IClientItemExtensions.of(stack) instanceof ThermalItemRegions custom)
            return custom.bindThermalRegions(stack, holder, context);
        if (stack.getItem() instanceof ThermalItemRegions custom)
            return custom.bindThermalRegions(stack, holder, context);
        return null;
    }

    static void drawBlock(ItemStack stack, BlockItem block, int heat, ItemDisplayContext context, PoseStack pose,
                          MultiBufferSource buffers, BakedModel model, ThermalSurfaces surfaces, Iterable<ThermalRegion> regions) {
        boolean masked = regions == null && block != null && surfaces.hasSpriteMasks(block.getBlock());
        RandomSource random = RandomSource.create(42);
        boolean fabulous = block != null && !context.firstPerson() && !(block.getBlock() instanceof net.minecraft.world.level.block.HalfTransparentBlock)
                && !(block.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock);
        for (BakedModel pass : model.getRenderPasses(stack, fabulous)) {
            for (int face = 0; face <= FACES.length; face++) {
                random.setSeed(42);
                for (BakedQuad quad : pass.getQuads(null, face < FACES.length ? FACES[face] : null, random, ModelData.EMPTY, null)) {
                    TextureAtlasSprite original = quad.getSprite();
                    int strength = regions == null ? heat * 17 : Math.round(ThermalRegion.heatFor(regions, original.contents().name()) * 255);
                    TextureAtlasSprite sprite = masked ? surfaces.itemMask(original) : original;
                    if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
                    VertexConsumer out = buffers.getBuffer(ThermalEntityMaterial.bakedItem());
                    int[] vertices = quad.getVertices();
                    int stride = vertices.length / 4;
                    for (int i = 0; i < vertices.length; i += stride) {
                        float u = Float.intBitsToFloat(vertices[i + 4]), v = Float.intBitsToFloat(vertices[i + 5]);
                        if (sprite != original) {
                            u = sprite.getU(original.getUOffset(u));
                            v = sprite.getV(original.getVOffset(v));
                        }
                        out.vertex(pose.last().pose(), Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i + 1]),
                                        Float.intBitsToFloat(vertices[i + 2]))
                                .color(255, sprite == original ? 255 : 0, 255, strength).uv(u, v)
                                .overlayCoords(0).uv2(15728880).normal(0, 1, 0).endVertex();
                    }
                }
            }
        }
    }
}
