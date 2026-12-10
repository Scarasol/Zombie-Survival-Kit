package com.scarasol.zombiekit.client.model;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;

public class UvLampGeoModel extends GeoModel<UvLampEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation(ZombieKitMod.MODID, "geo/uv_lamp.geo.json");
    public static final DeviceStateTextures TEXTURES = new DeviceStateTextures("textures/entities/uv_lamp");

    @Override
    public ResourceLocation getModelResource(UvLampEntity lamp) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(UvLampEntity lamp) {
        int bars = lamp.isHasBattery() ? Mth.clamp((lamp.getPower() + 24) / 25, 0, 4) : 0;
        return TEXTURES.get(lamp.isLightswitch(), bars);
    }

    @Override
    public ResourceLocation getAnimationResource(UvLampEntity lamp) {
        return null;
    }
}
