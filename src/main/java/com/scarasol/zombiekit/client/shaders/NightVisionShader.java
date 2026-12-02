package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.item.armor.ExoArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class NightVisionShader {
    private static final ResourceLocation EFFECT = new ResourceLocation(ZombieKitMod.MODID, "shaders/post/night_vision.json");
    private static PostChain chain;
    private static int width;
    private static int height;
    private static boolean failed;

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> reset());
    }

    private static void reset() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
        failed = false;
    }

    public static void render(float tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!ExoArmor.isVisionModeActive(mc.player, 1) || ThermalShader.isActive()) {
            if (chain != null || failed) reset();
            return;
        }
        if (failed) return;
        var main = mc.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, EFFECT);
                width = height = -1;
            }
            if (main.width != width || main.height != height) {
                width = main.width;
                height = main.height;
                chain.resize(width, height);
            }
            RenderSystem.disableBlend();
            chain.process(tick);
        } catch (Exception e) {
            reset();
            failed = true;
            LogUtils.getLogger().error("Could not render night vision", e);
        } finally {
            main.bindWrite(true);
        }
    }
}
