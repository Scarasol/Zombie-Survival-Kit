package com.scarasol.zombiekit.test;

import com.mojang.authlib.GameProfile;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.util.SonaLottery;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitDamageTypes;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.api.ModifiableWeapon;
import com.scarasol.zombiekit.item.api.Parts.PartsType;
import com.scarasol.zombiekit.item.weapon.parts.*;
import com.scarasol.zombiekit.network.ElectricArcPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class ElectricPartsTests {

    private static Vec3 position(GameTestHelper test, double x, double z) {
        return Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(0, 10, 0))).add(x, 0, z);
    }

    private static Player player(GameTestHelper test) {
        for (int x = -1; x <= 8; x++) for (int y = 9; y <= 13; y++) for (int z = -1; z <= 9; z++)
            test.getLevel().setBlockAndUpdate(test.absolutePos(new BlockPos(x, y, z)),
                    y == 9 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        Player player = test.makeMockSurvivalPlayer();
        player.setPos(position(test, 3, 0));
        player.setYRot(0);
        player.setXRot(0);
        player.setOnGround(true);
        return player;
    }

    private static <T extends Mob> T mob(GameTestHelper test, EntityType<T> type, double x, double z) {
        T mob = type.create(test.getLevel());
        mob.setPos(position(test, x, z));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setPersistenceRequired();
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.setHealth(1000);
        test.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void fresh(Mob target) {
        target.setHealth(1000);
        target.invulnerableTime = 0;
        target.removeAllEffects();
        target.getPersistentData().remove("ZombieKitElectricStunUntil");
        target.getPersistentData().remove("ZombieKitElectricImmunityUntil");
        target.getPersistentData().remove("ZombieKitElectricActiveImmunityUntil");
    }

    private static void charge(Player player) {
        for (int i = 0; i < 40; i++) player.tick();
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
    }

    @GameTest(template = "shelter/touring_car")
    public static void iceAndFireActiveIgnoreRecentHitCooldown(GameTestHelper test) {
        Player player = player(test);
        ItemStack weapon = ZombieKitItems.NETHERITE_MACHETE.get().getDefaultInstance();
        player.getInventory().setItem(0, weapon);
        Zombie target = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie reference = mob(test, EntityType.ZOMBIE, 10, 2);
        List<ChargingParts> parts = List.of(
                (ChargingParts) ZombieKitItems.PRIMARY_FREEZING_CHARGING_PARTS.get(),
                (ChargingParts) ZombieKitItems.IMPROVED_FREEZING_CHARGING_PARTS.get(),
                (ChargingParts) ZombieKitItems.ADVANCED_FREEZING_CHARGING_PARTS.get(),
                (ChargingParts) ZombieKitItems.PRIMARY_BURNING_CHARGING_PARTS.get(),
                (ChargingParts) ZombieKitItems.IMPROVED_BURNING_CHARGING_PARTS.get(),
                (ChargingParts) ZombieKitItems.ADVANCED_BURNING_CHARGING_PARTS.get());
        for (ChargingParts part : parts) {
            fresh(target);
            fresh(reference);
            charge(player);
            player.attack(target);
            test.assertTrue(target.invulnerableTime > 10, "Physical attack did not create hurt cooldown");
            reference.setHealth(target.getHealth());
            float before = target.getHealth();
            part.partsEffect(reference, player, 10);
            part.setCooldownTime(weapon, test.getLevel().getGameTime() - part.getChargingTime());
            part.attack(test.getLevel(), player, 10);
            test.assertTrue(reference.getHealth() < before && Math.abs(target.getHealth() - reference.getHealth()) < 0.01,
                    "Recent hit swallowed or reduced active damage: " + part);
            test.assertTrue(part.isOnCoolDown(weapon, test.getLevel().getGameTime()), "Active cooldown was lost");
            fresh(target);
            target.setInvulnerable(true);
            part.partsEffect(target, player, 10);
            test.assertTrue(target.getHealth() == 1000, "Active bypassed actual damage immunity: " + part);
            target.setInvulnerable(false);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void sparseChainAndTargetFilters(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie second = mob(test, EntityType.ZOMBIE, 5, 4.5);
        Zombie third = mob(test, EntityType.ZOMBIE, 1, 4.5);
        Pig neutral = mob(test, EntityType.PIG, 3, 3);
        Wolf pet = mob(test, EntityType.WOLF, 3, 2.5);
        pet.tame(player);
        List<net.minecraft.world.entity.LivingEntity> chain = ElectricDischarge.findTargets(player, first, 5, 6);
        test.assertTrue(chain.equals(List.of(first, neutral, second, third)), "Chain did not include the neutral target and sparse enemies");
        test.assertTrue(!chain.contains(pet), "Chain selected a pet");
        test.assertTrue(ElectricDischarge.findTargets(player, first, 1, 6).equals(List.of(first)), "Target cap was ignored");
        test.assertTrue(ElectricDischarge.findTargets(player, first, 0, 6).isEmpty(), "Zero cap accepted a target");
        first.setHealth(0);
        test.assertTrue(ElectricDischarge.findTargets(player, first, 5, 6).size() == 4, "Killed primary stopped the chain");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void wallsRadiusAndCaps(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie second = mob(test, EntityType.ZOMBIE, 3, 5);
        for (int x = 1; x <= 5; x++) for (int y = 10; y <= 12; y++)
            test.getLevel().setBlockAndUpdate(test.absolutePos(new BlockPos(x, y, 4)), Blocks.STONE.defaultBlockState());
        test.assertTrue(ElectricDischarge.findTargets(player, first, 6, 8).size() == 1, "Chain went through a wall");
        second.setPos(position(test, 3, 6.1));
        test.assertTrue(ElectricDischarge.findTargets(player, first, 6, 8).size() == 1, "Chain exceeded four-block hop");
        for (int x = 1; x <= 5; x++) for (int y = 10; y <= 12; y++)
            test.getLevel().setBlockAndUpdate(test.absolutePos(new BlockPos(x, y, 4)), Blocks.AIR.defaultBlockState());
        second.setPos(position(test, 3, 5));
        mob(test, EntityType.ZOMBIE, 3, 7);
        test.assertTrue(ElectricDischarge.findTargets(player, first, 6, 6).size() == 2, "Passive exceeded attacker radius");
        for (int i = 0; i < 6; i++) mob(test, EntityType.ZOMBIE, 2 + i * 0.3, 3);
        test.assertTrue(ElectricDischarge.findTargets(player, first, 5, 6).size() == 5, "Passive target cap changed");
        test.assertTrue(ElectricDischarge.findTargets(player, first, 99, 8).size() == 6, "Active exceeded packet-safe hard cap");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", timeoutTicks = 130)
    public static void paralysisPriorityAndExpiry(GameTestHelper test) {
        Player player = player(test);
        Zombie target = mob(test, EntityType.ZOMBIE, 3, 2);
        test.assertTrue(ElectricDischarge.paralyze(player, target, 25, false), "Initial passive stun failed");
        test.assertTrue(!ElectricDischarge.paralyze(player, target, 25, false), "Passive refreshed its stun");
        test.assertTrue(ElectricDischarge.paralyze(player, target, 40, true), "Active did not upgrade passive");
        test.assertTrue(target.getEffect(SonaMobEffects.STUN.get()).getDuration() == 40, "Stun durations were added");
        test.assertTrue(!ElectricDischarge.paralyze(player, target, 40, true), "Another active bypassed target lockout");
        test.runAfterDelay(42, () -> {
            test.assertTrue(!target.hasEffect(SonaMobEffects.STUN.get()), "Stun did not expire");
            test.assertTrue(!ElectricDischarge.canParalyze(target, true) && !ElectricDischarge.canParalyze(target, false),
                    "Three-second post-stun lockout was missing");
        });
        test.runAfterDelay(102, () -> {
            test.assertTrue(ElectricDischarge.canParalyze(target, true) && ElectricDischarge.canParalyze(target, false),
                    "Electrical resistance became permanent");
            target.addEffect(new MobEffectInstance(SonaMobEffects.STUN.get(), 80));
            test.assertTrue(!ElectricDischarge.paralyze(player, target, 40, true), "Active replaced an unrelated stun");
            test.assertTrue(target.getEffect(SonaMobEffects.STUN.get()).getDuration() == 80, "Unrelated stun duration changed");
            test.succeed();
        });
    }

    @GameTest(template = "shelter/touring_car")
    public static void damageArmorAndRejectedHits(GameTestHelper test) {
        Player player = player(test);
        Zombie target = mob(test, EntityType.ZOMBIE, 3, 2);
        ElectricDischarge.release(player, target, 10, 1, 6, 20, new SonaLottery(100, 0));
        float expected = (float) (10 * CommonConfig.DAMAGE_COEFFICIENT.get());
        test.assertTrue(Math.abs(1000 - target.getHealth() - expected) < 0.01, "Isolated electrical damage was lost or doubled");
        fresh(target);
        target.getAttribute(Attributes.ARMOR).setBaseValue(20);
        ElectricDischarge.release(player, target, 10, 1, 6, 20, new SonaLottery(100, 0));
        test.assertTrue(1000 - target.getHealth() < expected, "Electrical damage bypassed armor");
        fresh(target);
        target.setInvulnerable(true);
        ElectricDischarge.release(player, target, 10, 1, 6, 40, null);
        test.assertTrue(target.getHealth() == 1000 && !target.hasEffect(SonaMobEffects.STUN.get()), "Rejected damage still paralyzed");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void chargedAttackAndSweepOnce(GameTestHelper test) {
        Player player = player(test);
        ItemStack weapon = ZombieKitItems.NETHERITE_MACHETE.get().getDefaultInstance();
        ModifiableWeapon modifiable = (ModifiableWeapon) weapon.getItem();
        modifiable.setBattleParts(weapon, (BattleParts) ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS.get());
        modifiable.setGripParts(weapon, (GripParts) ZombieKitItems.ADVANCED_EXTEND_WEIGHTED_GRIP.get());
        player.getInventory().setItem(0, weapon);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie second = mob(test, EntityType.ZOMBIE, 3.8, 2);
        int[] electricHits = {0};
        int[] physicalHits = {0};
        Consumer<LivingAttackEvent> listener = event -> {
            if (event.getSource().getEntity() != player) return;
            if (event.getSource().is(ZombieKitDamageTypes.ELECTRIC)) electricHits[0]++;
            else if (event.getEntity() == second) physicalHits[0]++;
        };
        MinecraftForge.EVENT_BUS.addListener(listener);
        try {
            for (int i = 0; i < 100; i++) {
                fresh(first);
                fresh(second);
                player.resetAttackStrengthTicker();
                player.attack(first);
            }
            test.assertTrue(electricHits[0] == 0, "Uncharged attacks triggered electricity");
            for (int i = 0; i < 100; i++) {
                charge(player);
                fresh(first);
                fresh(second);
                player.attack(first);
            }
            test.assertTrue(physicalHits[0] >= 100, "Test did not exercise real sweeping attacks");
            test.assertTrue(electricHits[0] == 100, "Expected 50 chains of two targets, got " + electricHits[0]);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void activeCooldownAndNeutralAim(GameTestHelper test) {
        Player player = player(test);
        ItemStack weapon = ZombieKitItems.NETHERITE_KNIFE.get().getDefaultInstance();
        player.getInventory().setItem(0, weapon);
        ElectricChargingParts part = (ElectricChargingParts) ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS.get();
        part.setCooldownTime(weapon, test.getLevel().getGameTime() - 200);
        long before = part.getCooldownTime(weapon);
        part.attack(test.getLevel(), player, 1);
        test.assertTrue(part.getCooldownTime(weapon) == before, "Empty discharge consumed cooldown");
        Villager target = mob(test, EntityType.VILLAGER, 3, 2);
        part.attack(test.getLevel(), player, 1);
        test.assertTrue(target.isRemoved(), "Aimed villager did not receive the active lightning interaction");
        test.assertTrue(part.isOnCoolDown(weapon, test.getLevel().getGameTime()), "Active failed to set cooldown");
        Zombie enemy = mob(test, EntityType.ZOMBIE, 3, 3);
        part.attack(test.getLevel(), player, 1);
        test.assertTrue(enemy.getHealth() == 1000, "Cooldown allowed another discharge");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void chainIncludesSlimeAndArmorStand(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Slime slime = mob(test, EntityType.SLIME, 3, 3);
        slime.setSize(1, true);
        ArmorStand stand = EntityType.ARMOR_STAND.create(test.getLevel());
        stand.setPos(position(test, 3, 4));
        stand.setNoGravity(true);
        test.getLevel().addFreshEntity(stand);
        ArmorStand marker = EntityType.ARMOR_STAND.create(test.getLevel());
        CompoundTag data = new CompoundTag();
        data.putBoolean("Marker", true);
        marker.readAdditionalSaveData(data);
        marker.setPos(position(test, 3, 2.5));
        test.getLevel().addFreshEntity(marker);
        test.assertTrue(ElectricDischarge.findTargets(player, first, 6, 6).equals(List.of(first, slime, stand)),
                "Chain excluded slime or ordinary armor stand, or included a marker");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void chainPassesThroughTrainingDummy(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("dummmmmmy", "target_dummy"));
        test.assertTrue(type != null, "Training dummy runtime dependency is missing");
        LivingEntity dummy = (LivingEntity) type.create(test.getLevel());
        dummy.setPos(position(test, 3, 3));
        test.getLevel().addFreshEntity(dummy);
        Zombie last = mob(test, EntityType.ZOMBIE, 3, 5);
        test.assertTrue(ElectricDischarge.findTargets(player, first, 3, 6).equals(List.of(first, dummy, last)),
                "Training dummy was excluded from the chain");
        int[] hits = {0};
        Consumer<LivingAttackEvent> listener = event -> {
            if (event.getEntity() == dummy && event.getSource().is(ZombieKitDamageTypes.ELECTRIC)) hits[0]++;
        };
        MinecraftForge.EVENT_BUS.addListener(listener);
        try {
            ElectricDischarge.release(player, first, 1, 3, 6, 20, new SonaLottery(100, 0));
            test.assertTrue(hits[0] == 1 && last.getHealth() < 1000, "Electric hit did not reach the dummy and following target");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void chainProtectsTeamsAndTamedAnimals(GameTestHelper test) {
        Player player = player(test);
        FakePlayer other = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "ElectricAlly"));
        test.assertTrue(ElectricDischarge.canHit(player, other), "Unaffiliated player was excluded");
        Wolf pet = mob(test, EntityType.WOLF, 3, 2.5);
        pet.tame(other);
        Horse horse = mob(test, EntityType.HORSE, 3, 3);
        horse.setTamed(true);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie ally = mob(test, EntityType.ZOMBIE, 3, 3.5);
        Cow neutral = mob(test, EntityType.COW, 3, 4);
        Scoreboard scoreboard = test.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.addPlayerTeam(UUID.randomUUID().toString().substring(0, 16));
        try {
            team.setAllowFriendlyFire(true);
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
            scoreboard.addPlayerToTeam(other.getScoreboardName(), team);
            scoreboard.addPlayerToTeam(ally.getScoreboardName(), team);
            test.assertTrue(!ElectricDischarge.canHit(player, other), "Friendly fire allowed a teammate to be selected");
            test.assertTrue(!ElectricDischarge.canHit(player, pet) && !ElectricDischarge.canHit(player, horse),
                    "Another player's pet or a tamed horse was selected");
            test.assertTrue(ElectricDischarge.findTargets(player, first, 6, 6).equals(List.of(first, neutral)),
                    "Protected targets entered the chain or blocked a neutral target");
            test.assertTrue(ElectricDischarge.findTargets(player, ally, 6, 6).isEmpty(), "Ally accepted as primary target");
        } finally {
            scoreboard.removePlayerTeam(team);
        }
        test.assertTrue(!ElectricDischarge.canHit(player, pet), "Pet protection depended on its owner's team");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void activeFindsOffCrosshairNeutral(GameTestHelper test) {
        Player player = player(test);
        ItemStack weapon = ZombieKitItems.NETHERITE_KNIFE.get().getDefaultInstance();
        player.getInventory().setItem(0, weapon);
        Cow target = mob(test, EntityType.COW, 4.5, 3);
        ElectricChargingParts part = (ElectricChargingParts) ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS.get();
        part.setCooldownTime(weapon, test.getLevel().getGameTime() - 200);
        part.attack(test.getLevel(), player, 1);
        test.assertTrue(target.getHealth() < 1000 && target.hasEffect(SonaMobEffects.STUN.get()),
                "Active cone did not acquire an off-crosshair neutral target");
        test.assertTrue(part.isOnCoolDown(weapon, test.getLevel().getGameTime()), "Neutral discharge did not consume cooldown");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void vanillaLightningInteractions(GameTestHelper test) {
        Player player = player(test);
        Creeper creeper = mob(test, EntityType.CREEPER, 3, 2);
        ElectricDischarge.release(player, creeper, 1, 1, 6, 20, new SonaLottery(100, 0));
        test.assertTrue(creeper.isPowered(), "Creeper was not charged");
        test.assertTrue(!creeper.isOnFire() && Math.abs(1000 - creeper.getHealth() - CommonConfig.DAMAGE_COEFFICIENT.get()) < 0.01,
                "Vanilla lightning added fire or a second damage hit");
        MushroomCow cow = mob(test, EntityType.MOOSHROOM, 2, 2);
        ElectricDischarge.lightningInteraction(player, cow);
        test.assertTrue(cow.getVariant() == MushroomCow.MushroomType.BROWN, "Red mooshroom did not turn brown");
        ElectricDischarge.lightningInteraction(player, cow);
        test.assertTrue(cow.getVariant() == MushroomCow.MushroomType.RED, "Brown mooshroom did not turn red");
        Pig pig = mob(test, EntityType.PIG, 4, 2);
        ElectricDischarge.lightningInteraction(player, pig);
        test.assertTrue(pig.isRemoved() && !test.getLevel().getEntities(EntityType.ZOMBIFIED_PIGLIN, pig.getBoundingBox().inflate(0.2), entity -> true).isEmpty(),
                "Pig did not become a zombified piglin");
        Villager villager = mob(test, EntityType.VILLAGER, 3, 3);
        ElectricDischarge.lightningInteraction(player, villager);
        test.assertTrue(villager.isRemoved() && !test.getLevel().getEntities(EntityType.WITCH, villager.getBoundingBox().inflate(0.2), entity -> true).isEmpty(),
                "Villager did not become a witch");
        test.assertTrue(test.getLevel().getEntitiesOfClass(LightningBolt.class, creeper.getBoundingBox().inflate(8)).isEmpty(), "Interaction spawned a real lightning bolt");
        Zombie normal = mob(test, EntityType.ZOMBIE, 5, 2);
        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(test.getLevel());
        normal.thunderHit(test.getLevel(), lightning);
        test.assertTrue(normal.getHealth() < 1000, "Ordinary lightning was suppressed by the electrical hook");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void lightningConversionPrecedesLethalDamage(GameTestHelper test) {
        Player player = player(test);
        Pig pig = mob(test, EntityType.PIG, 3, 2);
        pig.setHealth(1);
        ElectricDischarge.release(player, pig, 20, 1, 6, 40, null);
        test.assertTrue(pig.isRemoved() && pig.getHealth() == 1, "Pig was killed before its vanilla conversion");
        test.assertTrue(test.getLevel().getEntities(EntityType.ITEM, pig.getBoundingBox().inflate(0.5), entity -> true).isEmpty(),
                "Conversion also dropped the old entity's loot");
        Villager villager = mob(test, EntityType.VILLAGER, 4, 2);
        villager.setHealth(1);
        ElectricDischarge.release(player, villager, 20, 1, 6, 40, null);
        test.assertTrue(villager.isRemoved() && villager.getHealth() == 1, "Villager was killed before its vanilla conversion");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void registrationSlotsRecipesAndLottery(GameTestHelper test) {
        Player player = test.makeMockSurvivalPlayer();
        player.getInventory().setItem(0, ZombieKitItems.KNIFE.get().getDefaultInstance());
        player.getInventory().setItem(1, ZombieKitItems.PRIMARY_ELECTRIC_BATTLE_PARTS.get().getDefaultInstance());
        test.assertTrue(PartsType.BATTLE.exchange(player, 1, true), "Electrical battle part did not install");
        player.getInventory().setItem(1, ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS.get().getDefaultInstance());
        test.assertTrue(!PartsType.BATTLE.exchange(player, 1, true), "Ordinary knife accepted advanced part");
        player.getInventory().setItem(0, ZombieKitItems.NETHERITE_KNIFE.get().getDefaultInstance());
        test.assertTrue(PartsType.BATTLE.exchange(player, 1, true), "Netherite knife rejected advanced passive");
        player.getInventory().setItem(1, ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS.get().getDefaultInstance());
        test.assertTrue(PartsType.CHARGING.exchange(player, 1, true), "Netherite knife rejected advanced active");
        for (String tier : List.of("primary", "improved", "advanced")) for (String kind : List.of("battle", "charging"))
            test.assertTrue(test.getLevel().getRecipeManager().byKey(new ResourceLocation("zombiekit", tier + "_electric_" + kind + "_parts")).isPresent(), "Electrical recipe missing");
        for (int prizes : new int[]{20, 35, 40, 45, 50}) {
            SonaLottery lottery = new SonaLottery(100, prizes);
            int wins = 0;
            for (int i = 0; i < 100; i++) if (lottery.draw()) wins++;
            test.assertTrue(wins == prizes, "Sona pity distribution differs from balance model");
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void externalStunReplacementIsNotUpgraded(GameTestHelper test) {
        Player player = player(test);
        Zombie target = mob(test, EntityType.ZOMBIE, 3, 2);
        test.assertTrue(ElectricDischarge.paralyze(player, target, 25, false), "Initial electrical stun failed");
        target.removeEffect(SonaMobEffects.STUN.get());
        target.addEffect(new MobEffectInstance(SonaMobEffects.STUN.get(), 15));
        test.assertTrue(!ElectricDischarge.paralyze(player, target, 40, true), "Active mistook an external replacement for its own stun");
        target.removeEffect(SonaMobEffects.STUN.get());
        target.addEffect(new MobEffectInstance(SonaMobEffects.STUN.get(), -1));
        test.assertTrue(!ElectricDischarge.paralyze(player, target, 40, true), "Active replaced an infinite external stun");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void lightHeavyAndExtendedGripCharge(GameTestHelper test) {
        Player player = player(test);
        ElectricBattleParts parts = (ElectricBattleParts) ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS.get();
        List<GripParts> grips = List.of((GripParts) ZombieKitItems.ADVANCED_LIGHT_WEIGHTED_GRIP.get(),
                (GripParts) ZombieKitItems.ADVANCED_HEAVY_WEIGHTED_GRIP.get(),
                (GripParts) ZombieKitItems.ADVANCED_EXTEND_WEIGHTED_GRIP.get());
        int[] expectedTicks = {5, 7, 8};
        for (int i = 0; i < grips.size(); i++) {
            ItemStack weapon = ZombieKitItems.NETHERITE_KNIFE.get().getDefaultInstance();
            ((ModifiableWeapon) weapon.getItem()).setGripParts(weapon, grips.get(i));
            player.getInventory().setItem(0, weapon);
            charge(player);
            player.resetAttackStrengthTicker();
            int ticks = 0;
            while (!parts.isFullyCharged(player) && ticks < 20) {
                player.tick();
                ticks++;
            }
            test.assertTrue(ticks == expectedTicks[i], "Unexpected full-charge ticks for " + grips.get(i) + ": " + ticks);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void iceAndFireSweepRegression(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie second = mob(test, EntityType.ZOMBIE, 3.8, 2);
        for (BattleParts parts : List.of((BattleParts) ZombieKitItems.ADVANCED_FREEZING_BATTLE_PARTS.get(),
                (BattleParts) ZombieKitItems.ADVANCED_BURNING_BATTLE_PARTS.get())) {
            ItemStack weapon = ZombieKitItems.NETHERITE_MACHETE.get().getDefaultInstance();
            ((ModifiableWeapon) weapon.getItem()).setBattleParts(weapon, parts);
            player.getInventory().setItem(0, weapon);
            int[] primary = {0};
            int[] sweep = {0};
            Consumer<LivingAttackEvent> listener = event -> {
                if (event.getSource().getEntity() != player || !(event.getSource().is(DamageTypes.FREEZE)
                        || event.getSource().is(DamageTypes.IN_FIRE))) return;
                if (event.getEntity() == first) primary[0]++;
                if (event.getEntity() == second) sweep[0]++;
            };
            MinecraftForge.EVENT_BUS.addListener(listener);
            try {
                for (int i = 0; i < 100; i++) {
                    charge(player);
                    fresh(first);
                    fresh(second);
                    player.attack(first);
                }
                test.assertTrue(primary[0] == 50 && sweep[0] == 50,
                        "Ice/fire primary or sweep proc regressed: " + parts + " " + primary[0] + "/" + sweep[0]);
            } finally {
                MinecraftForge.EVENT_BUS.unregister(listener);
            }
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void stunAttributesAndDamageOrder(GameTestHelper test) {
        Player player = player(test);
        Zombie target = mob(test, EntityType.ZOMBIE, 3, 2);
        ElectricDischarge.release(player, target, 10, 1, 6, 40, null);
        float initial = 1000 - target.getHealth();
        test.assertTrue(target.hasEffect(SonaMobEffects.STUN.get()), "Active did not apply Sona stun");
        test.assertTrue(target.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0
                && target.getAttributeValue(Attributes.ATTACK_DAMAGE) == 0, "Sona stun did not disable movement and attack attributes");
        target.invulnerableTime = 0;
        float before = target.getHealth();
        target.hurt(ZombieKitDamageTypes.damageSource(test.getLevel().registryAccess(), ZombieKitDamageTypes.ELECTRIC, player),
                (float) (10 * CommonConfig.DAMAGE_COEFFICIENT.get()));
        test.assertTrue(before - target.getHealth() > initial, "First discharge was amplified by its own newly applied stun");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void depthFirstBacktrackingAndSingleHits(GameTestHelper test) {
        Player player = player(test);
        Zombie first = mob(test, EntityType.ZOMBIE, 3, 2);
        Zombie branch = mob(test, EntityType.ZOMBIE, 3, 4);
        Zombie leaf = mob(test, EntityType.ZOMBIE, 3, 6);
        Zombie sibling = mob(test, EntityType.ZOMBIE, 6.5, 2);
        List<ElectricDischarge.Target> chain = ElectricDischarge.findChain(player, first, 6, 8);
        test.assertTrue(chain.equals(List.of(new ElectricDischarge.Target(first, -1), new ElectricDischarge.Target(branch, 0),
                        new ElectricDischarge.Target(leaf, 1), new ElectricDischarge.Target(sibling, 0))),
                "DFS did not finish the nearest branch and backtrack two levels to the first target");
        test.assertTrue(ElectricDischarge.findTargets(player, first, 3, 8).equals(List.of(first, branch, leaf)),
                "DFS changed nearest-first ordering or exceeded the target cap");
        ElectricDischarge.release(player, first, 10, 6, 8, 20, new SonaLottery(100, 0));
        float expected = (float) (10 * CommonConfig.DAMAGE_COEFFICIENT.get());
        for (LivingEntity target : List.of(first, branch, leaf, sibling))
            test.assertTrue(Math.abs(1000 - target.getHealth() - expected) < 0.01,
                    "Backtracking skipped a target or damaged it more than once");
        first.setHealth(0);
        test.assertTrue(ElectricDischarge.findChain(player, first, 6, 8).equals(chain),
                "Killed primary prevented backtracking to another branch");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void packetRoundTripAndValidation(GameTestHelper test) {
        List<ElectricArcPacket.Node> nodes = new ArrayList<>();
        int[] parents = {-1, 0, 1, 2, 1, 4, 1};
        for (int i = 0; i < 7; i++) nodes.add(new ElectricArcPacket.Node(i, new Vec3(i, 2, 3), parents[i]));
        ElectricArcPacket original = new ElectricArcPacket(new ResourceLocation("minecraft", "overworld"), 42, nodes);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ElectricArcPacket.encode(original, buffer);
            test.assertTrue(original.equals(ElectricArcPacket.decode(buffer)), "Seven-node packet failed round trip");
            buffer.clear();
            buffer.writeResourceLocation(original.dimension());
            buffer.writeLong(0);
            buffer.writeByte(255);
            boolean rejected = false;
            try { ElectricArcPacket.decode(buffer); } catch (IllegalArgumentException exception) { rejected = true; }
            test.assertTrue(rejected, "Oversized packet was accepted");
            rejected = false;
            try {
                new ElectricArcPacket(original.dimension(), 0, List.of(nodes.get(0), new ElectricArcPacket.Node(1, new Vec3(Double.NaN, 0, 0), 0)));
            } catch (IllegalArgumentException exception) { rejected = true; }
            test.assertTrue(rejected, "Nonfinite packet coordinates were accepted");
            for (int parent : new int[]{-1, 1, 2, 127}) {
                buffer.clear();
                buffer.writeResourceLocation(original.dimension());
                buffer.writeLong(0);
                buffer.writeByte(2);
                for (int i = 0; i < 2; i++) {
                    buffer.writeVarInt(i);
                    buffer.writeByte(i == 0 ? -1 : parent);
                    buffer.writeDouble(0);
                    buffer.writeDouble(0);
                    buffer.writeDouble(0);
                }
                rejected = false;
                try { ElectricArcPacket.decode(buffer); } catch (IllegalArgumentException exception) { rejected = true; }
                test.assertTrue(rejected, "Packet accepted a missing, cyclic or forward parent: " + parent);
            }
        } finally {
            buffer.release();
        }
        test.succeed();
    }
}
