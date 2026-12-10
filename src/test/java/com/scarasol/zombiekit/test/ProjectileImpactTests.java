package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.entity.projectile.FirecrackerEntity;
import com.scarasol.zombiekit.init.ZombieKitEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
