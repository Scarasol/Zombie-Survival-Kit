package com.scarasol.zombiekit.client;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.api.UvLightLayers;
import com.scarasol.zombiekit.network.UvLightPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID, value = Dist.CLIENT)
public final class ClientUvLighting {
    public static void apply(UvLightPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        ChunkPos chunk = packet.chunk();
        if (level != null && level.dimension().location().equals(packet.dimension())
                && level.getChunkSource().hasChunk(chunk.x, chunk.z)) {
            update(level, chunk, packet.sections(), packet.snapshot());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level && level == Minecraft.getInstance().level) {
            update(level, event.getChunk().getPos(), Map.of(), true);
        }
    }

    private static void update(ClientLevel level, ChunkPos chunk, Map<Integer, DataLayer> sections, boolean snapshot) {
        UvLightLayers layers = UvLightLayers.of(level);
        for (int y = level.getMinSection(); y < level.getMaxSection(); y++) {
            if (!snapshot && !sections.containsKey(y)) {
                continue;
            }
            long key = SectionPos.asLong(chunk.x, y, chunk.z);
            DataLayer previous = layers.getUvLayer(key);
            DataLayer next = sections.get(y);
            if (next != null && next.isEmpty()) {
                next = null;
            }
            if (previous != next && (previous == null || next == null
                    || !Arrays.equals(previous.getData(), next.getData()))) {
                layers.setUvLayer(key, next);
                Minecraft.getInstance().levelRenderer.setSectionDirtyWithNeighbors(chunk.x, y, chunk.z);
            }
        }
    }
}
