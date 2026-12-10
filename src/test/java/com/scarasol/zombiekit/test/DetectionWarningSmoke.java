package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.stealth.CamouflageDetection;
import com.scarasol.sona.stealth.DetectionWarning;
import com.scarasol.sona.util.CamouflageScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class DetectionWarningSmoke {
    private static int stage, ticks, zombieId;
    private static boolean previousEnhanced;
    private static double previousNoticeSeconds;
    private static boolean previousPauseOnLostFocus;
    private static final boolean SMEARED = Boolean.getBoolean("zk.detectionSmeared");
    private static final boolean REAL_HUSK = Boolean.getBoolean("zk.detectionHusk");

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
        int waitTicks = REAL_HUSK ? switch (stage) {
            case 3, 4 -> 25;
            case 5 -> 15;
            default -> 40;
        } : switch (stage) {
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
                CommonConfig.BLIND_SPOT_DETECTION_SECONDS.set(REAL_HUSK ? 1.5 : 3.0);
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ServerLevel level = viewer.serverLevel();
                BlockPos base = viewer.blockPosition().atY(280);
                level.setDayTime(REAL_HUSK ? 1000 : 18000);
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
                    if (REAL_HUSK) Camouflage.BLACK.apply(stack);
                    else if (!SMEARED) Camouflage.UNIVERSAL.apply(stack);
                    if (SMEARED && slots[i] == EquipmentSlot.CHEST) {
                        ItemStack cape = ZombieKitItems.GHILLIE_CAPE.get().getDefaultInstance();
                        cape.getOrCreateTag().putBoolean("Smeared", true);
                        ArmorLoadout.write(stack, List.of(ArmorSlot.VEST.slotId()), cape);
                    }
                    viewer.setItemSlot(slots[i], stack);
                }
                viewer.connection.teleport(base.getX() + 0.5, 281, base.getZ() + 0.5, 0, 3);
                Zombie zombie = REAL_HUSK ? EntityType.HUSK.create(level) : new SmokeZombie(level);
                zombie.moveTo(viewer.getX(), viewer.getY(), viewer.getZ() + (REAL_HUSK ? 12 : 9), 0, 0);
                zombie.setYHeadRot(0);
                zombie.setPersistenceRequired();
                if (REAL_HUSK) {
                    viewer.setGameMode(GameType.CREATIVE);
                    zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, -1, 9, false, false));
                } else {
                    zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(8 / CamouflageScore.rangeMultiplier(SMEARED ? 62 : 28));
                    zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                }
                level.addFreshEntity(zombie);
                zombieId = zombie.getId();
            });
        } else if (REAL_HUSK && stage <= 6) {
            int currentStage = stage;
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                if (!(viewer.serverLevel().getEntity(zombieId) instanceof Zombie husk)) return;
                if (currentStage == 2) {
                    viewer.setGameMode(GameType.SURVIVAL);
                    viewer.connection.teleport(husk.getX(), husk.getY(), husk.getZ() - 9, 0, 3);
                } else if (currentStage == 3) {
                    viewer.serverLevel().setDayTime(18000);
                } else if (currentStage == 4) {
                    viewer.serverLevel().setDayTime(1000);
                    husk.setYRot(0);
                    husk.setYHeadRot(0);
                    viewer.connection.teleport(husk.getX(), husk.getY(), husk.getZ() - 7, 0, 3);
                }
                reportHusk(viewer, husk, "stage-" + currentStage);
            });
            Screenshot.grab(client.gameDirectory, screenshotName("husk-" + stage), client.getMainRenderTarget(), component -> {});
        } else if (stage == 2) {
            client.gui.getChat().clearMessages(false);
            Screenshot.grab(client.gameDirectory, screenshotName("warning"), client.getMainRenderTarget(), component -> {});
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                if (viewer.serverLevel().getEntity(zombieId) instanceof Zombie zombie) {
                    zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16 / CamouflageScore.rangeMultiplier(SMEARED ? 62 : 28));
                }
            });
        } else if (stage == 3) {
            Screenshot.grab(client.gameDirectory, screenshotName("noticing-early"), client.getMainRenderTarget(), component -> {});
        } else if (stage == 4) {
            Screenshot.grab(client.gameDirectory, screenshotName("noticing-progress"), client.getMainRenderTarget(), component -> {});
        } else if (stage == 5) {
            Screenshot.grab(client.gameDirectory, screenshotName("locked"), client.getMainRenderTarget(), component -> {});
        } else if (stage == (REAL_HUSK ? 7 : 6)) {
            server.execute(() -> {
                CommonConfig.ENHANCED_CAMOUFLAGE.set(previousEnhanced);
                CommonConfig.BLIND_SPOT_DETECTION_SECONDS.set(previousNoticeSeconds);
            });
            client.options.pauseOnLostFocus = previousPauseOnLostFocus;
            client.stop();
        }
        stage++;
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.PlayerTickEvent event) {
        if (!REAL_HUSK || stage < 2 || stage > 7 || event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)) return;
        if (player.serverLevel().getEntity(zombieId) instanceof Zombie husk) {
            reportHusk(player, husk, "tick");
        }
    }

    private static void reportHusk(ServerPlayer player, Zombie husk, String phase) {
        double range = CamouflageScore.camouflageRange(husk, player);
        List<DetectionWarning.Marker> markers = DetectionWarning.collect(player);
        System.out.printf("HUSK_CHECK %s time=%d day=%d light=%d creative=%s score=%.1f/%.1f distance=%.2f range=%.2f head=%.1f target=%s exposed=%s enabled=%s markers=%s%n",
                phase, player.level().getGameTime(), player.level().getDayTime(),
                player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getX(), player.getEyeY(), player.getZ())),
                player.isCreative(), CamouflageScore.getEffectiveScore(player), CamouflageScore.getEffectiveScore(husk, player),
                player.distanceTo(husk), range, husk.getYHeadRot(),
                husk.getTarget() == null ? "none" : husk.getTarget().getType(),
                player.hasEffect(SonaMobEffects.EXPOSURE.get()), CamouflageDetection.warningsEnabled(player), markers);
    }

    private static String screenshotName(String state) {
        return "zk-detection-" + (SMEARED ? "smeared-" : "") + state + ".png";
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
