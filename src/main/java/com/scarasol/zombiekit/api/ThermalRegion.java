package com.scarasol.zombiekit.api;

import com.scarasol.zombiekit.ZombieKitMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public record ThermalRegion(ResourceLocation region, float heat) {
    public static final ResourceLocation WHOLE = id("whole");
    public static final ResourceLocation BARREL = id("barrel");
    public static final ResourceLocation MUZZLE = id("fire");

    public ThermalRegion {
        java.util.Objects.requireNonNull(region);
        heat = Float.isFinite(heat) ? Mth.clamp(heat, 0, 1) : 0;
    }

    public static ResourceLocation id(String name) {
        return new ResourceLocation(ZombieKitMod.MODID, name);
    }

    public static float heatFor(Iterable<ThermalRegion> regions, ResourceLocation part) {
        float whole = 0;
        for (ThermalRegion region : regions) {
            if (region.region.equals(part)) return region.heat;
            if (region.region.equals(WHOLE)) whole = region.heat;
        }
        return whole;
    }
}
