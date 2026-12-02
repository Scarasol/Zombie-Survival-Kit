package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalEntityMaterial;
import com.scarasol.zombiekit.api.client.ThermalEntityRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

abstract class ThermalMachineRenderer<T extends Mob & ThermalRegionProvider, M extends EntityModel<T>>
        extends MobRenderer<T, M> implements ThermalEntityRenderer<T> {
    protected ThermalMachineRenderer(EntityRendererProvider.Context context, M model, float shadow) {
        super(context, model, shadow);
    }

    protected ResourceLocation thermalRegion() {
        return ThermalRegion.WHOLE;
    }

    protected RenderType thermalMaterial(T entity) {
        return ThermalEntityMaterial.surface(getTextureLocation(entity));
    }

    @Override
    public void renderThermal(T entity, float yaw, float tick, PoseStack pose, MultiBufferSource buffers) {
        float heat = ThermalRegion.heatFor(entity.getThermalRegions(), thermalRegion());
        if (heat == 0) return;
        float body = Mth.rotLerp(tick, entity.yBodyRotO, entity.yBodyRot);
        setupRotations(entity, pose, entity.tickCount + tick, body, tick);
        pose.scale(-1, -1, 1);
        scale(entity, pose, tick);
        pose.translate(0, -1.501f, 0);
        model.renderToBuffer(pose, buffers.getBuffer(thermalMaterial(entity)), 15728880, 0, 1, 1, 1, heat);
    }
}
