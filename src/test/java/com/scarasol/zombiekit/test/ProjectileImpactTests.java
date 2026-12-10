package com.scarasol.zombiekit.test;

import com.mojang.authlib.GameProfile;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.init.SonaTags;
import com.scarasol.zombiekit.entity.projectile.BileJarEntity;
import com.scarasol.zombiekit.entity.projectile.FirecrackerEntity;
import com.scarasol.zombiekit.entity.projectile.WrenchEntity;
import com.scarasol.zombiekit.init.ZombieKitEntities;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class ProjectileImpactTests {
    @GameTest(template = "shelter/touring_car")
    public static void rejectedDamageDoesNotRepeatImpact(GameTestHelper test) {
        Cow target = EntityType.COW.create(test.getLevel());
        test.assertTrue(target != null, "Expected a target");
        target.setInvulnerable(true);
        CountingProjectile projectile = new CountingProjectile(test.getLevel());
        projectile.setDeltaMovement(1, 0, 0);
        EntityHitResult hit = new EntityHitResult(target);

        projectile.onHitEntity(hit);
        test.assertTrue(projectile.isRemoved(), "The projectile should be removed even if damage is rejected");
        projectile.onHitEntity(hit);
        test.assertTrue(projectile.impacts == 1, "An entity impact should only trigger effects once");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void blockImpactDoesNotRepeat(GameTestHelper test) {
        BlockPos pos = test.absolutePos(new BlockPos(1, 1, 1));
        test.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        CountingProjectile projectile = new CountingProjectile(test.getLevel());
        projectile.setPos(Vec3.atCenterOf(pos.above()));
        projectile.setDeltaMovement(0, -1, 0);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);

        projectile.onHitBlock(hit);
        test.assertTrue(projectile.isRemoved(), "The projectile should be removed immediately after a block impact");
        projectile.onHitBlock(hit);
        test.assertTrue(projectile.impacts == 1, "A block impact should only trigger effects once");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void persistentProjectileRemainsAfterBlockImpact(GameTestHelper test) {
        BlockPos pos = test.absolutePos(new BlockPos(1, 1, 1));
        test.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        CountingProjectile projectile = new CountingProjectile(test.getLevel(), false);
        projectile.setPos(Vec3.atCenterOf(pos.above()));
        projectile.setDeltaMovement(0, -1, 0);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);

        projectile.onHitBlock(hit);
        test.assertTrue(!projectile.isRemoved() && projectile.impacts == 1,
                "A persistent projectile should remain after impact");
        projectile.discard();
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void gasMasksProtectAgainstBile(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = new BlockPos(1, 1, 1);
        Cow unprotected = test.spawn(EntityType.COW, pos);
        Cow helmetOnly = test.spawn(EntityType.COW, pos);
        Cow masked = test.spawn(EntityType.COW, pos);
        Cow tagged = test.spawn(EntityType.COW, pos);
        Cow heldMask = test.spawn(EntityType.COW, pos);

        ItemStack helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
        ItemStack mask = ZombieKitItems.HALF_RESPIRATOR.get().getDefaultInstance();
        ItemStack protectedHelmet = helmet.copy();
        ArmorLoadout.write(protectedHelmet, List.of(ArmorSlot.MASK.slotId()), mask);
        helmetOnly.setItemSlot(EquipmentSlot.HEAD, helmet);
        masked.setItemSlot(EquipmentSlot.HEAD, protectedHelmet);
        heldMask.setItemSlot(EquipmentSlot.MAINHAND, mask.copy());
        ItemStack taggedHelmet = Items.CARVED_PUMPKIN.getDefaultInstance();
        test.assertTrue(taggedHelmet.is(SonaTags.GAS_MASK), "Expected the test gas mask tag");
        tagged.setItemSlot(EquipmentSlot.HEAD, taggedHelmet);

        BileJarEntity bileJar = new BileJarEntity(ZombieKitEntities.BILE_JAR.get(), level);
        bileJar.doEffects(level, unprotected.getX(), unprotected.getY(), unprotected.getZ());
        test.assertTrue(unprotected.hasEffect(SonaMobEffects.CONFUSION.get())
                        && helmetOnly.hasEffect(SonaMobEffects.CONFUSION.get())
                        && heldMask.hasEffect(SonaMobEffects.CONFUSION.get()),
                "A regular helmet or held respirator should not prevent bile effects");
        test.assertTrue(!masked.hasEffect(SonaMobEffects.CONFUSION.get())
                        && !tagged.hasEffect(SonaMobEffects.CONFUSION.get()),
                "Both fitted respirators and tagged gas masks should prevent bile effects");
        List.of(unprotected, helmetOnly, masked, tagged, heldMask).forEach(Cow::discard);
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void wrenchCanOnlyBeThrownFromMainHand(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WrenchTest"));
        BlockPos pos = test.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.getAbilities().instabuild = false;
        Item wrench = ZombieKitItems.WRENCH.get();
        ItemStack offhand = new ItemStack(wrench, 2);
        ItemStack mainhand = new ItemStack(wrench, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, offhand);

        test.assertTrue(wrench.use(level, player, InteractionHand.OFF_HAND).getResult() == InteractionResult.PASS
                        && !player.isUsingItem(),
                "An offhand wrench must not start charging");
        player.startUsingItem(InteractionHand.OFF_HAND);
        player.releaseUsingItem();
        player.startUsingItem(InteractionHand.OFF_HAND);
        wrench.releaseUsing(offhand, level, player, wrench.getUseDuration(offhand) - 10);
        player.stopUsingItem();
        test.assertTrue(offhand.getCount() == 2 && thrownWrenches(level, player).isEmpty()
                        && !player.getCooldowns().isOnCooldown(wrench),
                "Neither quick nor charged offhand release may throw or consume a wrench");

        player.setItemInHand(InteractionHand.MAIN_HAND, mainhand);
        test.assertTrue(wrench.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                        && player.isUsingItem(),
                "A main-hand wrench should charge even when the offhand also holds a wrench");
        player.releaseUsingItem();
        test.assertTrue(mainhand.getCount() == 1 && offhand.getCount() == 2
                        && thrownWrenches(level, player).size() == 1,
                "A normal main-hand throw should consume only the main-hand wrench");

        wrench.use(level, player, InteractionHand.MAIN_HAND);
        wrench.releaseUsing(mainhand, level, player, wrench.getUseDuration(mainhand) - 10);
        player.stopUsingItem();
        List<WrenchEntity> projectiles = thrownWrenches(level, player);
        test.assertTrue(mainhand.isEmpty() && offhand.getCount() == 2 && projectiles.size() == 2
                        && player.getCooldowns().isOnCooldown(wrench),
                "A charged main-hand throw should still produce a projectile and apply cooldown");
        projectiles.forEach(WrenchEntity::discard);
        test.succeed();
    }

    private static List<WrenchEntity> thrownWrenches(ServerLevel level, FakePlayer player) {
        return level.getEntitiesOfClass(WrenchEntity.class, player.getBoundingBox().inflate(8),
                projectile -> projectile.getOwner() == player);
    }

    private static class CountingProjectile extends FirecrackerEntity {
        private int impacts;

        private CountingProjectile(Level level) {
            this(level, true);
        }

        private CountingProjectile(Level level, boolean noGround) {
            super(ZombieKitEntities.FIRECRACKER.get(), level);
            this.noGround = noGround;
        }

        @Override
        public void doEffects(Level level, double x, double y, double z) {
            impacts++;
        }
    }
}
