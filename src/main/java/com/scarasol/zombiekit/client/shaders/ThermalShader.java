package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalEntityRenderer;
import com.scarasol.zombiekit.api.client.ThermalItemRenderer;
import com.scarasol.zombiekit.init.ZombieKitTags;
import com.scarasol.zombiekit.item.armor.ExoArmor;
import com.scarasol.zombiekit.item.armor.attachment.ArmorDevices;
import com.scarasol.zombiekit.mixin.EntityShadowAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.fml.ModList;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT)
public final class ThermalShader {
    private static final ResourceLocation EFFECT = new ResourceLocation("zombiekit", "shaders/post/thermal.json");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Matrix4f inverseViewProjection = new Matrix4f();
    private static boolean active;
    private static boolean exoActive;
    private static boolean seeThroughWalls;
    private static boolean failed;
    private static boolean frameReady;
    private static boolean handHeatDrawn;
    private static LivingEntity gunHolder;
    private static final MultiBufferSource.BufferSource handBuffers = MultiBufferSource.immediate(new BufferBuilder(1024));
    private static boolean renderingEntities;
    private static boolean renderingMaterials;
    private static boolean shaderPack;
    private static boolean drawingShaderPackHand;
    private static RenderLevelStageEvent pendingWorld;
    private static boolean hasParticleVeil;
    private static boolean renderingParticleVeil;
    private static int previousLightTexture;
    static ShaderInstance surfaceShader;
    private static ShaderInstance fireOverlayShader;
    private static HeatChain chain;
    private static BlockHeatAtlas atlas;
    private static int width;
    private static int height;

    private static final class HeatChain extends PostChain {
        PostPass heatPass;
        final DynamicTexture materialLight;

        HeatChain(Minecraft mc) throws IOException {
            super(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), EFFECT);
            materialLight = new DynamicTexture(16, 16, false);
            materialLight.getPixels().fillRect(0, 0, 16, 16, -1);
            materialLight.upload();
        }

        @Override
        public void close() {
            materialLight.close();
            super.close();
        }

        @Override
        public PostPass addPass(String name, RenderTarget in, RenderTarget out) throws IOException {
            PostPass pass = super.addPass(name, in, out);
            if ("zombiekit:thermal".equals(name)) {
                heatPass = pass;
            }
            return pass;
        }
    }

    public static void setSeeThroughWalls(boolean enabled) {
        seeThroughWalls = enabled;
    }

    public static void setActive(boolean enabled) {
        if (active != enabled) {
            active = enabled;
            reset();
        }
    }

    public static boolean isActive() {
        return (active || exoActive) && !failed;
    }

    public static boolean isRenderingEntities() {
        return renderingEntities;
    }

    public static boolean rendersShaderPackHand() {
        return renderingMaterials && shaderPack;
    }

    public static boolean isDrawingShaderPackHand() {
        return drawingShaderPackHand;
    }

    public static void drawShaderPackHand(PoseStack pose, float tick) {
        if (!rendersShaderPackHand()) return;
        Minecraft mc = Minecraft.getInstance();
        drawingShaderPackHand = true;
        try {
            mc.gameRenderer.itemInHandRenderer.renderHandsWithItems(tick, pose, mc.renderBuffers().bufferSource(),
                    mc.player, mc.getEntityRenderDispatcher().getPackedLightCoords(mc.player, tick));
        } finally {
            drawingShaderPackHand = false;
        }
    }

    private static final class ShaderPacks {
        static boolean active() {
            return net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse();
        }
    }

    public static boolean drawingGun(ItemDisplayContext context) {
        return renderingMaterials && ((frameReady && context.firstPerson()) || (renderingEntities &&
                (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)));
    }

    public static LivingEntity gunHolder() {
        return gunHolder != null ? gunHolder : Minecraft.getInstance().player;
    }

    public static void drawGun(ItemDisplayContext context, java.util.function.Consumer<MultiBufferSource> draw) {
        if (!drawingGun(context)) return;
        Minecraft mc = Minecraft.getInstance();
        if (renderingEntities) {
            draw.accept(mc.renderBuffers().bufferSource());
            return;
        }
        RenderTarget hand = chain.getTempTarget("held_item_heat");
        try {
            if (!handHeatDrawn) {
                hand.setClearColor(0, 0, 0, 0);
                hand.clear(Minecraft.ON_OSX);
            }
            hand.bindWrite(true);
            handHeatDrawn = true;
            draw.accept(handBuffers);
            handBuffers.endBatch();
        } finally {
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    public static boolean shouldDrawParticle(boolean blocksVision) {
        if (!renderingParticleVeil && !blocksVision) hasParticleVeil = true;
        return renderingParticleVeil != blocksVision;
    }

    private static void reset() {
        CompiledHeatFaces.reset(java.util.Set.of());
        endMaterialPass();
        frameReady = false;
        failed = false;
        if (chain != null) {
            chain.close();
        }
        if (atlas != null) {
            atlas.close();
        }
        chain = null;
        atlas = null;
    }

    @Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Resources {
        @SubscribeEvent
        public static void registerShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                    "thermal_surface"), DefaultVertexFormat.POSITION_TEX_COLOR), shader -> surfaceShader = shader);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                    "thermal_fire_overlay"), DefaultVertexFormat.POSITION_COLOR_TEX), shader -> fireOverlayShader = shader);
        }

        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> reset());
            event.registerReloadListener((ResourceManagerReloadListener) GunHeatMapping::reload);
            event.registerReloadListener((ResourceManagerReloadListener) BlockHeatRules::reload);
            if (ModList.get().isLoaded("tacz")) TaczHeat.register();
        }
    }

    public static void beginMaterialPass() {
        Minecraft mc = Minecraft.getInstance();
        boolean enabled = mc.player != null && (ExoArmor.isVisionModeActive(mc.player, 3)
                || ArmorDevices.usingOptic(mc.player, com.scarasol.zombiekit.init.ZombieKitItems.THERMAL_OPTIC.get()));
        if (exoActive != enabled) {
            exoActive = enabled;
            if (!active) reset();
        }
        pendingWorld = null;
        shaderPack = isActive() && ModList.get().isLoaded("oculus") && ShaderPacks.active();
        handHeatDrawn = false;
        hasParticleVeil = false;
        EntityHeatGeometry.begin(isActive() && mc.level != null && !shaderPack);
        if (!isActive() || mc.level == null) {
            return;
        }
        try {
            ensureChain(mc);
            previousLightTexture = RenderSystem.getShaderTexture(2);
            renderingMaterials = true;
        } catch (Exception e) {
            disableOnError(e);
        } finally {
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    public static void bindMaterialLight() {
        if (renderingMaterials) {
            RenderSystem.setShaderTexture(2, chain.materialLight.getId());
        }
    }

    private static void endMaterialPass() {
        if (renderingMaterials) {
            if (RenderSystem.getShaderTexture(2) == chain.materialLight.getId()) {
                RenderSystem.setShaderTexture(2, previousLightTexture);
            }
            renderingMaterials = false;
        }
    }

    @SubscribeEvent
    public static void materialFog(ViewportEvent.ComputeFogColor event) {
        if (renderingMaterials) {
            event.setRed(0.2F);
            event.setGreen(0.2F);
            event.setBlue(0.2F);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            exoActive = false;
            reset();
        }
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        chunkChanged(event);
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        chunkChanged(event);
    }

    private static void chunkChanged(ChunkEvent event) {
        if (event.getLevel() instanceof ClientLevel level && atlas != null && event.getChunk() instanceof LevelChunk chunk) {
            atlas.chunkChanged(level, chunk, event instanceof ChunkEvent.Load);
        }
    }

    public static void blockChanged(ClientLevel level, BlockPos pos) {
        if (atlas != null) {
            atlas.changed(level, pos);
        }
    }

    static boolean refreshCompiledSection(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        return atlas != null && level != null && atlas.refresh(level, pos);
    }

    @SubscribeEvent
    public static void tagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED && atlas != null) {
            atlas.invalidate();
        }
    }

    private static void ensureChain(Minecraft mc) throws IOException {
        RenderTarget main = mc.getMainRenderTarget();
        if (chain == null) {
            chain = new HeatChain(mc);
            if (chain.heatPass == null) {
                throw new IOException("Missing thermal pass");
            }
            atlas = new BlockHeatAtlas();
            // Both lookups use textureSize; storage can grow as hot sections enter the view.
            chain.heatPass.addAuxAsset("HeatAtlas", atlas::textureId, 1, 1);
            chain.heatPass.addAuxAsset("HeatDirectory", atlas::directoryId, 1, 1);
            width = height = -1;
        }
        if (main.width != width || main.height != height) {
            width = main.width;
            height = main.height;
            chain.resize(width, height);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (shaderPack) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
                pendingWorld = event;
                return;
            }
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || pendingWorld == null) return;
            // AFTER_LEVEL carries the projection stack. Keep the world's actual view pose.
            event = pendingWorld;
            pendingWorld = null;
        } else if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        try {
            frameReady = false;
            RenderTarget main = mc.getMainRenderTarget();
            RenderTarget terrain = chain.getTempTarget("world_depth");
            terrain.setClearColor(0, 0, 0, 0);
            terrain.clear(Minecraft.ON_OSX);
            copyDepth(main, terrain);
            Vec3 camera = event.getCamera().getPosition();
            EffectInstance effect = chain.heatPass.getEffect();
            inverseViewProjection.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose()).invert();
            effect.safeGetUniform("InverseViewProjection").set(inverseViewProjection);
            float tick = event.getPartialTick();
            float sunAngle = mc.level.getSunAngle(tick);
            float sunHeight = Mth.cos(sunAngle);
            boolean normalSky = mc.level.effects().skyType() == DimensionSpecialEffects.SkyType.NORMAL;
            boolean sky = normalSky && event.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE;
            float rain = mc.level.getRainLevel(tick);
            float weatherScale = (1.0F - 0.5F * rain) * (1.0F - mc.level.getThunderLevel(tick));
            effect.safeGetUniform("Daylight").set(normalSky ? daylight(mc.level.getDayTime()) * weatherScale : 0.0F);
            effect.safeGetUniform("ShaderPack").set(shaderPack ? 1.0F : 0.0F);
            effect.safeGetUniform("ThermalSky").set(-Mth.sin(sunAngle), sunHeight,
                    1.0F - rain, sky ? 1.0F : 0.0F);
            atlas.prepare(mc.level, camera, effect);
            terrain.bindWrite(true);
            surfaceShader.safeGetUniform("DepthSlope").set(shaderPack ? 1.0F : 0.125F);
            atlas.surfaces.draw(camera, event.getPoseStack().last().pose(), event.getProjectionMatrix(),
                    event.getFrustum(), main.getDepthTextureId());
            renderEntities(mc, event, camera);
            effect.safeGetUniform("HasParticleVeil").set(hasParticleVeil ? 1.0F : 0.0F);
            if (hasParticleVeil) {
                drawParticleVeil(mc, event);
            }
            frameReady = true;
            if (shaderPack) RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        } catch (Exception e) {
            disableOnError(e);
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    private static float daylight(long dayTime) {
        // Unwrap sunrise across tick zero. Both horizon times include the edge of the solar disk.
        int time = Math.floorMod(dayTime, 24000);
        if (time >= 22950) time -= 24000;
        float phase;
        if (time < 6000) {
            phase = (time + 1050) / 7050.0F;
        } else if (time <= 13050) {
            return 1.0F;
        } else if (time < 18000) {
            phase = (18000 - time) / 4950.0F;
        } else {
            return 0.0F;
        }
        return phase * phase * (3.0F - 2.0F * phase);
    }

    public static boolean drawHeldItem(ItemStack stack, LivingEntity holder, ItemDisplayContext context, PoseStack pose,
                                       MultiBufferSource buffers, BakedModel model) {
        if (chain == null || atlas == null || !renderingMaterials) return false;
        Minecraft mc = Minecraft.getInstance();
        boolean thirdPerson = renderingEntities && (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        if (!thirdPerson && (!frameReady || !context.firstPerson())) return false;
        if (stack.is(ZombieKitTags.THERMAL_ITEM_BLACKLIST)) return thirdPerson;
        BlockItem block = stack.getItem() instanceof BlockItem item ? item : null;
        ThermalItemRenderer custom = HeldItemHeat.renderer(stack, model);
        if (custom == null && thirdPerson && ModList.get().isLoaded("tacz") && TaczHeat.thirdPerson(stack, holder, context, pose, buffers)) return true;
        if (custom == null && thirdPerson && ModList.get().isLoaded("superbwarfare")) {
            LivingEntity previous = gunHolder;
            try {
                gunHolder = holder;
                if (WarfareGunHeat.thirdPerson(stack, context, pose)) return true;
            } finally {
                gunHolder = previous;
            }
        }
        ThermalRegionProvider regions = custom == null && !model.isCustomRenderer() ? HeldItemHeat.regions(stack, holder, context) : null;
        int heat = 0;
        if (custom == null && regions == null) {
            if (block == null || model.isCustomRenderer()) return false;
            heat = Mth.clamp(block.getBlock().defaultBlockState().getLightEmission(holder.level(), holder.blockPosition()), 0, 15);
            if (heat == 0) return false;
        }
        RenderTarget hand = chain.getTempTarget("held_item_heat");
        pose.pushPose();
        try {
            if (!thirdPerson) {
                if (!handHeatDrawn) {
                    hand.setClearColor(0, 0, 0, 0);
                    hand.clear(Minecraft.ON_OSX);
                }
                hand.bindWrite(true);
                handHeatDrawn = true;
                buffers = handBuffers;
            }
            if (custom != null) {
                custom.renderThermal(stack, holder, context, mc.getFrameTime(), pose, buffers);
            } else {
                HeldItemHeat.drawBlock(stack, block, heat, context, pose, buffers, model, atlas.surfaces,
                        regions == null ? null : regions.getThermalRegions());
            }
            if (!thirdPerson) handBuffers.endBatch();
        } finally {
            pose.popPose();
            if (!thirdPerson) mc.getMainRenderTarget().bindWrite(true);
        }
        return thirdPerson;
    }

    public static ShaderInstance fireOverlay(ShaderInstance original) {
        if (!frameReady || !renderingMaterials || fireOverlayShader == null) return original;
        // Vanilla draws fire last, over both hands, without writing depth.
        finishFrame(Minecraft.getInstance().getFrameTime(), true);
        return isActive() ? fireOverlayShader : original;
    }

    public static void finishFrame(float partialTick, boolean hasHandDepth) {
        endMaterialPass();
        if (!frameReady) {
            return;
        }
        frameReady = false;
        chain.heatPass.getEffect().safeGetUniform("HasHandDepth").set(hasHandDepth ? 1.0F : 0.0F);
        chain.heatPass.getEffect().safeGetUniform("HasHeldHeat").set(handHeatDrawn ? 1.0F : 0.0F);
        processFrame(partialTick, false);
    }

    public static void finishScope(float partialTick) {
        processFrame(partialTick, true);
    }

    private static void processFrame(float partialTick, boolean scopeMonochrome) {
        try {
            chain.heatPass.getEffect().safeGetUniform("ScopeMonochrome").set(scopeMonochrome ? 1 : 0);
            RenderSystem.disableBlend();
            chain.process(partialTick);
        } catch (Exception e) {
            disableOnError(e);
        } finally {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private static void disableOnError(Exception e) {
        reset();
        failed = true;
        LOGGER.error("Thermal effect disabled until reload or reactivation", e);
    }

    static void copyDepth(RenderTarget main, RenderTarget target) {
        if (main.isStencilEnabled() && !target.isStencilEnabled()) {
            target.enableStencil();
        }
        target.copyDepthFrom(main);
    }

    private static void drawParticleVeil(Minecraft mc, RenderLevelStageEvent event) {
        RenderTarget main = mc.getMainRenderTarget();
        RenderTarget veil = chain.getTempTarget("particle_veil");
        veil.setClearColor(0, 0, 0, 0);
        veil.clear(Minecraft.ON_OSX);
        copyDepth(main, veil);
        try {
            veil.bindWrite(true);
            renderingParticleVeil = true;
            mc.particleEngine.render(event.getPoseStack(), mc.renderBuffers().bufferSource(), mc.gameRenderer.lightTexture(),
                    event.getCamera(), event.getPartialTick(), event.getFrustum());
        } finally {
            renderingParticleVeil = false;
            main.bindWrite(true);
        }
    }

    private static void renderEntities(Minecraft mc, RenderLevelStageEvent event, Vec3 camera) {
        RenderTarget main = mc.getMainRenderTarget();
        RenderTarget target = chain.getTempTarget("thermal_entity_buffer");
        target.setClearColor(0, 0, 0, 0);
        target.clear(Minecraft.ON_OSX);
        if (!seeThroughWalls && main.isStencilEnabled() && !target.isStencilEnabled()) target.enableStencil();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        boolean shadow = ((EntityShadowAccessor) dispatcher).zombiekit$shouldRenderShadow();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            target.bindWrite(true);
            boolean depthReady = EntityHeatGeometry.draw(main, target, seeThroughWalls);
            dispatcher.setRenderShadow(false);
            renderingEntities = true;
            if (shaderPack) {
                RenderSystem.enablePolygonOffset();
                RenderSystem.polygonOffset(-1.0F, -2.0F);
            }
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            float tick = event.getPartialTick();
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!isHotEntity(entity, dispatcher)) {
                    continue;
                }
                if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) {
                    continue;
                }
                if (!dispatcher.shouldRender(entity, event.getFrustum(), camera.x, camera.y, camera.z)) {
                    continue;
                }
                if (EntityHeatGeometry.has(entity)) continue;
                if (!depthReady && !seeThroughWalls) {
                    copyDepth(main, target);
                    target.bindWrite(true);
                    depthReady = true;
                }
                EntityHeatGeometry.fallback++;
                drawEntityHeat(entity, dispatcher, camera, tick, pose, buffers);
            }
            buffers.endBatch();
        } finally {
            if (shaderPack) {
                RenderSystem.polygonOffset(0, 0);
                RenderSystem.disablePolygonOffset();
            }
            renderingEntities = false;
            EntityHeatGeometry.end();
            dispatcher.setRenderShadow(shadow);
            pose.popPose();
            main.bindWrite(true);
        }
    }

    private static boolean isHotEntity(Entity entity, EntityRenderDispatcher dispatcher) {
        if (entity.getType().is(ZombieKitTags.THERMAL_ENTITY_BLACKLIST)) return false;
        return entity instanceof LivingEntity || entity.isOnFire() || entity instanceof GeoAnimatable
                || dispatcher.getRenderer(entity) instanceof ThermalEntityRenderer<?>
                || dispatcher.getRenderer(entity) instanceof GeoRenderer<?>
                || (ModList.get().isLoaded("superbwarfare") && WarfareVehicles.matches(entity));
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> void drawEntityHeat(T entity, EntityRenderDispatcher dispatcher, Vec3 camera,
                                                          float tick, PoseStack pose, MultiBufferSource buffers) {
        double x = Mth.lerp(tick, entity.xo, entity.getX()) - camera.x;
        double y = Mth.lerp(tick, entity.yo, entity.getY()) - camera.y;
        double z = Mth.lerp(tick, entity.zo, entity.getZ()) - camera.z;
        EntityRenderer<? super T> renderer = dispatcher.getRenderer(entity);
        if (renderer instanceof ThermalEntityRenderer<?> thermal) {
            Vec3 offset = renderer.getRenderOffset(entity, tick);
            pose.pushPose();
            try {
                pose.translate(x + offset.x, y + offset.y, z + offset.z);
                ((ThermalEntityRenderer<T>) thermal).renderThermal(entity, entity.getViewYRot(tick), tick, pose, buffers);
            } finally {
                pose.popPose();
            }
        } else {
            dispatcher.render(entity, x, y, z, entity.getViewYRot(tick), tick, pose, buffers, 15728880);
        }
    }

    private static final class WarfareVehicles {
        static boolean matches(Entity entity) {
            return entity instanceof com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
        }
    }
}
