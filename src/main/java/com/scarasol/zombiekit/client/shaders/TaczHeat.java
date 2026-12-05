package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.init.ZombieKitTags;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.renderer.item.GunItemTransforms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.List;
import java.util.WeakHashMap;
import org.apache.commons.lang3.tuple.Pair;

public final class TaczHeat {
    private record Shot(ResourceLocation gun, long tick) {}
    private static final WeakHashMap<LivingEntity, Shot> shots = new WeakHashMap<>();

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, GunFireEvent.class, event -> {
            if (!event.getLogicalSide().isClient()) return;
            ItemStack stack = event.getGunItemStack();
            if (stack.getItem() instanceof IGun gun) Minecraft.getInstance().execute(() -> {
                LivingEntity shooter = event.getShooter();
                shots.put(shooter, new Shot(gun.getGunId(stack), shooter.level().getGameTime()));
            });
        });
    }

    public static void firstPerson(BedrockGunModel model, ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        if (!context.firstPerson() || !ThermalShader.drawingGun(context) || stack.is(ZombieKitTags.THERMAL_ITEM_BLACKLIST)) return;
        TimelessAPI.getGunDisplay(stack).ifPresent(display -> ThermalShader.drawGun(context, buffers ->
                draw(model, stack, Minecraft.getInstance().player, context, pose, buffers, display.getModelTexture())));
    }

    static boolean thirdPerson(ItemStack stack, LivingEntity holder, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers) {
        if (!(stack.getItem() instanceof IGun)) return false;
        TimelessAPI.getGunDisplay(stack).ifPresent(display -> {
            Pair<BedrockGunModel, ResourceLocation> lod = display.getLodModel();
            boolean useLod = lod != null && !com.tacz.guns.util.RenderDistance.inRenderHighPolyModelDistance(pose);
            BedrockGunModel model = useLod ? lod.getLeft() : display.getGunModel();
            if (model == null) return;
            pose.pushPose();
            try {
                GunItemTransforms.apply(context, display.getTransform().getScale(), model, pose);
                draw(model, stack, holder, context, pose, buffers, useLod ? lod.getRight() : display.getModelTexture());
            } finally {
                pose.popPose();
            }
        });
        return true;
    }

    public static float firstPersonFlashHeat(InteractionHand hand) {
        LocalPlayer holder = Minecraft.getInstance().player;
        if (holder == null) return 0;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? holder.getMainArm() : holder.getMainArm().getOpposite();
        ItemDisplayContext context = arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        if (!ThermalShader.drawingGun(context)) return 0;
        ItemStack stack = holder.getItemInHand(hand);
        if (stack.is(ZombieKitTags.THERMAL_ITEM_BLACKLIST)) return 0;
        ThermalRegionProvider provider = HeldItemHeat.regions(stack, holder, context);
        if (provider == null) return 1;
        return ThermalRegion.heatFor(provider.getThermalRegions(), ThermalRegion.MUZZLE);
    }

    private static void draw(BedrockGunModel model, ItemStack stack, LivingEntity holder, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, ResourceLocation texture) {
        if (!(stack.getItem() instanceof IGun gun) || holder == null) return;
        ResourceLocation id = gun.getGunId(stack);
        float barrel = gun.hasHeatData(stack) ? TimelessAPI.getCommonGunIndex(id)
                .map(index -> index.getGunData().getHeatData()).filter(data -> data.getHeatMax() > 0)
                .map(data -> Mth.clamp(gun.getHeatAmount(stack) / data.getHeatMax(), 0, 1)).orElse(0f) : 0;
        Shot shot = shots.get(holder);
        float flash = shot != null && id.equals(shot.gun) ? Mth.clamp(1 - (holder.level().getGameTime() - shot.tick) / 3f, 0, 1) : 0;
        GunHeatMapping.Signature signature = GunHeatMapping.get(id).bind(stack, holder, context, barrel, flash, name -> model.getNode(name) != null);
        if (!signature.hot()) return;
        VertexConsumer out = buffers.getBuffer(ThermalEntityMaterial.gun(texture, context.firstPerson()));
        for (BedrockPart root : model.getShouldRender()) drawPart(root, pose, out, signature, signature.whole());
        List<BedrockPart> muzzle = model.getMuzzleFlashPosPath();
        if (!context.firstPerson() && signature.flash() > 0 && muzzle != null && !muzzle.isEmpty()) {
            pose.pushPose();
            for (BedrockPart part : muzzle) part.translateAndRotateAndScale(pose);
            GunFlash.draw(pose, buffers, signature.flash(), context.firstPerson());
            pose.popPose();
        }
    }

    private static void drawPart(BedrockPart part, PoseStack pose, VertexConsumer out, GunHeatMapping.Signature signature,
                                 float parent) {
        if (!part.visible) return;
        float heat = signature.heat(part.name, parent);
        pose.pushPose();
        part.translateAndRotateAndScale(pose);
        if (heat > 0) part.compile(pose.last(), out, 15728880, 0, 1, 1, 1, heat);
        for (BedrockPart child : part.children) drawPart(child, pose, out, signature, heat);
        pose.popPose();
    }
}
