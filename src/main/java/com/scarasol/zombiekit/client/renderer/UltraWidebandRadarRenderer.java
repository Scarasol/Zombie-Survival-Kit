package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarasol.zombiekit.block.UltraWidebandRadarBlock;
import com.scarasol.zombiekit.block.entity.UltraWidebandRadarBlockEntity;
import com.scarasol.zombiekit.client.model.DeviceStateTextures;
import com.scarasol.zombiekit.client.model.ZombieKitGeoBlockModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public class UltraWidebandRadarRenderer extends ZombieKitGeoBlockRenderer<UltraWidebandRadarBlockEntity> {
    private static final DeviceStateTextures TEXTURES = new DeviceStateTextures("textures/block/ultra_wideband_radar");

    public UltraWidebandRadarRenderer() {
        super(new ZombieKitGeoBlockModel<>() {
            @Override
            public ResourceLocation getTextureResource(UltraWidebandRadarBlockEntity radar) {
                BlockState state = radar.getBlockState();
                return TEXTURES.get(state.getValue(UltraWidebandRadarBlock.RADAR_OPEN),
                        5 - state.getValue(UltraWidebandRadarBlock.RADAR_ELE));
            }
        });
        addRenderLayer(new DeviceGlowLayer<>(this, TEXTURES));
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack pose) {
        // The mount rotates about the center of the cell; GeoBlockRenderer starts at floor height.
        pose.translate(0, 0.5, 0);
        super.rotateBlock(facing, pose);
        pose.translate(0, -0.5, 0);
    }
}
