package com.scarasol.zombiekit.client.particle;

import net.minecraft.core.particles.ParticleType;

public interface ThermalParticle {
    void zombiekit$setThermalType(ParticleType<?> type);

    boolean zombiekit$blocksThermalVision();
}
