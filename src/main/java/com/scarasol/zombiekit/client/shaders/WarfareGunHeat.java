package com.scarasol.zombiekit.client.shaders;

import com.atsuishio.superbwarfare.client.renderer.CustomGunRenderer;
import com.atsuishio.superbwarfare.item.gun.GunGeoItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

final class WarfareGunHeat {
    // The upstream renderer owns the pose and LOD. Only the illuminated-bones hook submits heat geometry.
    private static final VertexConsumer DISCARD = new VertexConsumer() {
        public VertexConsumer vertex(double x, double y, double z) { return this; }
        public VertexConsumer color(int r, int g, int b, int a) { return this; }
        public VertexConsumer uv(float u, float v) { return this; }
        public VertexConsumer overlayCoords(int u, int v) { return this; }
        public VertexConsumer uv2(int u, int v) { return this; }
        public VertexConsumer normal(float x, float y, float z) { return this; }
        public void endVertex() {}
        public void defaultColor(int r, int g, int b, int a) {}
        public void unsetDefaultColor() {}
    };
    private static final MultiBufferSource DISCARD_MODEL = type -> DISCARD;

    static boolean thirdPerson(ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        if (!(stack.getItem() instanceof GunGeoItem)) return false;
        BlockEntityWithoutLevelRenderer renderer = IClientItemExtensions.of(stack).getCustomRenderer();
        if (!(renderer instanceof CustomGunRenderer<?>)) return false;
        renderer.renderByItem(stack, context, pose, DISCARD_MODEL, 15728880, 0);
        return true;
    }
}
