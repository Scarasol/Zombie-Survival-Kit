package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.Camouflage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class DetectionWarningSmoke {
    private static int stage, ticks, zombieId;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("zk.detectionSmoke") || event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (stage == 0 && client.screen instanceof TitleScreen && client.getOverlay() == null) {
            client.options.pauseOnLostFocus = false;
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            String world = "zk-detection-check-" + System.currentTimeMillis();
            client.createWorldOpenFlows().createFreshLevel(world,
                    new LevelSettings(world, GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules,
                            WorldDataConfiguration.DEFAULT), new WorldOptions(143L, false, false),
                    WorldPresets::createNormalWorldDimensions);
            stage++;
        }
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.getOverlay() != null || ++ticks < 40) return;
        ticks = 0;
        var id = client.player.getUUID();
        if (stage == 1) {
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var level = viewer.serverLevel();
                var base = viewer.blockPosition().atY(280);
                level.setDayTime(18000);
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 22; z++)
                    level.setBlockAndUpdate(base.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState());
                for (int z = 2; z <= 22; z += 5)
                    level.setBlockAndUpdate(base.offset(2, 1, z), Blocks.TORCH.defaultBlockState());
                var items = new net.minecraft.world.item.Item[]{
                        ZombieKitItems.STANDARD_TACTICAL_HELMET.get(), ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get(),
                        ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get(), ZombieKitItems.STANDARD_TACTICAL_BOOTS.get()};
                var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < items.length; i++) {
                    var stack = items[i].getDefaultInstance();
                    Camouflage.UNIVERSAL.apply(stack);
                    viewer.setItemSlot(slots[i], stack);
                }
                viewer.connection.teleport(base.getX() + 0.5, 281, base.getZ() + 0.5, 0, -2);
                var zombie = EntityType.ZOMBIE.create(level);
                zombie.moveTo(viewer.getX(), viewer.getY(), viewer.getZ() + 19, 180, 0);
                zombie.setPersistenceRequired();
                zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(32);
                zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                level.addFreshEntity(zombie);
                zombieId = zombie.getId();
            });
        } else if (stage == 2) {
            Screenshot.grab(client.gameDirectory, "zk-detection-warning.png", client.getMainRenderTarget(), component -> {});
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var zombie = viewer.serverLevel().getEntity(zombieId);
                if (zombie != null) zombie.setPos(viewer.getX(), viewer.getY(), viewer.getZ() + 9);
            });
        } else if (stage == 3) {
            Screenshot.grab(client.gameDirectory, "zk-detection-locked.png", client.getMainRenderTarget(), component -> {});
        } else if (stage == 4) {
            client.stop();
        }
        stage++;
    }
}
