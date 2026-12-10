package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.client.model.DeviceStateTextures;
import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class DeviceGlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private final DeviceStateTextures textures;

    public DeviceGlowLayer(GeoRenderer<T> renderer, DeviceStateTextures textures) {
        super(renderer);
        this.textures = textures;
    }

    @Override
    public void render(PoseStack pose, T device, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (ThermalShader.isRenderingEntities()) return;
        RenderType glow = textures.getGlow(getRenderer().getTextureLocation(device));
        if (glow != null)
            getRenderer().reRender(model, pose, buffers, device, glow, buffers.getBuffer(glow),
                    partialTick, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
    }
}
