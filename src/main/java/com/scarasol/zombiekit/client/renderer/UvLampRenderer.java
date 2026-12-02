package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.client.model.UVlampModel;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class UvLampRenderer extends ThermalMachineRenderer<UvLampEntity, UVlampModel<UvLampEntity>> {
    private static final ResourceLocation LAMP_MASK = new ResourceLocation("zombiekit", "textures/entities/uv_lamp_heat.png");
    public UvLampRenderer(EntityRendererProvider.Context context) {
        super(context, new UVlampModel(context.bakeLayer(UVlampModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    protected void scale(UvLampEntity entity, PoseStack poseStack, float tick) {
        poseStack.scale(1.2f, 1.2f, 1.2f);
    }

    @Override
    protected ResourceLocation thermalRegion() {
        return UvLampEntity.LAMP;
    }

    @Override
    protected net.minecraft.client.renderer.RenderType thermalMaterial(UvLampEntity entity) {
        return com.scarasol.zombiekit.api.client.ThermalEntityMaterial.mask(LAMP_MASK);
    }


    @Override
    public ResourceLocation getTextureLocation(UvLampEntity entity) {
        if(entity.getPower() > 75 && entity.isHasBattery())return new ResourceLocation("zombiekit:textures/entities/uv_lamp_o1.png");
        else if(entity.getPower() > 50 && entity.isHasBattery())return new ResourceLocation("zombiekit:textures/entities/uv_lamp_o2.png");
        else if(entity.getPower() > 25 && entity.isHasBattery())return new ResourceLocation("zombiekit:textures/entities/uv_lamp_o3.png");
        else if(entity.isHasBattery())return new ResourceLocation("zombiekit:textures/entities/uv_lamp_o4.png");
        else return new ResourceLocation("zombiekit:textures/entities/uv_lamp_o5.png");
    }
}
