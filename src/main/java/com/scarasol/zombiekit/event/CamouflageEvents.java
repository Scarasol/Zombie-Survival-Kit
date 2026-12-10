package com.scarasol.zombiekit.event;

import com.scarasol.sona.util.CamouflageScore;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.item.armor.CamouflageProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

public class CamouflageEvents {
    private static final Map<ServerPlayer, CachedProfile> PROFILES = new WeakHashMap<>();
    public static void register() {
        CamouflageScore.register(new ResourceLocation(ZombieKitMod.MODID, "equipment"),
                entity -> entity instanceof ServerPlayer player ? profile(player).score() : 0);
        CamouflageScore.registerForMob(new ResourceLocation(ZombieKitMod.MODID, "undead_equipment"),
                (mob, entity) -> entity instanceof ServerPlayer player ? profile(player).scoreFor(mob) : 0);
    }

    private static CamouflageProfile profile(ServerPlayer player) {
        CachedProfile cached = PROFILES.get(player);
        if (cached == null || cached.tick != player.tickCount || cached.level != player.level()) {
            cached = new CachedProfile(player.level(), player.tickCount, CamouflageProfile.read(player));
            PROFILES.put(player, cached);
        }
        return cached.profile;
    }

    private record CachedProfile(Level level, int tick, CamouflageProfile profile) {}
}
