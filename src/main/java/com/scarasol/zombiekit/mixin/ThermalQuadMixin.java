package com.scarasol.zombiekit.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarasol.zombiekit.client.shaders.CompiledHeatFaces;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class ThermalQuadMixin {
    @Inject(method = "putQuadData", at = @At("HEAD"))
    private void zombiekit$record(BlockAndTintGetter level, BlockState state, BlockPos pos, VertexConsumer buffer,
                                  PoseStack.Pose pose, BakedQuad quad, float a, float b, float c, float d,
                                  int l0, int l1, int l2, int l3, int overlay, CallbackInfo ci) {
        CompiledHeatFaces.record(state, pos, quad);
    }
}
