package com.scarasol.zombiekit.mixin.sbw;

import com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ProjectileEntity.class, remap = false)
public abstract class WarfarePlateImpactMixin {
    @WrapOperation(method = "performDamage", at = @At(value = "INVOKE", target =
            "Lcom/atsuishio/superbwarfare/tools/DamageHandlerKt;forceHurt(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean zombiekit$recordPlateDamage(Entity target, DamageSource source, float damage, Operation<Boolean> attack,
                                               @Share("armorImpact") LocalRef<ArmorImpact> impactRef) {
        ArmorImpact impact = impactRef.get();
        if (impact == null) {
            if (!(target instanceof LivingEntity wearer) || target.level().isClientSide() || !ArmorLoadout.hasAttachments(wearer)) {
                return attack.call(target, source, damage);
            }
            impact = new ArmorImpact(wearer);
            impactRef.set(impact);
        }
        impact.recordLethalRemainder(source, damage);
        return impact.withSources(source, null, () -> attack.call(target, source, damage));
    }

    @Inject(method = "performDamage", at = @At("RETURN"))
    private void zombiekit$finishPlateImpact(Entity target, float damage, boolean headshot, CallbackInfo ci,
                                            @Share("armorImpact") LocalRef<ArmorImpact> impactRef) {
        ArmorImpact impact = impactRef.get();
        if (impact != null) impact.finish();
    }
}
