package com.scarasol.zombiekit.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.client.model.ZombieKitGeoBlockModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.stream.IntStream;

public class ElectrolyzerRenderer extends ZombieKitGeoBlockRenderer<ElectrolyzerBlockEntity> {
    private static final ResourceLocation[] WORKING_TEXTURES = IntStream.range(0, 8)
            .mapToObj(index -> new ResourceLocation(ZombieKitMod.MODID,
                    "textures/block/electrolyzer/working_" + index + ".png"))
            .toArray(ResourceLocation[]::new);
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(new ResourceLocation(ZombieKitMod.MODID,
            "textures/block/electrolyzer/glowmask.png"));

    public ElectrolyzerRenderer() {
        super(new ZombieKitGeoBlockModel<>() {
            @Override
            public ResourceLocation getTextureResource(ElectrolyzerBlockEntity furnace) {
                if (furnace.isRunning() && furnace.getLevel() != null) {
                    long frame = furnace.getLevel().getGameTime() / 3;
                    return WORKING_TEXTURES[Math.floorMod(frame, WORKING_TEXTURES.length)];
                }
                return super.getTextureResource(furnace);
            }
        });
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, ElectrolyzerBlockEntity furnace, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                               float partialTick, int light, int overlay) {
                if (furnace.isRunning())
                    getRenderer().reRender(model, pose, buffers, furnace, GLOW, buffers.getBuffer(GLOW),
                            partialTick, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
            }
        });
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack pose) {
        super.rotateBlock(facing, pose);
        // The export is centered on the join between the two cells.
        pose.translate(0.5, 0, 0);
    }
}
