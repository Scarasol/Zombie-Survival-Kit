package com.scarasol.zombiekit.api.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.scarasol.zombiekit.ZombieKitMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.util.function.Function;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ThermalEntityMaterial extends RenderType {
    private static ShaderInstance shader;
    private static ShaderInstance itemShader;
    private static ShaderInstance surfaceShader;
    private static ShaderInstance gunShader;
    private static final Function<ResourceLocation, RenderType> HELD_GUNS = Util.memoize(texture ->
            create("zombiekit_held_gun", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder().setShaderState(new ShaderStateShard(() -> gunShader))
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL).createCompositeState(false)));
    private static final Function<ResourceLocation, RenderType> SURFACES = Util.memoize(texture ->
            create("zombiekit_thermal_model", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder().setShaderState(new ShaderStateShard(() -> surfaceShader))
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL).createCompositeState(false)));
    private static final RenderType BAKED_ITEM = create("zombiekit_thermal_item", DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> itemShader))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                    .setCullState(NO_CULL).createCompositeState(false));
    private static final Function<ResourceLocation, RenderType> MASKS = Util.memoize(texture ->
            create("zombiekit_thermal_entity", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader))
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL).createCompositeState(false)));

    private ThermalEntityMaterial(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                                  boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    @SubscribeEvent
    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                "thermal_held_gun"), DefaultVertexFormat.NEW_ENTITY), instance -> gunShader = instance);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                "thermal_model"), DefaultVertexFormat.NEW_ENTITY), instance -> surfaceShader = instance);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                "thermal_entity_mask"), DefaultVertexFormat.NEW_ENTITY), instance -> shader = instance);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(ZombieKitMod.MODID,
                "thermal_item"), DefaultVertexFormat.NEW_ENTITY), instance -> itemShader = instance);
    }

    public static RenderType bakedItem() {
        return BAKED_ITEM;
    }

    public static RenderType surface(ResourceLocation texture) {
        return SURFACES.apply(texture);
    }

    public static RenderType gun(ResourceLocation texture, boolean firstPerson) {
        return firstPerson ? HELD_GUNS.apply(texture) : surface(texture);
    }

    public static RenderType mask(ResourceLocation texture) {
        return MASKS.apply(texture);
    }
}
