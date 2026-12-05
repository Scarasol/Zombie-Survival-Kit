package com.scarasol.zombiekit.mixin.tacz;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class TaczPlateImpactMixin {
    @Shadow
    private float armorIgnore;

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target =
            "Lcom/tacz/guns/entity/EntityKineticBullet;tacAttackEntity(Lcom/tacz/guns/entity/EntityKineticBullet$MaybeMultipartEntity;FLorg/apache/commons/lang3/tuple/Pair;)V"))
    private void zombiekit$resolvePlateImpact(EntityKineticBullet bullet, EntityKineticBullet.MaybeMultipartEntity target,
                                             float damage, Pair<DamageSource, DamageSource> sources, Operation<Void> attack) {
        float piercing = Mth.clamp(armorIgnore, 0, 1);
        ArmorImpact.resolve(target.core(), sources.getLeft(), sources.getRight(),
                damage * (1 - piercing), damage * piercing, () -> attack.call(bullet, target, damage, sources));
    }
}
