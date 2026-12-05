package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scarasol.zombiekit.item.armor.TacticalArmor;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

@Mixin(Inventory.class)
public abstract class InventoryArmorWearMixin {
    @WrapOperation(method = "hurtArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"))
    private void hurtArmorAttachment(ItemStack host, int damage, LivingEntity wearer, Consumer<LivingEntity> onBreak,
                                    Operation<Void> original, @Local(index = 7) int slotIndex,
                                    @Local(argsOnly = true) DamageSource source) {
        EquipmentSlot slot = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, slotIndex);
        if (ArmorImpact.absorbsArmorWear(wearer, slot, source)) return;
        if (slot == EquipmentSlot.FEET && host.getItem() instanceof TacticalArmor
                && wearer.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof TacticalArmor
                && ArmorImpact.absorbsArmorWear(wearer, EquipmentSlot.LEGS, source)) return;
        original.call(host, damage, wearer, onBreak);
    }
}
