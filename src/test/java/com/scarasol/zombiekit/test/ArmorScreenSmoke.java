package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.client.screen.EquipmentModificationScreen;
import com.scarasol.zombiekit.client.screen.ArmorWheelScreen;
import com.scarasol.zombiekit.init.ZombieKitKeyMappings;
import net.minecraft.client.KeyMapping;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.init.ZombieKitTabs;
import com.scarasol.zombiekit.item.api.Parts;
import com.scarasol.zombiekit.item.armor.Camouflage;
import com.scarasol.zombiekit.item.armor.attachment.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraftforge.common.util.FakePlayer;
import com.mojang.authlib.GameProfile;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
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
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        LocalPlayerDataHolder data = com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator.fromLocalPlayer(player).getDataHolder();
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
            IntegratedServer server=mc.getSingleplayerServer();
            UUID id=mc.player.getUUID();
            server.execute(()->{
                ServerPlayer player=server.getPlayerList().getPlayer(id);
                ItemStack helmet=new ItemStack(ZombieKitItems.STANDARD_TACTICAL_HELMET.get());
                Camouflage.FOREST.apply(helmet);
                ArmorLoadout.write(helmet,List.of(ArmorSlot.LAMP.slotId()),new ItemStack(ZombieKitItems.HELMET_FLASHLIGHT.get()));
                player.setItemSlot(EquipmentSlot.HEAD,helmet);
                ItemStack chest=new ItemStack(ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get());
                Camouflage.FOREST.apply(chest);
                ArmorLoadout.write(chest,List.of(ArmorSlot.VEST.slotId()),new ItemStack(ZombieKitItems.PLATE_CARRIER.get()));
                player.setItemSlot(EquipmentSlot.CHEST,chest);
                player.getInventory().add(new ItemStack(ZombieKitItems.THERMAL_OPTIC.get()));
            });
        } else if (stage==2) {
            ItemStack lamp = ArmorLoadout.child(mc.player.getItemBySlot(EquipmentSlot.HEAD), ArmorSlot.LAMP.slotId());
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
            IntegratedServer server=mc.getSingleplayerServer();
            UUID id=mc.player.getUUID();
            server.execute(()->{
                ItemStack helmet=server.getPlayerList().getPlayer(id).getItemBySlot(EquipmentSlot.HEAD);
                ArmorLoadout.write(helmet,List.of(ArmorSlot.FRONT.slotId()),new ItemStack(ZombieKitItems.NIGHT_OPTIC.get()));
                ItemStack chest=server.getPlayerList().getPlayer(id).getItemBySlot(EquipmentSlot.CHEST);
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
            mc.setScreen(null);
            if (!mc.player.getMainHandItem().isEmpty()) throw new AssertionError("Expected empty main hand");
            KeyMapping.click(ZombieKitKeyMappings.MODIFICATION_GUI.getKey());
        } else if (stage==6) {
            if (!(mc.screen instanceof EquipmentModificationScreen)) throw new AssertionError("Equipment editor did not open with empty main hand");
            Screenshot.grab(mc.gameDirectory,"zk-armor-slot-label-size.png",mc.getMainRenderTarget(),c->{});
        }
        else if (stage==7) {
            mc.setScreen(null);
            List<Item> items = ZombieKitItems.REGISTRY.getEntries().stream()
                    .map(entry -> entry.get()).filter(AttachmentItem.class::isInstance).toList();
            net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(
                    mc.player.connection.enabledFeatures(), true, mc.player.level().registryAccess());
            if (items.size() != 26 || !items.stream().allMatch(item ->
                    ZombieKitTabs.TAB_ZOMBIEKIT_PARTS.get().contains(item.getDefaultInstance())
                            && !ZombieKitTabs.TAB_ZOMBIEKIT_COMBAT.get().contains(item.getDefaultInstance())))
                throw new AssertionError("Expected all 26 armor attachments in the parts tab only, registered " + items.size());
            SimpleContainer inventory = new SimpleContainer(27);
            int index = 0;
            for (Item item : items) inventory.setItem(index++, item.getDefaultInstance());
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).openMenu(new SimpleMenuProvider(
                    (syncId, playerInventory, player) -> ChestMenu.threeRows(syncId, playerInventory, inventory),
                    Component.translatable("armor.zombiekit.attachments"))));
        } else if (stage==8) {
            if (!(mc.screen instanceof ContainerScreen)) throw new AssertionError("Attachment inventory did not open");
            Screenshot.grab(mc.gameDirectory, "zk-armor-attachment-icons.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==9) {
            mc.player.closeContainer();
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                ServerLevel level = player.serverLevel();
                BlockPos base = player.blockPosition().atY(280);
                int wall = 17;
                for (int x = -6; x <= 6; x++) for (int y = 0; y <= 6; y++) for (int z = -32; z <= wall; z++) {
                    if (Math.abs(x)==6 || y==0 || y==6 || z==-32 || z==wall)
                        level.setBlockAndUpdate(base.offset(x,y,z), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
                }
                player.connection.teleport(base.getX()+0.5, 281, base.getZ()+0.9, 0, 0);
            });
        } else if (stage==10) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-wall-16-on.png", mc.getMainRenderTarget(), c -> {});
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==11) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-wall-16-off.png", mc.getMainRenderTarget(), c -> {});
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ServerLevel level = viewer.serverLevel();
                FakePlayer wearer = new FakePlayer(level, new GameProfile(LAMP_WEARER, "LampWearer"));
                wearer.moveTo(viewer.getX()+2, viewer.getY(), viewer.getZ(), 0, 0);
                wearer.setYHeadRot(0);
                ItemStack helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
                Camouflage.FOREST.apply(helmet);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.LAMP.slotId()), ZombieKitItems.HELMET_FLASHLIGHT.get().getDefaultInstance());
                wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
                viewer.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(wearer)));
                level.addNewPlayer(wearer);
            });
        } else if (stage==12) {
            IntegratedServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                FakePlayer wearer = (FakePlayer) server.overworld().getPlayerByUUID(LAMP_WEARER);
                ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
                ItemStack lamp = ArmorLoadout.child(helmet, ArmorSlot.LAMP.slotId());
                ArmorDevices.light().execute(wearer, lamp);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.LAMP.slotId()), lamp);
                wearer.doTick();
            });
        } else if (stage==13) {
            Player wearer = mc.level.getPlayerByUUID(LAMP_WEARER);
            if (wearer == null || !ArmorDevices.enabled(ArmorLoadout.child(wearer.getItemBySlot(EquipmentSlot.HEAD), ArmorSlot.LAMP.slotId())))
                throw new AssertionError("Observer did not receive the remote player's enabled lamp");
            Screenshot.grab(mc.gameDirectory, "zk-helmet-lamp-teammate.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==14) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                Player wearer = viewer.serverLevel().getPlayerByUUID(LAMP_WEARER);
                viewer.setItemSlot(EquipmentSlot.HEAD, wearer.getItemBySlot(EquipmentSlot.HEAD).copy());
                viewer.connection.teleport(viewer.getX(), viewer.getY(), viewer.getZ(), 180, 7);
            });
        } else if (stage==15) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-falloff.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==16) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ServerLevel level = viewer.serverLevel();
                BlockPos base = viewer.blockPosition().atY(295);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                level.setDayTime(18000);
                for (int x = -24; x <= 24; x++) for (int z = -64; z <= 3; z++)
                    level.setBlockAndUpdate(base.offset(x, 0, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                viewer.connection.teleport(base.getX()+0.5, 296, base.getZ()+0.5, 180, 13);
            });
        } else if (stage==17) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-grass-on.png", mc.getMainRenderTarget(), c -> {});
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==18) {
            Screenshot.grab(mc.gameDirectory, "zk-flashlight-grass-off.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==19) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ServerLevel level = viewer.serverLevel();
                viewer.setItemSlot(EquipmentSlot.HEAD, level.getPlayerByUUID(LAMP_WEARER).getItemBySlot(EquipmentSlot.HEAD).copy());
                BlockPos base = viewer.blockPosition();
                BlockState log = net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState();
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
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            if (stage==20) {
                server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
            } else if (stage==21) {
                server.execute(() -> {
                    ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                    viewer.serverLevel().setBlockAndUpdate(viewer.blockPosition().offset(2, 0, -1),
                            net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState());
                });
            }
        } else if (stage==23) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ItemStack helmet = ZombieKitItems.STANDARD_TACTICAL_HELMET.get().getDefaultInstance();
                ItemStack optic = ZombieKitItems.THERMAL_OPTIC.get().getDefaultInstance();
                ArmorDevices.optic().execute(viewer, optic);
                ArmorLoadout.write(helmet, List.of(ArmorSlot.FRONT.slotId()), optic);
                viewer.setItemSlot(EquipmentSlot.HEAD, helmet);
                viewer.connection.teleport(viewer.getX(), 296, viewer.getZ(), 180, 0);
                BlockPos wall = viewer.blockPosition().offset(0, 0, -8);
                for (int x = -5; x <= 5; x++) for (int y = -1; y <= 5; y++)
                    viewer.serverLevel().setBlockAndUpdate(wall.offset(x, y, 0),
                            net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
            });
        } else if (stage==24) {
            if (!com.scarasol.zombiekit.client.shaders.ThermalShader.isActive()) throw new AssertionError("Thermal optic not active");
            Screenshot.grab(mc.gameDirectory, "zk-thermal-no-explosion.png", mc.getMainRenderTarget(), c -> {});
            Vec3 eye = mc.player.getEyePosition();
            mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                    eye.x - 1.6, eye.y, eye.z - 5, 0.8, 0, 0);
            mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
                    eye.x + 3, eye.y, eye.z - 10, 0.8, 0, 0);
            ticks = 32;
        } else if (stage==25) {
            Screenshot.grab(mc.gameDirectory, "zk-thermal-explosion.png", mc.getMainRenderTarget(), c -> {});
        } else if (stage==26) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ItemStack rifle = com.tacz.guns.api.item.builder.GunItemBuilder.create()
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
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        } else if (stage==29) {
            Screenshot.grab(mc.gameDirectory, "zk-tacz-normal-reticle.png", mc.getMainRenderTarget(), c -> {});
            com.tacz.guns.client.input.AimKey.AIM_KEY.setDown(false);
            com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator.fromLocalPlayer(mc.player).aim(false);
        } else if (stage==30) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer viewer = server.getPlayerList().getPlayer(id);
                ItemStack weapon = ZombieKitItems.MACHETE.get().getDefaultInstance();
                viewer.setItemSlot(EquipmentSlot.MAINHAND, weapon);
                viewer.getInventory().setItem(10, ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get().getDefaultInstance());
                viewer.getInventory().setItem(11, ZombieKitItems.ADVANCED_BURNING_BATTLE_PARTS.get().getDefaultInstance());
                viewer.getInventory().setItem(12, ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get().getDefaultInstance());
                viewer.setItemSlot(EquipmentSlot.CHEST, ZombieKitItems.STANDARD_TACTICAL_CHESTPLATE.get().getDefaultInstance());
            });
        } else if (stage==31) {
            KeyMapping.click(ZombieKitKeyMappings.MODIFICATION_GUI.getKey());
        } else if (stage>=32 && stage<=43) {
            if (!(mc.screen instanceof EquipmentModificationScreen screen)) throw new AssertionError("Equipment editor missing");
            int panel = screen.width/2, stride = 23;
            for (Parts.PartsType slot : com.scarasol.zombiekit.item.api.Parts.PartsType.values()) {
                MutableComponent label = Component.translatable("gui.zombiekit.weapon_modification_gui."+slot.label);
                stride = Math.max(stride,(int)Math.ceil(mc.font.width(label)*0.8F)+6);
            }
            int slotX = panel+(stride-23)/2, slotY = 28+mc.font.lineHeight;
            int weaponTab = panel + Math.min(82,(panel-14)/2) + 10;
            int pickerX = slotX+152 <= screen.width ? slotX+20 : slotX-134;
            int left = (Math.max(8,(screen.width-440)/2)+panel)/2;
            Parts.PartsType battle = com.scarasol.zombiekit.item.api.Parts.PartsType.BATTLE;
            ItemStack host = mc.player.getMainHandItem();
            switch (stage) {
                case 32 -> {
                    if (com.scarasol.zombiekit.item.api.Parts.PartsType.CHARGING.unlocked(host)) throw new AssertionError("Expected locked slot");
                    Screenshot.grab(mc.gameDirectory,"zk-fitting-weapon.png",mc.getMainRenderTarget(),c->{});
                    screen.mouseClicked(left,screen.height/2,0);
                    if (!screen.mouseDragged(left+32,screen.height/2,0,32,0)) throw new AssertionError("Weapon preview did not rotate");
                    screen.mouseReleased(left+32,screen.height/2,0);
                    if (screen.mouseDragged(left+40,screen.height/2,0,8,0)) throw new AssertionError("Weapon drag continued after release");
                    screen.mouseClicked(slotX+8,slotY+8,0);
                }
                case 33 -> {
                    Screenshot.grab(mc.gameDirectory,"zk-fitting-weapon-picker.png",mc.getMainRenderTarget(),c->{});
                    screen.mouseClicked(pickerX+32,slotY+36,0);
                }
                case 34 -> {
                    if (!battle.installed(host).isEmpty()) throw new AssertionError("Incompatible part installed");
                    screen.mouseClicked(pickerX+12,slotY+36,0);
                }
                case 35 -> {
                    if (!battle.installed(host).is(ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get())) throw new AssertionError("Install failed");
                    screen.mouseClicked(slotX+8,slotY+8,0);
                }
                case 36 -> screen.mouseClicked(pickerX+32,slotY+36,0);
                case 37 -> {
                    if (!battle.installed(host).is(ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get()) ||
                            mc.player.getInventory().countItem(ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS.get()) != 1)
                        throw new AssertionError("Swap did not return old part");
                    screen.mouseClicked(slotX+8,slotY+8,0);
                }
                case 38 -> screen.mouseClicked(slotX+8,slotY+8,0);
                case 39 -> {
                    if (!battle.installed(host).isEmpty() || mc.player.getInventory().countItem(ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS.get()) != 1)
                        throw new AssertionError("Remove failed");
                    screen.mouseClicked(panel+8,10,0);
                }
                case 40 -> screen.mouseClicked(left+8,screen.height-12,0);
                case 41 -> {
                    int colorStride = 32;
                    for (Camouflage color : Camouflage.values()) colorStride = Math.max(colorStride,mc.font.width(color.label())+4);
                    screen.mouseClicked(panel+colorStride+6,107,0);
                    Screenshot.grab(mc.gameDirectory,"zk-fitting-paint-before.png",mc.getMainRenderTarget(),c->{});
                }
                case 42 -> {
                    Screenshot.grab(mc.gameDirectory,"zk-fitting-paint-selected.png",mc.getMainRenderTarget(),c->{});
                    screen.mouseClicked(weaponTab,10,0);
                }
                case 43 -> screen.mouseClicked(panel+8,10,0);
            }
        } else if (stage==44) {
            Screenshot.grab(mc.gameDirectory,"zk-fitting-paint-restored.png",mc.getMainRenderTarget(),c->{});
            mc.options.pauseOnLostFocus = pauseOnLostFocus;
            mc.stop();
        }
        stage++;
    }
}
