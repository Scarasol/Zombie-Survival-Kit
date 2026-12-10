package com.scarasol.zombiekit.test;

import com.scarasol.sona.event.SonaEventHooks;
import com.scarasol.zombiekit.api.UvLampLevel;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import com.scarasol.zombiekit.init.ZombieKitEntities;
import com.scarasol.zombiekit.manager.UvLampManager;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class UvLampInfectionTests {
    @GameTest(template = "shelter/touring_car")
    public static void uvLampSuppressesLocalInfection(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        UvLampManager manager = ((UvLampLevel) level).getUvLampManager();
        UvLampEntity first = ZombieKitEntities.UV_LAMP.get().create(level);
        UvLampEntity second = ZombieKitEntities.UV_LAMP.get().create(level);
        BlockPos pos = test.absolutePos(new BlockPos(1, 2, 1));
        first.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        BlockPos origin = first.getOnPos().above();
        second.setPos(first.getX(), first.getY(), first.getZ());
        try {
            manager.update(first);
            assertInfection(test, origin, 80);
            first.setLightswitch(true);
            manager.update(first);
            assertInfection(test, origin, 0);
            assertInfection(test, origin.offset(6, 0, 0), 0);
            assertInfection(test, origin.offset(0, 6, 0), 0);
            assertInfection(test, origin.offset(8, 0, 0), 23);
            assertInfection(test, origin.offset(6, 8, 0), 46);
            assertInfection(test, origin.offset(12, 0, 0), 69);
            assertInfection(test, origin.offset(13, 0, 0), 80);
            test.assertTrue(SonaEventHooks.getCalculateChunkInfection(origin, level, 80) == 80
                    && SonaEventHooks.getInitChunkInfection(origin, level, 80) == 80,
                    "UV suppression should only modify FULL queries");

            second.setLightswitch(true);
            manager.update(second);
            assertInfection(test, origin.offset(8, 0, 0), 23);
            second.setPos(second.getX() + 8, second.getY(), second.getZ());
            manager.update(second);
            assertInfection(test, origin.offset(8, 0, 0), 0);
            first.setLightswitch(false);
            manager.update(first);
            assertInfection(test, origin, 23);
            manager.remove(second);
            assertInfection(test, origin, 80);
        } finally {
            manager.remove(first);
            manager.remove(second);
            first.discard();
            second.discard();
        }
        test.succeed();
    }

    private static void assertInfection(GameTestHelper test, BlockPos pos, int expected) {
        int infection = SonaEventHooks.getFullChunkInfection(pos, test.getLevel(), 80);
        test.assertTrue(infection == expected,
                "Expected infection " + expected + " at " + pos + ", got " + infection);
    }
}
