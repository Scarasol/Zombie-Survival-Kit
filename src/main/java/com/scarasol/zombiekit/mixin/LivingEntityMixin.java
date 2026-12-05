package com.scarasol.zombiekit.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Shadow public abstract ItemStack getMainHandItem();
    @Shadow protected float lastHurt;

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void resolveArmorImpact(LivingEntity wearer, DamageSource source, float damage, Operation<Void> original) {
        ArmorImpact.resolveSingle(wearer, source, () -> original.call(wearer, source, damage));
    }

    @Inject(method = "hurt", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/WalkAnimationState;setSpeed(F)V"))
    private void blockWithAttachment(DamageSource source, float remainingDamage, CallbackInfoReturnable<Boolean> cir,
                                          @Local(index = 3) float incomingDamage) {
        LivingEntity wearer = (LivingEntity)(Object)this;
        // The shield has resolved, and the vanilla cooldown has not been updated yet.
        if (remainingDamage <= 0 || (wearer.invulnerableTime > 10 && remainingDamage <= lastHurt
                && !source.is(DamageTypeTags.BYPASSES_COOLDOWN))) return;
        if (ArmorImpact.tryBlock(wearer, source, incomingDamage)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getAttackAnim", cancellable = true, at = @At("RETURN"))
    private void onGetAttackAnim(float p_21325_, CallbackInfoReturnable<Float> cir){
        if (getMainHandItem().is(ZombieKitItems.FLAMETHROWER.get()))
            cir.setReturnValue(0f);
    }
}
