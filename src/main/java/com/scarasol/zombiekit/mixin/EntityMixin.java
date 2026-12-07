package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.shaders.ThermalShader;
import com.scarasol.zombiekit.item.weapon.parts.ElectricDischarge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow public abstract Level level();

    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void onElectricInteraction(ServerLevel level, LightningBolt lightning, CallbackInfo ci) {
        if (lightning.getPersistentData().getBoolean(ElectricDischarge.LIGHTNING_INTERACTION))
            ci.cancel();
    }

    @Inject(method = "isInvisible", at = @At("HEAD"), cancellable = true)
    private void zombiekit$thermalVisible(CallbackInfoReturnable<Boolean> cir) {
        if (level().isClientSide() && ThermalShader.isRenderingEntities()) {
            cir.setReturnValue(false);
        }
    }
}
