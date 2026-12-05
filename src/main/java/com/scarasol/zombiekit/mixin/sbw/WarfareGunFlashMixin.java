package com.scarasol.zombiekit.mixin.sbw;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.shaders.GunFlash;
import com.scarasol.zombiekit.client.shaders.GunHeatMapping;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import com.scarasol.zombiekit.init.ZombieKitTags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;

@Pseudo
@Mixin(targets = "com.atsuishio.superbwarfare.client.animation.AnimationHelper", remap = false)
public class WarfareGunFlashMixin {
    @Unique private static final ResourceLocation ZOMBIEKIT_FLARE = new ResourceLocation("superbwarfare", "textures/particle/flare.png");

    @Inject(method = "handleShootFlare(Ljava/lang/String;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/MultiBufferSource;IDDDD)V",
            at = @At(value = "FIELD", target = "Lcom/atsuishio/superbwarfare/client/renderer/ModRenderTypes;MUZZLE_FLASH_TYPE:Ljava/util/function/Function;"))
    private static void zombiekit$drawFlash(String name, PoseStack pose, ItemStack stack, GeoBone bone, MultiBufferSource buffers,
                                            int light, double x, double y, double z, double size, CallbackInfo ci) {
        ItemDisplayContext context = ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        if (!ThermalShader.drawingGun(context) || stack.is(ZombieKitTags.THERMAL_ITEM_BLACKLIST)) return;
        GunHeatMapping.Signature signature = GunHeatMapping.get(BuiltInRegistries.ITEM.getKey(stack.getItem()))
                .bind(stack, ThermalShader.gunHolder(), context, 0, 1, name::equals);
        float heat = signature.heat(name, signature.flash());
        if (heat > 0) ThermalShader.drawGun(context, source -> GunFlash.draw(pose, source, heat, true, ZOMBIEKIT_FLARE, 1, true));
    }
}
