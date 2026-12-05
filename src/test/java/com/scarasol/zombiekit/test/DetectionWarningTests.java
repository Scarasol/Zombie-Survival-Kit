package com.scarasol.zombiekit.test;

import com.mojang.authlib.GameProfile;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.CamouflageProfile;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import com.scarasol.sona.stealth.DetectionWarning;
import com.scarasol.sona.util.CamouflageScore;
import com.scarasol.sona.init.SonaMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class DetectionWarningTests {
    @GameTest(template = "shelter/touring_car")
    public static void camouflageAffectsAcquisitionAndWarning(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "DetectionTest"));
        BlockPos structure = test.absolutePos(BlockPos.ZERO);
        BlockPos origin = new BlockPos((structure.getX() & ~15) + 3, 160, (structure.getZ() & ~15) + 8);
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        test.assertTrue(zombie != null, "Zombie could not be created");
        zombie.setPos(player.getX() + 9.5, player.getY(), player.getZ());
        zombie.setNoAi(true);
        test.assertTrue(level.addFreshEntity(zombie), "Zombie could not be added to the test level");

        ItemStack helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
        ItemStack chest = ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get().getDefaultInstance();
        ItemStack legs = ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get().getDefaultInstance();
        ItemStack feet = ZombieKitItems.STANDARD_TACTICAL_BOOTS.get().getDefaultInstance();
        for (ItemStack stack : List.of(helmet, chest, legs, feet)) Camouflage.UNIVERSAL.apply(stack);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, feet);
        test.assertTrue(CamouflageProfile.read(player).score() == 28, "Expected 28 points for a universal suit");

        TargetingConditions conditions = TargetingConditions.forCombat().range(16);
        zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16);
        double range = CamouflageScore.camouflageRange(zombie, player);
        test.assertTrue(range == 8 && !conditions.test(zombie, player), "Universal camouflage should halve acquisition range");
        player.addEffect(new MobEffectInstance(SonaMobEffects.CAMOUFLAGE.get(), 100, 1));
        test.assertTrue(CamouflageScore.getEffectiveScore(player) == 56, "The stronger potion score should take precedence");
        player.removeEffect(SonaMobEffects.CAMOUFLAGE.get());
        test.assertTrue(player.hasLineOfSight(zombie) && zombie.hasLineOfSight(player), "Expected an unobstructed test lane");
        List<DetectionWarning.Marker> markers = DetectionWarning.collect(player, mob -> mob == zombie, mob -> range);
        test.assertTrue(markers.size() == 1 && markers.get(0).state() > 0
                && markers.get(0).state() < DetectionWarning.MAX_PROGRESS, "Expected a partially filled warning outside acquisition range");

        zombie.setPos(player.getX() + 7, player.getY(), player.getZ());
        test.assertTrue(conditions.test(zombie, player), "A target inside visual range should be detected");
        test.assertTrue(DetectionWarning.collect(player, mob -> mob == zombie, mob -> range)
                .equals(List.of(new DetectionWarning.Marker(zombie.getId(), DetectionWarning.MAX_PROGRESS))),
                "A full warning is distinct from an actual target lock");
        zombie.setTarget(player);
        test.assertTrue(DetectionWarning.collect(player, mob -> false, mob -> 0)
                .equals(List.of(new DetectionWarning.Marker(zombie.getId(), DetectionWarning.LOCKED))),
                "Actual target lock did not appear");
        BlockPos wall = origin.east(3).above();
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        test.assertTrue(DetectionWarning.collect(player, mob -> false, mob -> 0).isEmpty(), "Warning appeared through a wall");
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        zombie.setTarget(null);

        ArmorLoadout.write(helmet, List.of(ArmorSlot.FRONT.slotId()), ZombieKitItems.RIOT_VISOR.get().getDefaultInstance());
        ArmorLoadout.write(chest, List.of(ArmorSlot.ARMS.slotId()), ZombieKitItems.RIOT_ARM_GUARD.get().getDefaultInstance());
        ArmorLoadout.write(legs, List.of(ArmorSlot.LEGS.slotId()), ZombieKitItems.RIOT_LEG_GUARD.get().getDefaultInstance());
        ItemStack cape = ZombieKitItems.GHILLIE_CAPE.get().getDefaultInstance();
        cape.getOrCreateTag().putBoolean("Smeared", true);
        ArmorLoadout.write(chest, List.of(ArmorSlot.VEST.slotId()), cape);
        test.assertTrue(CamouflageProfile.read(player).score() == 28, "Three riot pieces should cancel the cape's bonus");
        player.setPose(Pose.CROUCHING);
        test.assertTrue(CamouflageProfile.read(player).score() == 38, "Crouching should add ten points");
        player.setSprinting(true);
        test.assertTrue(Math.abs(CamouflageProfile.read(player).score() - 15.4) < 0.001, "Sprinting should scale the score");
        player.tickCount++;
        zombie.setTarget(player);
        test.assertTrue(zombie.getTarget() == null, "A smeared cape should block proactive undead targeting");
        zombie.setLastHurtByMob(player);
        zombie.setTarget(player);
        test.assertTrue(zombie.getTarget() == player, "A direct provocation should still permit retaliation");
        zombie.discard();
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void warningBoundaries(GameTestHelper test) {
        test.assertTrue(DetectionWarning.progress(10.81, 8) == -1, "Warning extended beyond its boundary");
        test.assertTrue(DetectionWarning.progress(10.8, 8) == 0, "The outer boundary should render an empty warning");
        test.assertTrue(DetectionWarning.progress(9.4, 8) == DetectionWarning.MAX_PROGRESS / 2, "Halfway fill was incorrect");
        test.assertTrue(DetectionWarning.progress(8, 8) == DetectionWarning.MAX_PROGRESS, "The detection boundary should render a full warning");
        test.assertTrue(DetectionWarning.progress(3, 1) == 0 && DetectionWarning.progress(38, 32) == 0,
                "Warning margin should be limited to two through six blocks");
        test.succeed();
    }
}
