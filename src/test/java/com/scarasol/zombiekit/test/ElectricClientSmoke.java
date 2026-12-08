package com.scarasol.zombiekit.test;

import com.mojang.logging.LogUtils;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import com.scarasol.zombiekit.item.weapon.parts.ElectricDischarge;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitTabs;
import com.scarasol.zombiekit.item.api.ModifiableWeapon;
import com.scarasol.zombiekit.item.weapon.parts.BattleParts;
import com.scarasol.zombiekit.item.weapon.parts.ChargingParts;
import com.scarasol.zombiekit.network.KeyBindPacket;
import com.scarasol.zombiekit.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Comparator;
import java.util.UUID;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class ElectricClientSmoke {
    private static int stage;
    private static int ticks;
    private static int totalTicks;
    private static boolean pauseOnLostFocus;
    private static boolean hideGui;
    private static CameraType cameraType;
    private static int view;
    private static final CameraType[] VIEWS = {CameraType.FIRST_PERSON, CameraType.FIRST_PERSON,
            CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT};
    private static final float[] YAW = {0, 0, 0, 30, -30, 180};
    private static final float[] PITCH = {0, 25, 25, 25, 25, -25};
    private static final String WORLD = "zk-electric-check-" + System.currentTimeMillis();

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("zk.electricSmoke") || event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (++totalTicks > 5000) throw new AssertionError("Electrical client smoke timed out at stage " + stage);
        if (stage == 0 && minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
            pauseOnLostFocus = minecraft.options.pauseOnLostFocus;
            hideGui = minecraft.options.hideGui;
            cameraType = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            minecraft.options.pauseOnLostFocus = false;
            minecraft.createWorldOpenFlows().createFreshLevel(WORLD,
                    new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(143L, false, false), WorldPresets::createNormalWorldDimensions);
            stage = 1;
            return;
        }
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null || minecraft.getOverlay() != null) return;
        ticks++;
        if (stage == 1 && ticks >= 40) {
            IntegratedServer server = minecraft.getSingleplayerServer();
            UUID id = minecraft.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                ServerLevel level = player.serverLevel();
                level.setDayTime(6000);
                for (int x = -7; x <= 7; x++) for (int z = -3; z <= 11; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 280, z), Blocks.STONE_BRICKS.defaultBlockState());
                    if (z == 11) for (int y = 281; y <= 285; y++)
                        level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                }
                player.connection.teleport(0.5, 281, 0.5, 0, 0);
                ItemStack weapon = ZombieKitItems.NETHERITE_MACHETE.get().getDefaultInstance();
                ModifiableWeapon modifiable = (ModifiableWeapon) weapon.getItem();
                modifiable.setBattleParts(weapon, (BattleParts) ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS.get());
                modifiable.setChargingParts(weapon, (ChargingParts) ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS.get());
                weapon.getOrCreateTag().putLong("ReleaseTime", level.getGameTime() - 200);
                player.getInventory().setItem(0, weapon);
                for (double[] point : new double[][]{{0, 2}, {2, 4.5}, {-2, 4.5}, {0, 6}, {0, 7.5}}) {
                    Husk target = EntityType.HUSK.create(level);
                    target.setPos(0.5 + point[0], 281, 0.5 + point[1]);
                    target.setNoAi(true);
                    target.setPersistenceRequired();
                    target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                    target.setHealth(1000);
                    level.addFreshEntity(target);
                }
            });
            stage = 2;
            ticks = 0;
        } else if (stage == 2 && ticks >= 80) {
            minecraft.gui.getChat().clearMessages(true);
            minecraft.options.hideGui = true;
            Screenshot.grab(minecraft.gameDirectory, "zk-electric-before.png", minecraft.getMainRenderTarget(), message -> {});
            NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(7));
            stage = 3;
            ticks = 0;
        } else if (stage == 3) {
            if (ticks == 4 || ticks == 7 || ticks == 10)
                Screenshot.grab(minecraft.gameDirectory, "zk-electric-chain-" + ticks + ".png", minecraft.getMainRenderTarget(), message -> {});
            if (ticks >= 25) {
                minecraft.options.hideGui = hideGui;
                IntegratedServer server = minecraft.getSingleplayerServer();
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    List<Husk> targets = player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(9));
                    if (targets.size() != 5 || targets.stream().anyMatch(target -> target.getHealth() >= 1000))
                        throw new AssertionError("Client key packet did not discharge into all five targets");
                    LogUtils.getLogger().info("ELECTRIC_SMOKE: server key packet and five-target chain passed");
                });
                List<Item> items = List.of(ZombieKitItems.PRIMARY_ELECTRIC_BATTLE_PARTS.get(), ZombieKitItems.IMPROVED_ELECTRIC_BATTLE_PARTS.get(),
                        ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS.get(), ZombieKitItems.PRIMARY_ELECTRIC_CHARGING_PARTS.get(),
                        ZombieKitItems.IMPROVED_ELECTRIC_CHARGING_PARTS.get(), ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS.get());
                CreativeModeTabs.tryRebuildTabContents(minecraft.player.connection.enabledFeatures(), true, minecraft.level.registryAccess());
                for (Item item : items) {
                    if (!ZombieKitTabs.TAB_ZOMBIEKIT_PARTS.get().contains(item.getDefaultInstance()))
                        throw new AssertionError("Electrical part absent from creative tab: " + item);
                    if (minecraft.getItemRenderer().getModel(item.getDefaultInstance(), minecraft.level, minecraft.player, 0)
                            .getParticleIcon().contents().name().equals(MissingTextureAtlasSprite.getLocation()))
                        throw new AssertionError("Electrical part has missing texture: " + item);
                }
                server.execute(() -> {
                    SimpleContainer inventory = new SimpleContainer(27);
                    for (int i = 0; i < items.size(); i++) inventory.setItem(i + 10, items.get(i).getDefaultInstance());
                    server.getPlayerList().getPlayer(id).openMenu(new SimpleMenuProvider(
                            (syncId, playerInventory, player) -> ChestMenu.threeRows(syncId, playerInventory, inventory),
                            Component.literal("Electric Attachments")));
                });
                stage = 4;
                ticks = 0;
            }
        } else if (stage == 4 && ticks >= 30) {
            if (!(minecraft.screen instanceof ContainerScreen)) throw new AssertionError("Electrical icon screen did not open");
            Screenshot.grab(minecraft.gameDirectory, "zk-electric-icons.png", minecraft.getMainRenderTarget(), message -> {});
            LogUtils.getLogger().info("ELECTRIC_SMOKE: creative tab and all six item models passed");
            double x = (minecraft.getWindow().getGuiScaledWidth() - 176) / 2.0 + 70;
            double y = (minecraft.getWindow().getGuiScaledHeight() - 166) / 2.0 + 44;
            GLFW.glfwSetCursorPos(minecraft.getWindow().getWindow(),
                    x * minecraft.getWindow().getScreenWidth() / minecraft.getWindow().getGuiScaledWidth(),
                    y * minecraft.getWindow().getScreenHeight() / minecraft.getWindow().getGuiScaledHeight());
            stage = 5;
            ticks = 0;
        } else if (stage == 5 && ticks == 10) {
            Screenshot.grab(minecraft.gameDirectory, "zk-electric-tooltip.png", minecraft.getMainRenderTarget(), message -> {});
        } else if (stage == 5 && ticks >= 20) {
            minecraft.player.closeContainer();
            minecraft.options.hideGui = true;
            IntegratedServer server = minecraft.getSingleplayerServer();
            UUID id = minecraft.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                ItemStack chest = ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get().getDefaultInstance();
                ArmorLoadout.write(chest, List.of(ArmorSlot.VEST.slotId()), ZombieKitItems.GHILLIE_CAPE.get().getDefaultInstance());
                player.setItemSlot(EquipmentSlot.CHEST, chest);
                for (Husk target : player.serverLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(9)))
                    target.discard();
                for (double[] point : new double[][]{{0, 2}, {0, 4}, {0, 6}, {3.5, 2}}) {
                    Mob dummy = (Mob) ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("dummmmmmy", "target_dummy")).create(player.serverLevel());
                    dummy.setPos(0.5 + point[0], 281, 0.5 + point[1]);
                    player.serverLevel().addFreshEntity(dummy);
                }
            });
            stage = 6;
            ticks = 0;
        } else if (stage == 6) {
            if (ticks == 1) {
                minecraft.options.setCameraType(VIEWS[view]);
                minecraft.player.setYRot(YAW[view]);
                minecraft.player.setXRot(PITCH[view]);
            }
            String name = "zk-electric-camera-" + view;
            if (ticks == 24)
                Screenshot.grab(minecraft.gameDirectory, name + "-before.png", minecraft.getMainRenderTarget(), message -> {});
            if (ticks == 25) {
                IntegratedServer server = minecraft.getSingleplayerServer();
                UUID id = minecraft.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    List<Mob> targets = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(9));
                    targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
                    List<ElectricDischarge.Target> chain = ElectricDischarge.findChain(player, targets.get(0), 6, 8);
                    if (chain.size() != 4 || chain.get(3).parent() != 0)
                        throw new AssertionError("Client smoke layout did not exercise DFS backtracking");
                    player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    ElectricDischarge.release(player, targets.get(0), 1, 6, 8, 20, null);
                });
            }
            if (ticks == 29 || ticks == 32)
                Screenshot.grab(minecraft.gameDirectory, name + "-" + ticks + ".png", minecraft.getMainRenderTarget(), message -> {});
            if (ticks >= 50) {
                view++;
                ticks = 0;
                if (view == VIEWS.length) stage = 7;
            }
        } else if (stage == 7) {
            minecraft.options.setCameraType(cameraType);
            minecraft.options.hideGui = hideGui;
            minecraft.options.pauseOnLostFocus = pauseOnLostFocus;
            minecraft.stop();
        }
    }

}
