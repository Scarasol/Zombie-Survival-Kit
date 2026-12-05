package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.armor.attachment.ArmorDevices;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import com.scarasol.zombiekit.mixin.LightTextureAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

import java.io.IOException;

/** 用当前帧的场景深度，将盔灯光束投到相机可见的表面。 */
@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT)
public class HelmetLampShader {
    private static final Matrix4f viewProjection = new Matrix4f();
    private static final Matrix4f inverseViewProjection = new Matrix4f();
    private static LampChain chain;
    private static boolean failed;
    private static boolean terrainReady;

    private static void prepare(Minecraft mc) throws IOException {
        if (chain == null) chain = new LampChain(mc);
        RenderTarget lit = chain.getTempTarget("lit");
        RenderTarget main = mc.getMainRenderTarget();
        if (lit.width != main.width || lit.height != main.height) chain.resize(main.width, main.height);
    }

    private static boolean enabled(LivingEntity wearer) {
        if (wearer.isSpectator() || !wearer.isAlive()) return false;
        ItemStack lamp = ArmorLoadout.child(wearer.getItemBySlot(EquipmentSlot.HEAD), ArmorSlot.LAMP.slotId());
        return lamp.is(ZombieKitItems.HELMET_FLASHLIGHT.get()) && ArmorDevices.enabled(lamp);
    }

    public static boolean beginTerrain(RenderType type) {
        terrainReady = false;
        Minecraft mc = Minecraft.getInstance();
        if (type != RenderType.solid() || failed || mc.level == null || ThermalShader.isActive()) return false;
        if (ModList.get().isLoaded("oculus") && ShaderPacks.active()) return false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity wearer) || !enabled(wearer)) continue;
            try {
                prepare(mc);
                RenderTarget main = mc.getMainRenderTarget();
                main.bindWrite(false);
                attach(GL30.GL_COLOR_ATTACHMENT1, chain.getTempTarget("material").getColorTextureId());
                attach(GL30.GL_COLOR_ATTACHMENT2, chain.getTempTarget("lighting").getColorTextureId());
                GL30.glDrawBuffers(new int[]{GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1, GL30.GL_COLOR_ATTACHMENT2});
                float[] clear = {0, 0, 0, 0};
                GL30.glClearBufferfv(GL30.GL_COLOR, 1, clear);
                GL30.glClearBufferfv(GL30.GL_COLOR, 2, clear);
                return true;
            } catch (Exception e) {
                failed = true;
                LogUtils.getLogger().error("Could not capture terrain for helmet lamp", e);
            }
            break;
        }
        return false;
    }

    private static class ShaderPacks {
        static boolean active() {
            return net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse();
        }
    }

    private static void attach(int attachment, int texture) {
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, attachment, GL30.GL_TEXTURE_2D, texture, 0);
    }

    public static void endTerrain(PoseStack pose, Matrix4f projection) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        main.bindWrite(false);
        GL30.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0);
        attach(GL30.GL_COLOR_ATTACHMENT1, 0);
        attach(GL30.GL_COLOR_ATTACHMENT2, 0);
        RenderTarget base = chain.getTempTarget("terrain");
        ThermalShader.copyDepth(main, base);
        blitColor(main, base);
        main.bindWrite(false);
        terrainReady = true;
        viewProjection.set(projection).mul(pose.last().pose());
        draw(mc, mc.getFrameTime(), true);
    }

    private static void blitColor(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height,
                GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
    }

    @Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Reload {
        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> {
                if (chain != null) chain.close();
                chain = null;
                failed = false;
            });
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (failed || ThermalShader.isActive()) return;
        // AFTER_LEVEL 已切换到投影栈，先保存世界实际使用的视图变换。
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            viewProjection.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        draw(mc, event.getPartialTick(), false);
    }

    private static void draw(Minecraft mc, float tick, boolean terrainPass) {
        Camera camera = mc.gameRenderer.getMainCamera();
        RenderTarget main = mc.getMainRenderTarget();
        int range = ArmorAttachmentConfig.LIGHT_RANGE.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity wearer) || !enabled(wearer)) continue;
            boolean firstPerson = wearer == camera.getEntity() && !camera.isDetached();
            float yaw = firstPerson ? camera.getYRot() : Mth.rotLerp(tick, wearer.yHeadRotO, wearer.yHeadRot);
            float pitch = firstPerson ? camera.getXRot() : wearer.getViewXRot(tick);
            Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
            Vec3 left = Vec3.directionFromRotation(0, yaw - 90);
            Vec3 origin = firstPerson ? Vec3.ZERO : wearer.getEyePosition(tick).subtract(camera.getPosition());
            origin = origin.add(left.scale(0.19)).add(forward.scale(0.10)).add(0, 0.08, 0);
            try {
                prepare(mc);
                RenderTarget lit = chain.getTempTarget("lit");
                EffectInstance effect = chain.pass.getEffect();
                effect.safeGetUniform("TerrainPhase").set(terrainPass ? 1 : terrainReady ? 2 : 0);
                effect.safeGetUniform("InverseViewProjection").set(viewProjection.invert(inverseViewProjection));
                effect.safeGetUniform("ViewProjection").set(viewProjection);
                effect.safeGetUniform("LampOrigin").set((float) origin.x, (float) origin.y, (float) origin.z);
                effect.safeGetUniform("LampDirection").set((float) forward.x, (float) forward.y, (float) forward.z);
                effect.safeGetUniform("LampRange").set((float) range);
                effect.safeGetUniform("CameraMounted").set(firstPerson ? 1.0F : 0.0F);
                RenderSystem.disableBlend();
                chain.process(tick);
                blitColor(lit, main);
            } catch (Exception e) {
                failed = true;
                LogUtils.getLogger().error("Could not render helmet lamp", e);
                return;
            } finally {
                main.bindWrite(true);
                if (terrainPass) {
                    RenderSystem.enableDepthTest();
                    RenderSystem.depthMask(true);
                    RenderSystem.depthFunc(GL30.GL_LEQUAL);
                }
            }
        }
    }

    private static class LampChain extends PostChain {
        private PostPass pass;

        LampChain(Minecraft mc) throws IOException {
            super(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                    new ResourceLocation(ZombieKitMod.MODID, "shaders/post/helmet_lamp.json"));
            DynamicTexture lightmap = ((LightTextureAccessor) mc.gameRenderer.lightTexture()).zombiekit$lightTexture();
            pass.addAuxAsset("BlockLightmap", lightmap::getId, 16, 16);
            resize(mc.getMainRenderTarget().width, mc.getMainRenderTarget().height);
        }

        @Override
        public PostPass addPass(String name, RenderTarget in, RenderTarget out) throws IOException {
            pass = super.addPass(name, in, out);
            return pass;
        }
    }
}
