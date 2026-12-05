package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.sona.configuration.CommonConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class DetectionWarningSmoke {
    private static int stage, ticks, zombieId;
    private static boolean previousEnhanced;
    private static double previousNoticeSeconds;
    private static boolean previousPauseOnLostFocus;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("zk.detectionSmoke") || event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        if (stage == 0 && client.screen instanceof TitleScreen && client.getOverlay() == null) {
            previousPauseOnLostFocus = client.options.pauseOnLostFocus;
            client.options.pauseOnLostFocus = false;
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            String world = "zk-detection-check-" + System.currentTimeMillis();
            client.createWorldOpenFlows().createFreshLevel(world,
                    new LevelSettings(world, GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules,
                            WorldDataConfiguration.DEFAULT), new WorldOptions(143L, false, false),
                    WorldPresets::createNormalWorldDimensions);
            stage++;
        }
        IntegratedServer server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.getOverlay() != null) return;
        int waitTicks = switch (stage) {
            case 3 -> 5;
            case 4 -> 28;
            default -> 40;
        };
        if (++ticks < waitTicks) return;
        ticks = 0;
        UUID id = client.player.getUUID();
        if (stage == 1) {
            server.execute(() -> {
                previousEnhanced = CommonConfig.ENHANCED_CAMOUFLAGE.get();
                previousNoticeSeconds = CommonConfig.BLIND_SPOT_DETECTION_SECONDS.get();
                CommonConfig.ENHANCED_CAMOUFLAGE.set(true);
                CommonConfig.BLIND_SPOT_DETECTION_SECONDS.set(3.0);
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ServerLevel level = viewer.serverLevel();
                BlockPos base = viewer.blockPosition().atY(280);
                level.setDayTime(18000);
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 22; z++)
                    level.setBlockAndUpdate(base.offset(x, 0, z), Blocks.STONE_BRICKS.defaultBlockState());
                for (int z = 2; z <= 22; z += 5)
                    level.setBlockAndUpdate(base.offset(2, 1, z), Blocks.TORCH.defaultBlockState());
                Item[] items = new net.minecraft.world.item.Item[]{
                        ZombieKitItems.STANDARD_TACTICAL_HELMET.get(), ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get(),
                        ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get(), ZombieKitItems.STANDARD_TACTICAL_BOOTS.get()};
                EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < items.length; i++) {
                    ItemStack stack = items[i].getDefaultInstance();
                    Camouflage.UNIVERSAL.apply(stack);
                    viewer.setItemSlot(slots[i], stack);
                }
                viewer.connection.teleport(base.getX() + 0.5, 281, base.getZ() + 0.5, 0, 3);
                SmokeZombie zombie = new SmokeZombie(level);
                zombie.moveTo(viewer.getX(), viewer.getY(), viewer.getZ() + 9, 0, 0);
                zombie.setYHeadRot(0);
                zombie.setPersistenceRequired();
                zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16);
                zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                level.addFreshEntity(zombie);
                zombieId = zombie.getId();
            });
        } else if (stage == 2) {
            client.gui.getChat().clearMessages(false);
            Screenshot.grab(client.gameDirectory, "zk-detection-warning.png", client.getMainRenderTarget(), component -> {});
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                if (viewer.serverLevel().getEntity(zombieId) instanceof Zombie zombie) {
                    zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(32);
                }
            });
        } else if (stage == 3) {
            Screenshot.grab(client.gameDirectory, "zk-detection-noticing-early.png", client.getMainRenderTarget(), component -> {});
        } else if (stage == 4) {
            Screenshot.grab(client.gameDirectory, "zk-detection-noticing-progress.png", client.getMainRenderTarget(), component -> {});
        } else if (stage == 5) {
            Screenshot.grab(client.gameDirectory, "zk-detection-locked.png", client.getMainRenderTarget(), component -> {});
        } else if (stage == 6) {
            server.execute(() -> {
                CommonConfig.ENHANCED_CAMOUFLAGE.set(previousEnhanced);
                CommonConfig.BLIND_SPOT_DETECTION_SECONDS.set(previousNoticeSeconds);
            });
            client.options.pauseOnLostFocus = previousPauseOnLostFocus;
            client.stop();
        }
        stage++;
    }

    private static final class SmokeZombie extends Zombie {
        private SmokeZombie(Level level) {
            super(EntityType.ZOMBIE, level);
        }

        @Override
        protected void registerGoals() {
            targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 1, true, false, null));
        }
    }
}
