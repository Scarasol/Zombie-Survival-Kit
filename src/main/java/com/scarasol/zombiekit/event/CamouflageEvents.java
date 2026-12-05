package com.scarasol.zombiekit.event;

import com.scarasol.sona.util.CamouflageScore;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.init.ZombieKitTags;
import com.scarasol.zombiekit.item.armor.CamouflageProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber
public class CamouflageEvents {
    private static final Map<ServerPlayer, CachedProfile> PROFILES = new WeakHashMap<>();
    public static void register() {
        CamouflageScore.register(new ResourceLocation(ZombieKitMod.MODID, "equipment"),
                entity -> entity instanceof ServerPlayer player ? profile(player).score() : 0);
        CamouflageScore.registerAcquisitionFilter(new ResourceLocation(ZombieKitMod.MODID, "smeared_cape"),
                (mob, target) -> !(target instanceof ServerPlayer player) || !ignoresByScent(mob, player));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void acquireTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getNewTarget() instanceof ServerPlayer player
                && ignoresByScent(mob, player)) event.setCanceled(true);
    }

    private static boolean ignoresByScent(Mob mob, ServerPlayer player) {
        return (mob.getMobType() == MobType.UNDEAD || mob.getType().is(ZombieKitTags.UNDEAD))
                && profile(player).smearedCape() && !(mob.getLastHurtByMob() == player
                && mob.tickCount - mob.getLastHurtByMobTimestamp() <= 100);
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
