package com.scarasol.zombiekit.mixin.sbw;

import com.atsuishio.superbwarfare.data.gun.GunData;
import com.atsuishio.superbwarfare.item.gun.GunGeoItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.client.shaders.GunHeatMapping;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import com.scarasol.zombiekit.init.ZombieKitTags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.RenderUtils;

@Pseudo
@Mixin(targets = "com.atsuishio.superbwarfare.client.renderer.CustomGunRenderer", remap = false)
public abstract class WarfareGunHeatMixin extends GeoItemRenderer<GunGeoItem> {
    private WarfareGunHeatMixin(GeoModel<GunGeoItem> model) {
        super(model);
    }

    @Inject(method = "renderIlluminatedBones", at = @At(value = "INVOKE",
            target = "Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;topLevelBones()Ljava/util/List;"))
    private void zombiekit$drawHeat(BakedGeoModel model, PoseStack pose, MultiBufferSource buffers, GunGeoItem gun,
                                    RenderType type, VertexConsumer buffer, float tick, int light, int overlay,
                                    float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (!ThermalShader.drawingGun(renderPerspective) || currentItemStack.is(ZombieKitTags.THERMAL_ITEM_BLACKLIST)) return;
        GunData data = GunData.from(currentItemStack);
        float barrel = Mth.clamp((float) (data.heat.get() / 100), 0, 1);
        float flash = Mth.clamp(data.shootAnimationTimer.get() / 3f, 0, 1);
        GunHeatMapping.Signature signature = GunHeatMapping.get(BuiltInRegistries.ITEM.getKey(gun)).bind(currentItemStack, ThermalShader.gunHolder(),
                renderPerspective, barrel, flash, name -> model.getBone(name).isPresent());
        if (!signature.hot()) return;
        ThermalShader.drawGun(renderPerspective, source -> {
            VertexConsumer out = source.getBuffer(ThermalEntityMaterial.gun(getTextureLocation(gun), renderPerspective.firstPerson()));
            for (GeoBone root : model.topLevelBones()) zombiekit$drawBone(root, pose, out, signature, signature.whole());
        });
    }

    @Unique
    private void zombiekit$drawBone(GeoBone bone, PoseStack pose, VertexConsumer out, GunHeatMapping.Signature signature,
                                    float parent) {
        if (bone.getName().equalsIgnoreCase("lefthand") || bone.getName().equalsIgnoreCase("righthand")) return;
        pose.pushPose();
        RenderUtils.prepMatrixForBone(pose, bone);
        float heat = signature.heat(bone.getName(), parent);
        if (heat > 0) {
            for (GeoCube cube : bone.getCubes()) {
                pose.pushPose();
                renderCube(pose, cube, out, 15728880, 0, 1, 1, 1, heat);
                pose.popPose();
            }
        }
        if (!bone.isHidingChildren())
            for (GeoBone child : bone.getChildBones()) zombiekit$drawBone(child, pose, out, signature, heat);
        pose.popPose();
    }
}
