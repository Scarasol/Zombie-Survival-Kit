package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.shaders.ThermalShader;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientHeatUpdateMixin {
    @Inject(method = "setBlocksDirty", at = @At("TAIL"))
    private void zombiekit$blockHeatChanged(BlockPos pos, BlockState before, BlockState after, CallbackInfo ci) {
        ThermalShader.blockChanged((ClientLevel) (Object) this, pos);
    }
}
