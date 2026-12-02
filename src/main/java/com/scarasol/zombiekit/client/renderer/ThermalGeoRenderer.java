package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.api.client.ThermalEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public abstract class ThermalGeoRenderer<T extends Entity & GeoEntity & ThermalRegionProvider> extends GeoEntityRenderer<T>
        implements ThermalEntityRenderer<T> {
    private Iterable<ThermalRegion> regions;
    private VertexConsumer heatBuffer;

    protected ThermalGeoRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    @Override
    public void renderThermal(T entity, float yaw, float tick, PoseStack pose, MultiBufferSource buffers) {
        regions = entity.getThermalRegions();
        try {
            heatBuffer = buffers.getBuffer(ThermalEntityMaterial.surface(getTextureLocation(entity)));
            super.render(entity, yaw, tick, pose, type -> heatBuffer, 15728880);
        } finally {
            heatBuffer = null;
            regions = null;
        }
    }

    @Override
    public boolean shouldShowName(T entity) {
        return regions == null && super.shouldShowName(entity);
    }

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay,
                                  float red, float green, float blue, float alpha) {
        if (regions != null) {
            float heat = ThermalRegion.heatFor(regions, regionFor(bone));
            super.renderCubesOfBone(pose, bone, heatBuffer, light, overlay, 1, 1, 1, heat);
        } else {
            super.renderCubesOfBone(pose, bone, buffer, light, overlay, red, green, blue, alpha);
        }
    }

    protected net.minecraft.resources.ResourceLocation regionFor(GeoBone bone) {
        return ThermalRegion.id(bone.getName().toLowerCase(java.util.Locale.ROOT));
    }
}
