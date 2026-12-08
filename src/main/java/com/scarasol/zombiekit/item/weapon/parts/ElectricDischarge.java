package com.scarasol.zombiekit.item.weapon.parts;

import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.util.SonaLottery;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitDamageTypes;
import com.scarasol.zombiekit.init.ZombieKitSounds;
import com.scarasol.zombiekit.network.ElectricArcPacket;
import com.scarasol.zombiekit.network.NetworkHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class ElectricDischarge {

    public static final String LIGHTNING_INTERACTION = "ZombieKitElectricInteraction";

    private static final String STUN_UNTIL = "ZombieKitElectricStunUntil";
    private static final String IMMUNITY_UNTIL = "ZombieKitElectricImmunityUntil";
    private static final String ACTIVE_IMMUNITY_UNTIL = "ZombieKitElectricActiveImmunityUntil";
    private static final Map<LivingEntity, MobEffectInstance> STUNS = new WeakHashMap<>();

    public record Target(LivingEntity entity, int parent) {}

    public static boolean canHit(LivingEntity attacker, LivingEntity target) {
        if (target == attacker || target.isRemoved() || target.isSpectator() || target instanceof ArmorStand stand && stand.isMarker()
                || attacker.isAlliedTo(target) || target.isAlliedTo(attacker))
            return false;
        if (target instanceof TamableAnimal animal && animal.isTame()
                || target instanceof AbstractHorse horse && horse.isTamed())
            return false;
        return !(attacker instanceof Player player && target instanceof Player other) || player.canHarmPlayer(other);
    }

    public static Vec3 position(LivingEntity entity) {
        return new Vec3(entity.getX(), entity.getY(0.5), entity.getZ());
    }

    public static boolean hasLineOfSight(LivingEntity from, LivingEntity to) {
        return from.level().clip(new ClipContext(position(from), position(to), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, from)).getType() == HitResult.Type.MISS;
    }

    public static List<LivingEntity> findTargets(LivingEntity attacker, LivingEntity first, int limit, double radius) {
        return findChain(attacker, first, limit, radius).stream().map(Target::entity).toList();
    }

    public static List<Target> findChain(LivingEntity attacker, LivingEntity first, int limit, double radius) {
        List<Target> targets = new ArrayList<>();
        if (limit <= 0 || !canHit(attacker, first) || attacker.level() != first.level() || attacker.distanceToSqr(first) > radius * radius)
            return targets;
        targets.add(new Target(first, -1));
        int parent = 0;
        while (parent >= 0 && targets.size() < Math.min(limit, 6)) {
            LivingEntity from = targets.get(parent).entity();
            LivingEntity next = attacker.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(4),
                            candidate -> targets.stream().noneMatch(target -> target.entity() == candidate)
                                    && candidate.isAlive() && canHit(attacker, candidate)
                                    && attacker.distanceToSqr(candidate) <= radius * radius
                                    && position(from).distanceToSqr(position(candidate)) <= 16 && hasLineOfSight(from, candidate))
                    .stream().min(Comparator.comparingDouble((LivingEntity candidate) -> position(from).distanceToSqr(position(candidate)))
                            .thenComparingInt(candidate -> candidate.getId())).orElse(null);
            if (next == null) {
                parent = targets.get(parent).parent();
            } else {
                targets.add(new Target(next, parent));
                parent = targets.size() - 1;
            }
        }
        return targets;
    }

    public static boolean canParalyze(LivingEntity target, boolean active) {
        CompoundTag data = target.getPersistentData();
        long time = target.level().getGameTime();
        if (time < data.getLong(active ? ACTIVE_IMMUNITY_UNTIL : IMMUNITY_UNTIL))
            return false;
        MobEffectInstance stun = target.getEffect(SonaMobEffects.STUN.get());
        if (stun == null)
            return true;
        return active && STUNS.get(target) == stun && !stun.isInfiniteDuration()
                && time < data.getLong(STUN_UNTIL) && stun.getAmplifier() == 0
                && stun.getDuration() <= data.getLong(STUN_UNTIL) - time;
    }

    public static boolean paralyze(LivingEntity attacker, LivingEntity target, int duration, boolean active) {
        if (!target.isAlive() || !canParalyze(target, active))
            return false;
        MobEffectInstance stun = target.getEffect(SonaMobEffects.STUN.get());
        if (stun != null)
            duration = Math.max(duration, stun.getDuration());
        if (!target.addEffect(new MobEffectInstance(SonaMobEffects.STUN.get(), duration, 0, false, false), attacker))
            return false;
        // Only upgrade our own live effect, never a removed and replaced stun from another source.
        STUNS.put(target, target.getEffect(SonaMobEffects.STUN.get()));
        long until = target.level().getGameTime() + duration;
        CompoundTag data = target.getPersistentData();
        data.putLong(STUN_UNTIL, until);
        data.putLong(IMMUNITY_UNTIL, until + 60);
        if (active)
            data.putLong(ACTIVE_IMMUNITY_UNTIL, until + 60);
        return true;
    }

    public static void lightningInteraction(LivingEntity attacker, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel serverLevel) || !target.isAlive())
            return;
        // Never spawn or tick this bolt: only the struck entity's vanilla interaction is needed.
        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(serverLevel);
        if (lightning == null)
            return;
        lightning.moveTo(target.position());
        lightning.setDamage(0);
        lightning.getPersistentData().putBoolean(LIGHTNING_INTERACTION, true);
        if (attacker instanceof ServerPlayer player)
            lightning.setCause(player);
        if (!ForgeEventFactory.onEntityStruckByLightning(target, lightning))
            target.thunderHit(serverLevel, lightning);
    }

    public static void release(LivingEntity attacker, LivingEntity first, float damage, int limit, double radius,
                               int duration, SonaLottery paralysis) {
        if (!(attacker.level() instanceof ServerLevel serverLevel) || damage <= 0)
            return;
        List<Target> targets = findChain(attacker, first, limit, radius);
        if (targets.isEmpty())
            return;
        DamageSource source = ZombieKitDamageTypes.damageSource(serverLevel.registryAccess(), ZombieKitDamageTypes.ELECTRIC, attacker);
        List<ElectricArcPacket.Node> nodes = new ArrayList<>();
        nodes.add(new ElectricArcPacket.Node(attacker.getId(), position(attacker), -1));
        for (Target entry : targets)
            nodes.add(new ElectricArcPacket.Node(entry.entity().getId(), position(entry.entity()), entry.parent() + 1));
        for (Target entry : targets) {
            LivingEntity target = entry.entity();
            if (!target.isAlive())
                continue;
            // Vanilla replaces pigs and villagers instead of dealing lightning damage to the old entity.
            boolean conversion = target instanceof Pig || target instanceof Villager;
            if (conversion && !target.isInvulnerableTo(source)) {
                lightningInteraction(attacker, target);
                if (target.isRemoved())
                    continue;
            }
            target.invulnerableTime = 0;
            if (target.hurt(source, (float) (damage * CommonConfig.DAMAGE_COEFFICIENT.get())) && target.isAlive()) {
                if (!conversion)
                    lightningInteraction(attacker, target);
                if (target.isAlive() && canParalyze(target, paralysis == null) && (paralysis == null || paralysis.draw()))
                    paralyze(attacker, target, duration, paralysis == null);
            }
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 8, 0.15, 0.2, 0.15, 0.02);
        }
        serverLevel.playSound(null, first.blockPosition(), ZombieKitSounds.electric_discharge.get(), attacker.getSoundSource(), 1, 1);
        ElectricArcPacket packet = new ElectricArcPacket(serverLevel.dimension().location(), serverLevel.random.nextLong(), nodes);
        NetworkHandler.PACKET_HANDLER.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                attacker.getX(), attacker.getY(), attacker.getZ(), 48, serverLevel.dimension())), packet);
    }
}
