package com.scarasol.zombiekit.item.weapon.parts;

import com.scarasol.zombiekit.item.api.ModifiableWeapon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;

public class ElectricChargingParts extends ChargingParts {

    public ElectricChargingParts(Properties properties, int partsLevel) {
        super(properties, partsLevel);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemstack, Level world, @NotNull List<Component> list, @NotNull TooltipFlag flag) {
        super.appendHoverText(itemstack, world, list, flag);
        list.add(Component.translatable("item.zombiekit.general_parts.description"));
        list.add(Component.translatable("item.zombiekit.electric_charging_parts.description_" + (getPartsLevel() + 1)));
    }

    @Override
    public void attack(ServerLevel serverLevel, LivingEntity attacker, float damage) {
        ItemStack itemStack = attacker.getMainHandItem();
        if (!(itemStack.getItem() instanceof ModifiableWeapon) || isOnCoolDown(itemStack, serverLevel.getGameTime()))
            return;
        Vec3 start = attacker.getEyePosition();
        Vec3 direction = attacker.getViewVector(1).scale(getRange());
        EntityHitResult aimed = ProjectileUtil.getEntityHitResult(serverLevel, attacker, start, start.add(direction),
                attacker.getBoundingBox().expandTowards(direction).inflate(1),
                candidate -> candidate instanceof LivingEntity living && living.isAlive() && ElectricDischarge.canHit(attacker, living)
                        && attacker.distanceToSqr(living) <= getRange() * getRange() && ElectricDischarge.hasLineOfSight(attacker, living));
        LivingEntity target = aimed != null ? (LivingEntity) aimed.getEntity()
                : serverLevel.getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(getRange()),
                        candidate -> candidate.isAlive() && ElectricDischarge.canHit(attacker, candidate)
                                && attacker.distanceToSqr(candidate) <= getRange() * getRange()
                                && shouldTakeEffect(attacker, candidate) && ElectricDischarge.hasLineOfSight(attacker, candidate))
                .stream().min(Comparator.comparingDouble((LivingEntity candidate) -> -attacker.getViewVector(1)
                                .dot(candidate.position().subtract(attacker.position()).normalize()))
                        .thenComparingDouble(candidate -> attacker.distanceToSqr(candidate)))
                .orElse(null);
        if (target == null)
            return;
        setCooldownTime(itemStack, serverLevel.getGameTime());
        partsEffect(target, attacker, damage);
    }

    @Override
    public void partsEffect(LivingEntity target, LivingEntity attacker, float damage) {
        float actualDamage;
        int partsLevel = getPartsLevel();
        if (partsLevel == 0)
            actualDamage = damage * 0.6f;
        else if (partsLevel == 1)
            actualDamage = damage * 0.8f;
        else
            actualDamage = damage;
        ElectricDischarge.release(attacker, target, actualDamage, partsLevel + 4, 8, 30 + partsLevel * 5, null);
    }

    @Override
    public double getRange() {
        return 5;
    }
}
