package com.scarasol.zombiekit.mixin.tacz;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.scarasol.zombiekit.client.shaders.TaczFlashParticles;
import com.scarasol.zombiekit.client.shaders.TaczHeat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.util.List;

@Pseudo
@Mixin(targets = "com.tacz.guns.client.particle.MuzzleParticleManager", remap = false)
public class TaczMuzzleEmitterMixin {
    // The first call creates the shot's flash. Animation emitters use the second call.
    @WrapOperation(method = "spawnAndBind", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lcom/tacz/guns/client/particle/MuzzleParticleManager;createFlashEmitter(Lcom/github/mcmodderanchor/simplebedrockmodel/v1/particle/firstperson/FirstPersonParticleSystem;Lnet/minecraft/world/InteractionHand;Ljava/util/List;Ljava/util/List;Lnet/minecraft/resources/ResourceLocation;FLjava/lang/String;FF)V"))
    private static void zombiekit$markFlash(@Coerce Object system, InteractionHand hand, List<?> bound, List<?> added,
                                            ResourceLocation id, float scale, String locator, float offset, float speed,
                                            Operation<Void> create) {
        int before = added.size();
        create.call(system, hand, bound, added, id, scale, locator, offset, speed);
        if (added.size() > before) TaczFlashParticles.mark(added.get(before), TaczHeat.firstPersonFlashHeat(hand));
    }
}
