package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.client.model.ZombieKitGeoItemModel;
import com.scarasol.zombiekit.item.armor.TacticalArmor;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.RenderUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** 将基岩模型的根骨骼挂在穿戴者对应的原版骨骼上。 */
public class WornAttachmentRenderer {
    public record Context(PoseStack poses, MultiBufferSource buffers, HumanoidModel<?> model, int light, ItemStack root) {}
    public interface Renderer { void render(Context context, ArmorLoadout.Entry entry); }
    private static final Map<Item, Renderer> RENDERERS = new HashMap<>();
    private static final GeoObjectRenderer<?> GEO = new GeoObjectRenderer<>(new ZombieKitGeoItemModel<>());
    public static void register(Item item, Renderer renderer) { RENDERERS.put(item, renderer); }
    public static void register(Item item, String model, String texture) {
        register(item, (ctx, entry) -> draw(ctx, model, texture, null));
    }
    public static void render(Context ctx, EquipmentSlot slot) {
        if (ctx.root.getItem() instanceof TacticalArmor) draw(ctx, "tactical_uniform", "base/uniform", slot);
        ArrayList<ArmorLoadout.Entry> entries = new ArrayList<ArmorLoadout.Entry>();
        ArmorLoadout.collect(entries, slot, ctx.root, java.util.List.of());
        for (ArmorLoadout.Entry entry : entries) {
            Renderer renderer = RENDERERS.get(entry.stack().getItem());
            if (renderer != null) renderer.render(ctx, entry);
        }
    }
    public static void draw(Context ctx, String model, String texture, EquipmentSlot slot) {
        BakedGeoModel geo = GeckoLibCache.getBakedModels().get(new ResourceLocation("zombiekit", "geo/" + model + ".geo.json"));
        if (geo == null) return;
        String color = Camouflage.of(ctx.root).id;
        ResourceLocation atlas = new ResourceLocation("zombiekit", "textures/entities/armor/" + texture + "_" + color + ".png");
        VertexConsumer buffer = ItemRenderer.getArmorFoilBuffer(ctx.buffers, RenderType.entityCutout(atlas), false, ctx.root.hasFoil());
        for (GeoBone bone : geo.topLevelBones()) {
            if (bone.getCubes().isEmpty() && bone.getChildBones().isEmpty()) continue;
            String name = bone.getName();
            EquipmentSlot region = switch (name) {
                case "Head" -> EquipmentSlot.HEAD;
                case "RightLeg", "LeftLeg" -> EquipmentSlot.LEGS;
                case "RightShoes", "LeftShoes" -> EquipmentSlot.FEET;
                default -> EquipmentSlot.CHEST;
            };
            if (slot != null && slot != region) continue;
            ModelPart parent = switch (name) {
                case "Head" -> ctx.model.head;
                case "RightArm" -> ctx.model.rightArm;
                case "LeftArm" -> ctx.model.leftArm;
                case "RightLeg", "RightShoes" -> ctx.model.rightLeg;
                case "LeftLeg", "LeftShoes" -> ctx.model.leftLeg;
                default -> ctx.model.body;
            };
            ctx.poses.pushPose();
            parent.translateAndRotate(ctx.poses);
            ctx.poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
            RenderUtils.translateAwayFromPivotPoint(ctx.poses, bone);
            drawBone(ctx, bone, buffer);
            ctx.poses.popPose();
        }
    }
    private static void drawBone(Context ctx, GeoBone bone, VertexConsumer buffer) {
        ctx.poses.pushPose();
        RenderUtils.prepMatrixForBone(ctx.poses, bone);
        GEO.renderCubesOfBone(ctx.poses, bone, buffer, ctx.light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        for (GeoBone child : bone.getChildBones()) drawBone(ctx, child, buffer);
        ctx.poses.popPose();
    }
}
