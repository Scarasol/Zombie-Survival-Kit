package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.client.screen.ArmorModificationScreen;
import com.scarasol.zombiekit.client.screen.ArmorWheelScreen;
import com.scarasol.zombiekit.init.ZombieKitKeyMappings;
import net.minecraft.client.KeyMapping;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitTabs;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.attachment.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraftforge.common.util.FakePlayer;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.Difficulty;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(value=Dist.CLIENT)
public class ArmorScreenSmoke {
    static int stage, ticks, syncWaits;
    static boolean pauseOnLostFocus;
    static final UUID LAMP_WEARER = UUID.randomUUID();
    static final String WORLD = "zk-armor-ui-check-" + System.currentTimeMillis();
    @SubscribeEvent public static void scopeFrame(TickEvent.RenderTickEvent event) {
        if (!Boolean.getBoolean("zk.armorSmoke") || event.phase != TickEvent.Phase.START || stage < 28 || stage > 29) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var data = com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder();
        data.clientAimingProgress = 1;
        com.tacz.guns.client.gameplay.LocalPlayerDataHolder.oldAimingProgress = 1;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (!Boolean.getBoolean("zk.armorSmoke") || Boolean.getBoolean("zk.detectionSmoke") || e.phase != TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getInstance();
        if (stage==0 && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
            pauseOnLostFocus = mc.options.pauseOnLostFocus;
            mc.options.pauseOnLostFocus = false;
            stage++;
            mc.createWorldOpenFlows().createFreshLevel(WORLD,new LevelSettings(WORLD,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new WorldOptions(143L,false,false),WorldPresets::createNormalWorldDimensions);
            return;
        }
        if (mc.player==null || mc.getSingleplayerServer()==null || mc.getOverlay()!=null) return;
        if (++ticks<35) return;
        ticks=0;
        if (stage==1) {
            var server=mc.getSingleplayerServer();
            var id=mc.player.getUUID();
            server.execute(()->{
                var player=server.getPlayerList().getPlayer(id);
                var helmet=new ItemStack(ZombieKitItems.STANDARD_TACTICAL_HELMET.get());
                Camouflage.FOREST.apply(helmet);
                ArmorLoadout.write(helmet,List.of(ArmorSlot.LAMP.slotId()),new ItemStack(ZombieKitItems.HELMET_FLASHLIGHT.get()));
                player.setItemSlot(EquipmentSlot.HEAD,helmet);
                var chest=new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
                Camouflage.FOREST.apply(chest);
                ArmorLoadout.write(chest,List.of(ArmorSlot.VEST.slotId()),new ItemStack(ZombieKitItems.PLATE_CARRIER.get()));
                player.setItemSlot(EquipmentSlot.CHEST,chest);
                player.getInventory().add(new ItemStack(ZombieKitItems.THERMAL_OPTIC.get()));
            });
        } else if (stage==2) {
            var lamp = ArmorLoadout.child(mc.player.getItemBySlot(EquipmentSlot.HEAD), ArmorSlot.LAMP.slotId());
            if (lamp.isEmpty() || mc.screen != null) {
                if (++syncWaits < 12) return;
                throw new AssertionError("Lamp test setup failed: lamp=" + lamp + ", screen=" + mc.screen);
            }
            KeyMapping.click(ZombieKitKeyMappings.ARMOR_WHEEL.getKey());
            syncWaits = 0;
        }
        else if (stage==3) {
            if (mc.screen != null || !ArmorDevices.enabled(ArmorLoadout.child(mc.player.getItemBySlot(EquipmentSlot.HEAD),ArmorSlot.LAMP.slotId()))) {
                if (++syncWaits < 12) return;
                throw new AssertionError("Single action did not execute, screen=" + mc.screen);
            }
            var server=mc.getSingleplayerServer();
            var id=mc.player.getUUID();
            server.execute(()->{
                var helmet=server.getPlayerList().getPlayer(id).getItemBySlot(EquipmentSlot.HEAD);
                ArmorLoadout.write(helmet,List.of(ArmorSlot.FRONT.slotId()),new ItemStack(ZombieKitItems.NIGHT_OPTIC.get()));
                var chest=server.getPlayerList().getPlayer(id).getItemBySlot(EquipmentSlot.CHEST);
                ArmorLoadout.write(chest,List.of(ArmorSlot.VEST.slotId()),new ItemStack(ZombieKitItems.GHILLIE_CAPE.get()));
                server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.LEGS,new ItemStack(ZombieKitItems.STANDARD_TACTICAL_LEGGINGS.get()));
            });
        } else if (stage==4) {
            ZombieKitKeyMappings.ARMOR_WHEEL.setDown(true);
            KeyMapping.click(ZombieKitKeyMappings.ARMOR_WHEEL.getKey());
        } else if (stage==5) {
            if (!(mc.screen instanceof ArmorWheelScreen)) throw new AssertionError("Multiple actions did not open wheel");
            Screenshot.grab(mc.gameDirectory,"zk-armor-wheel-disabled-cape.png",mc.getMainRenderTarget(),c->{});
            ZombieKitKeyMappings.ARMOR_WHEEL.setDown(false);
            mc.setScreen(new ArmorModificationScreen());
        } else if (stage==6) Screenshot.grab(mc.gameDirectory,"zk-armor-slot-label-size.png",mc.getMainRenderTarget(),c->{});
        else if (stage==7) {
            mc.setScreen(null);
            var items = ZombieKitItems.REGISTRY.getEntries().stream()
                    .map(entry -> entry.get()).filter(AttachmentItem.class::isInstance).toList();
            net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(
                    mc.player.connection.enabledFeatures(), true, mc.player.level().registryAccess());
            if (items.size() != 26 || !items.stream().allMatch(item ->
                    ZombieKitTabs.TAB_ZOMBIEKIT_COMBAT.get().contains(item.getDefaultInstance())))
                throw new AssertionError("Expected all 26 armor attachments in the combat tab, registered " + items.size());
            var inventory = new SimpleContainer(27);
            int index = 0;
            for (var item : items) inventory.setItem(index++, item.getDefaultInstance());
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).openMenu(new SimpleMenuProvider(
                    (syncId, playerInventory, player) -> ChestMenu.threeRows(syncId, playerInventory, inventory),
                    Component.translatable("armor.zombiekit.attachments"))));
        } else if (stage==8) {
            if (!(mc.screen instanceof ContainerScreen)) throw new AssertionError("Attachment inventory did not open");
            Screenshot.grab(mc.gameDirectory, "zk-armor-attachment-icons.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==9) {
            mc.player.closeContainer();
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                var level = player.serverLevel();
                var base = player.blockPosition().atY(280);
                int wall = 17;
                for (int x = -6; x <= 6; x++) for (int y = 0; y <= 6; y++) for (int z = -32; z <= wall; z++) {
                    if (Math.abs(x)==6 || y==0 || y==6 || z==-32 || z==wall)
                        level.setBlockAndUpdate(base.offset(x,y,z), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                }
                player.connection.teleport(base.getX()+0.5, 281, base.getZ()+0.9, 0, 0);
            });
        } else if (stage==10) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-wall-16-on.png", mc.getMainRenderTarget(), c -> {});
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==11) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-wall-16-off.png", mc.getMainRenderTarget(), c -> {});
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var level = viewer.serverLevel();
                var wearer = new FakePlayer(level, new GameProfile(LAMP_WEARER, "LampWearer"));
                wearer.moveTo(viewer.getX()+2, viewer.getY(), viewer.getZ(), 0, 0);
                wearer.setYHeadRot(0);
                var helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
                Camouflage.FOREST.apply(helmet);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.LAMP.slotId()), ZombieKitItems.HELMET_FLASHLIGHT.get().getDefaultInstance());
                wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
                viewer.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(wearer)));
                level.addNewPlayer(wearer);
            });
        } else if (stage==12) {
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                var wearer = (FakePlayer) server.overworld().getPlayerByUUID(LAMP_WEARER);
                var helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
                var lamp = ArmorLoadout.child(helmet, ArmorSlot.LAMP.slotId());
                ArmorDevices.light().execute(wearer, lamp);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.LAMP.slotId()), lamp);
                wearer.doTick();
            });
        } else if (stage==13) {
            var wearer = mc.level.getPlayerByUUID(LAMP_WEARER);
            if (wearer == null || !ArmorDevices.enabled(ArmorLoadout.child(wearer.getItemBySlot(EquipmentSlot.HEAD), ArmorSlot.LAMP.slotId())))
                throw new AssertionError("Observer did not receive the remote player's enabled lamp");
            Screenshot.grab(mc.gameDirectory, "zk-helmet-lamp-teammate.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==14) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var wearer = viewer.serverLevel().getPlayerByUUID(LAMP_WEARER);
                viewer.setItemSlot(EquipmentSlot.HEAD, wearer.getItemBySlot(EquipmentSlot.HEAD).copy());
                viewer.connection.teleport(viewer.getX(), viewer.getY(), viewer.getZ(), 180, 7);
            });
        } else if (stage==15) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-falloff.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==16) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var level = viewer.serverLevel();
                var base = viewer.blockPosition().atY(295);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                level.setDayTime(18000);
                for (int x = -24; x <= 24; x++) for (int z = -64; z <= 3; z++)
                    level.setBlockAndUpdate(base.offset(x, 0, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                viewer.connection.teleport(base.getX()+0.5, 296, base.getZ()+0.5, 180, 13);
            });
        } else if (stage==17) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-grass-on.png", mc.getMainRenderTarget(), c -> {});
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==18) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-grass-off.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==19) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var level = viewer.serverLevel();
                viewer.setItemSlot(EquipmentSlot.HEAD, level.getPlayerByUUID(LAMP_WEARER).getItemBySlot(EquipmentSlot.HEAD).copy());
                var base = viewer.blockPosition();
                var log = net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState();
                level.setBlockAndUpdate(base.offset(0, 0, -2), log);
                level.setBlockAndUpdate(base.offset(1, 0, -3), log);
                viewer.connection.teleport(base.getX()-0.35, base.getY(), base.getZ()+0.75, -157, 26);
            });
        } else if (stage>=20 && stage<=22) {
            if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
                mc.setScreen(null);
                return;
            }
            String image = switch (stage) {
                case 20 -> "zk-flashlight-logs.png";
                case 21 -> "zk-unlit-logs.png";
                default -> "zk-torch-logs.png";
            };
            Screenshot.grab(mc.gameDirectory, image, mc.getMainRenderTarget(), c -> {});
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            if (stage==20) {
                server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
            } else if (stage==21) {
                server.execute(() -> {
                    var viewer = server.getPlayerList().getPlayer(id);
                    viewer.serverLevel().setBlockAndUpdate(viewer.blockPosition().offset(2, 0, -1),
                            net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState());
                });
            }
        } else if (stage==23) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
                var optic = ZombieKitItems.THERMAL_OPTIC.get().getDefaultInstance();
                ArmorDevices.optic().execute(viewer, optic);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.FRONT.slotId()), optic);
                viewer.setItemSlot(EquipmentSlot.HEAD, helmet);
                viewer.connection.teleport(viewer.getX(), 296, viewer.getZ(), 180, 0);
                var wall = viewer.blockPosition().offset(0, 0, -8);
                for (int x = -5; x <= 5; x++) for (int y = -1; y <= 5; y++)
                    viewer.serverLevel().setBlockAndUpdate(wall.offset(x, y, 0),
                            net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
            });
        } else if (stage==24) {
            if (!com.scarasol.zombiekit.client.shaders.ThermalShader.isActive()) throw new AssertionError("Thermal optic not active");
            Screenshot.grab(mc.gameDirectory, "zk-thermal-no-explosion.png", mc.getMainRenderTarget(), c -> {});
            var eye = mc.player.getEyePosition();
            mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                    eye.x - 1.6, eye.y, eye.z - 5, 0.8, 0, 0);
            mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                    eye.x + 3, eye.y, eye.z - 10, 0.8, 0, 0);
            ticks = 32;
        } else if (stage==25) {
            Screenshot.grab(mc.gameDirectory, "zk-thermal-explosion.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==26) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var viewer = server.getPlayerList().getPlayer(id);
                var rifle = com.tacz.guns.api.item.builder.GunItemBuilder.create()
                        .setId(new net.minecraft.resources.ResourceLocation("tacz", "m700"))
                        .putAttachment(com.tacz.guns.api.item.attachment.AttachmentType.SCOPE,
                                new net.minecraft.resources.ResourceLocation("tacz", "scope_mk5hd")).build();
                viewer.setItemSlot(EquipmentSlot.MAINHAND, rifle);
            });
        } else if (stage==27) {
            com.tacz.guns.client.input.AimKey.AIM_KEY.setDown(true);
            com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator.fromLocalPlayer(mc.player).aim(true);
        } else if (stage==28) {
            Screenshot.grab(mc.gameDirectory, "zk-tacz-thermal-reticle.png", mc.getMainRenderTarget(), c -> {});
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==29) {
            Screenshot.grab(mc.gameDirectory, "zk-tacz-normal-reticle.png", mc.getMainRenderTarget(), c -> {});
            com.tacz.guns.client.input.AimKey.AIM_KEY.setDown(false);
            com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator.fromLocalPlayer(mc.player).aim(false);
        } else if (stage==30) {
            mc.options.pauseOnLostFocus = pauseOnLostFocus;
            mc.stop();
        }
        stage++;
    }
}
