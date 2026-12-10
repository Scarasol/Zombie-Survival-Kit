package com.scarasol.zombiekit.client.renderer;

import com.scarasol.zombiekit.client.model.UvLampGeoModel;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;

public class UvLampRenderer extends ThermalGeoRenderer<UvLampEntity> {
    public UvLampRenderer(EntityRendererProvider.Context context) {
        super(context, new UvLampGeoModel());
        this.shadowRadius = 0.5f;
        addRenderLayer(new DeviceGlowLayer<>(this, UvLampGeoModel.TEXTURES));
    }

    @Override
    protected ResourceLocation regionFor(GeoBone bone) {
        return "lamps".equals(bone.getName()) ? UvLampEntity.LAMP : super.regionFor(bone);
    }
}
