package com.scarasol.zombiekit.mixin;

import com.scarasol.zombiekit.client.particle.ThermalParticle;
import com.scarasol.zombiekit.init.ZombieKitTags;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Particle.class)
public class ThermalParticleMixin implements ThermalParticle {
    @Unique private Holder<ParticleType<?>> zombiekit$thermalType;

    @Override
    public void zombiekit$setThermalType(ParticleType<?> type) {
        zombiekit$thermalType = BuiltInRegistries.PARTICLE_TYPE.wrapAsHolder(type);
    }

    @Override
    public boolean zombiekit$blocksThermalVision() {
        return zombiekit$thermalType != null && zombiekit$thermalType.is(ZombieKitTags.BLOCKS_THERMAL_VISION);
    }
}
