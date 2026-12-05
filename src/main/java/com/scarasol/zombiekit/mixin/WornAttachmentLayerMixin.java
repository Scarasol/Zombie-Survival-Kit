package com.scarasol.zombiekit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.renderer.WornAttachmentRenderer;
import com.scarasol.zombiekit.item.api.ArmorAttachmentHost;
import com.scarasol.zombiekit.item.armor.TacticalArmor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class WornAttachmentLayerMixin<T extends LivingEntity,M extends HumanoidModel<T>> extends RenderLayer<T,M> {
    protected WornAttachmentLayerMixin(RenderLayerParent<T,M> parent) { super(parent); }

    @Inject(method="renderArmorPiece", at=@At("HEAD"), cancellable=true)
    private void renderAttachments(PoseStack poses, MultiBufferSource buffers, T wearer, EquipmentSlot slot,
                                   int light, HumanoidModel<T> armorModel, CallbackInfo ci) {
        ItemStack root = wearer.getItemBySlot(slot);
        if (!(root.getItem() instanceof ArmorAttachmentHost)) return;
        WornAttachmentRenderer.render(new WornAttachmentRenderer.Context(poses,buffers,getParentModel(),light,root),slot);
        if (root.getItem() instanceof TacticalArmor) ci.cancel();
    }
}
