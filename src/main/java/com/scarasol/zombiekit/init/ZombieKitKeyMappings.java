package com.scarasol.zombiekit.init;

import com.scarasol.zombiekit.item.armor.ExoArmor;
import com.scarasol.zombiekit.network.KeyBindPacket;
import com.scarasol.zombiekit.network.NetworkHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.scarasol.zombiekit.client.screen.EquipmentModificationScreen;
import com.scarasol.zombiekit.item.api.ModifiableWeapon;
import com.scarasol.zombiekit.client.screen.ArmorWheelScreen;
import com.scarasol.zombiekit.client.screen.WheelMenuRender;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.ShaderInstance;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = {Dist.CLIENT})
public class ZombieKitKeyMappings {
    public static final KeyMapping ARMOR_FITTING = new KeyMapping("key.zombiekit.armor_fitting", GLFW.GLFW_KEY_J, "key.categories.zombiekit");
    public static final KeyMapping ARMOR_WHEEL = new KeyMapping("key.zombiekit.armor_wheel", GLFW.GLFW_KEY_H, "key.categories.zombiekit");

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation("zombiekit", "wheel_menu"),
                DefaultVertexFormat.POSITION_TEX), shader -> WheelMenuRender.shader = shader);
    }
    public static final KeyMapping EXO_SNEAK_MODE = new KeyMapping("key.zombiekit.exo_sneak_mode", GLFW.GLFW_KEY_C, "key.categories.zombiekit");
    public static final KeyMapping EXO_COMBAT_MODE = new KeyMapping("key.zombiekit.exo_combat_mode", GLFW.GLFW_KEY_V, "key.categories.zombiekit");
    public static final KeyMapping EXO_REACTIVE_ARMOR = new KeyMapping("key.zombiekit.exo_reactive_armor", GLFW.GLFW_KEY_X, "key.categories.zombiekit");
    public static final KeyMapping EXO_RADAR = new KeyMapping("key.zombiekit.exo_radar", GLFW.GLFW_KEY_Z, "key.categories.zombiekit");
    public static final KeyMapping EXO_FLY_MODE = new KeyMapping("key.zombiekit.exo_fly_mode", GLFW.GLFW_KEY_G, "key.categories.zombiekit");
    public static final KeyMapping MODIFICATION_GUI = new KeyMapping("key.zombiekit.modification_gui", GLFW.GLFW_KEY_Y, "key.categories.zombiekit");
    public static final KeyMapping CHARGING_PARTS = new KeyMapping("key.zombiekit.charging_parts", GLFW.GLFW_KEY_R, "key.categories.zombiekit");
    public static final KeyMapping FLAMETHROWER_RELOAD = new KeyMapping("key.zombiekit.flamethrower_reload", GLFW.GLFW_KEY_R, "key.categories.zombiekit");


    @SubscribeEvent
    public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
        event.register(ARMOR_FITTING);
        event.register(ARMOR_WHEEL);
        event.register(EXO_SNEAK_MODE);
        event.register(EXO_REACTIVE_ARMOR);
        event.register(EXO_COMBAT_MODE);
        event.register(EXO_RADAR);
        event.register(EXO_FLY_MODE);
        event.register(MODIFICATION_GUI);
        event.register(CHARGING_PARTS);
        event.register(FLAMETHROWER_RELOAD);
    }

    @Mod.EventBusSubscriber({Dist.CLIENT})
    public static class KeyEventListener {
        private static boolean wheelHeld;
        @SubscribeEvent
        public static void onOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
            Screen screen = Minecraft.getInstance().screen;
            if (screen instanceof EquipmentModificationScreen || (screen instanceof ArmorWheelScreen &&
                    event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CROSSHAIR.id())))
                event.setCanceled(true);
        }
        @SubscribeEvent
        public static void onKeyInput(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            if (!ARMOR_WHEEL.isDown()) wheelHeld = false;
            if (Minecraft.getInstance().screen == null) {
                if (ARMOR_FITTING.consumeClick())
                    Minecraft.getInstance().setScreen(new EquipmentModificationScreen(EquipmentModificationScreen.Page.ARMOR));
                else if (ARMOR_WHEEL.consumeClick()) {
                    if (!wheelHeld) ArmorWheelScreen.onWheelPress(Minecraft.getInstance());
                    wheelHeld = ARMOR_WHEEL.isDown();
                    while (ARMOR_WHEEL.consumeClick()) { /* 丢弃本次长按的重复输入。 */ }
                } else if (MODIFICATION_GUI.consumeClick()) {
                    if (Minecraft.getInstance().player.getMainHandItem().getItem() instanceof ModifiableWeapon)
                        Minecraft.getInstance().setScreen(new EquipmentModificationScreen(EquipmentModificationScreen.Page.WEAPON));
                } else if (CHARGING_PARTS.consumeClick())
                    NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(7));
                else if (FLAMETHROWER_RELOAD.consumeClick())
                    NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(8));
                else if (ExoArmor.numberOfSuit(Minecraft.getInstance().player) == 4)
                    if (EXO_SNEAK_MODE.consumeClick()) {
                        NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(1));
                    } else if (EXO_COMBAT_MODE.consumeClick()) {
                        NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(2));
                    } else if (EXO_REACTIVE_ARMOR.consumeClick()) {
                        NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(3));
                    } else if (EXO_RADAR.consumeClick())
                        NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(4));
                    else if (EXO_FLY_MODE.consumeClick())
                        NetworkHandler.PACKET_HANDLER.sendToServer(new KeyBindPacket(5));
            }
        }
    }

}
