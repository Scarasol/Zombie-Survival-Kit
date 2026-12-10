package com.scarasol.zombiekit.manager;

import com.scarasol.zombiekit.api.UvLightLayers;
import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import com.scarasol.zombiekit.init.ZombieKitBlocks;
import com.scarasol.zombiekit.network.NetworkHandler;
import com.scarasol.zombiekit.network.UvLightPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UvLampManager {
    private static final int REACH = UvLampEntity.RANGE + UvLightField.MAX_LIGHT - 1;

    private final Level level;
    private final Map<Integer, Lamp> lamps = new HashMap<>();
    private final Map<Long, Set<Lamp>> nearbyLamps = new ConcurrentHashMap<>();
    private final Set<Lamp> dirtyLamps = new HashSet<>();
    private final Set<Long> dirtySections = new HashSet<>();
    private final Set<ChunkPos> legacyChunks = new HashSet<>();

    public UvLampManager(Level level) {
        this.level = level;
    }

    public void update(UvLampEntity entity) {
        if (!entity.isAlive() || !entity.isLightswitch()) {
            remove(entity);
            return;
        }
        int id = entity.getId();
        BlockPos origin = entity.getOnPos().above();
        Lamp previous = lamps.get(id);
        if (previous != null && previous.origin.equals(origin)) {
            return;
        }
        if (previous != null) {
            remove(id);
        }
        Lamp lamp = new Lamp(origin);
        lamps.put(id, lamp);
        index(lamp, true);
        if (!level.isClientSide()) {
            dirtyLamps.add(lamp);
        }
    }

    public void remove(UvLampEntity entity) {
        remove(entity.getId());
    }

    public int getEffectiveInfection(BlockPos pos, int infection) {
        Set<Lamp> nearby = nearbyLamps.get(ChunkPos.asLong(pos));
        if (nearby == null || infection <= 0) {
            return infection;
        }
        int result = infection;
        for (Lamp lamp : nearby) {
            result = Math.min(result, reduceInfection(pos, lamp.origin, infection));
            if (result == 0) {
                break;
            }
        }
        return result;
    }

    private static int reduceInfection(BlockPos pos, BlockPos origin, int infection) {
        double distanceSqr = origin.distSqr(pos);
        int inner = UvLampEntity.RANGE;
        int outer = UvLampEntity.REPEL_RANGE;
        if (distanceSqr <= inner * inner) {
            return 0;
        }
        if (distanceSqr >= outer * outer) {
            return infection;
        }
        return (int) Math.round(infection * (Math.sqrt(distanceSqr) - inner) / (outer - inner));
    }

    public void blockChanged(BlockPos pos) {
        Set<Lamp> nearby = nearbyLamps.get(ChunkPos.asLong(pos));
        if (nearby == null) {
            return;
        }
        for (Lamp lamp : nearby) {
            if (Math.abs(pos.getX() - lamp.origin.getX()) <= REACH
                    && Math.abs(pos.getY() - lamp.origin.getY()) <= REACH
                    && Math.abs(pos.getZ() - lamp.origin.getZ()) <= REACH) {
                dirtyLamps.add(lamp);
                lamp.changedBlocks.add(pos.immutable());
            }
        }
    }

    public void chunkLoaded(ChunkPos pos, boolean newChunk) {
        if (!newChunk) {
            legacyChunks.add(pos);
        }
        chunkChanged(pos);
    }

    public void chunkUnloaded(ChunkPos pos) {
        legacyChunks.remove(pos);
        chunkChanged(pos);
    }

    public void syncChunk(ServerPlayer player, ChunkPos pos) {
        UvLightPacket packet = snapshot(pos);
        if (!packet.sections().isEmpty()) {
            NetworkHandler.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    private void remove(int id) {
        Lamp lamp = lamps.remove(id);
        if (lamp != null) {
            index(lamp, false);
            dirtyLamps.remove(lamp);
            dirtySections.addAll(lamp.sections.keySet());
        }
    }

    private void index(Lamp lamp, boolean add) {
        for (int x = (lamp.origin.getX() - REACH) >> 4; x <= (lamp.origin.getX() + REACH) >> 4; x++) {
            for (int z = (lamp.origin.getZ() - REACH) >> 4; z <= (lamp.origin.getZ() + REACH) >> 4; z++) {
                long key = ChunkPos.asLong(x, z);
                if (add) {
                    nearbyLamps.computeIfAbsent(key, ignored -> ConcurrentHashMap.newKeySet()).add(lamp);
                } else {
                    Set<Lamp> nearby = nearbyLamps.get(key);
                    nearby.remove(lamp);
                    if (nearby.isEmpty()) {
                        nearbyLamps.remove(key);
                    }
                }
            }
        }
    }

    private void chunkChanged(ChunkPos pos) {
        Set<Lamp> nearby = nearbyLamps.get(pos.toLong());
        if (nearby != null) {
            for (Lamp lamp : nearby) {
                lamp.rebuild = true;
                dirtyLamps.add(lamp);
            }
        }
    }

    public void tick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        clearLegacyBlocks(serverLevel);
        for (Lamp lamp : dirtyLamps) {
            if (lamp.rebuild) {
                dirtySections.addAll(lamp.sections.keySet());
                lamp.sections = UvLightField.build(serverLevel, lamp.origin, UvLampEntity.RANGE);
                dirtySections.addAll(lamp.sections.keySet());
                lamp.rebuild = false;
            } else {
                dirtySections.addAll(UvLightField.update(serverLevel, lamp.origin, lamp.sections, lamp.changedBlocks));
            }
            lamp.changedBlocks.clear();
        }
        dirtyLamps.clear();
        if (dirtySections.isEmpty()) {
            return;
        }

        UvLightLayers layers = UvLightLayers.of(level);
        Map<ChunkPos, Map<Integer, DataLayer>> changedChunks = new HashMap<>();
        for (long key : dirtySections) {
            SectionPos section = SectionPos.of(key);
            ChunkPos chunk = section.chunk();
            DataLayer merged = null;
            boolean copied = false;
            Set<Lamp> nearby = nearbyLamps.get(chunk.toLong());
            if (nearby != null) {
                for (Lamp lamp : nearby) {
                    DataLayer contribution = lamp.sections.get(key);
                    if (contribution != null) {
                        if (merged == null) {
                            merged = contribution;
                        } else {
                            if (!copied) {
                                merged = merged.copy();
                                copied = true;
                            }
                            UvLightLayers.merge(merged, contribution);
                        }
                    }
                }
            }
            DataLayer previous = layers.getUvLayer(key);
            if (merged != previous && (merged == null || previous == null
                    || !Arrays.equals(merged.getData(), previous.getData()))) {
                layers.setUvLayer(key, merged);
                changedChunks.computeIfAbsent(chunk, ignored -> new HashMap<>())
                        .put(section.y(), merged == null ? new DataLayer() : merged);
            }
        }
        dirtySections.clear();

        for (Map.Entry<ChunkPos, Map<Integer, DataLayer>> entry : changedChunks.entrySet()) {
            ChunkPos chunk = entry.getKey();
            List<ServerPlayer> players = serverLevel.getChunkSource().chunkMap.getPlayers(chunk, false);
            if (!players.isEmpty()) {
                UvLightPacket packet = new UvLightPacket(level.dimension().location(), chunk, false, entry.getValue());
                for (ServerPlayer player : players) {
                    NetworkHandler.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), packet);
                }
            }
        }
    }

    private void clearLegacyBlocks(ServerLevel serverLevel) {
        if (legacyChunks.isEmpty()) {
            return;
        }
        List<ChunkPos> pending = legacyChunks.stream().limit(8).toList();
        legacyChunks.removeAll(pending);
        for (ChunkPos pos : pending) {
            LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) {
                continue;
            }
            List<BlockPos> legacy = new ArrayList<>();
            chunk.findBlocks(state -> state.is(ZombieKitBlocks.SPREAD_LIGHT.get()),
                    (block, state) -> legacy.add(block.immutable()));
            for (BlockPos block : legacy) {
                level.removeBlock(block, false);
            }
        }
    }

    private UvLightPacket snapshot(ChunkPos chunk) {
        UvLightLayers layers = UvLightLayers.of(level);
        Map<Integer, DataLayer> sections = new HashMap<>();
        for (int y = level.getMinSection(); y < level.getMaxSection(); y++) {
            DataLayer layer = layers.getUvLayer(SectionPos.asLong(chunk.x, y, chunk.z));
            if (layer != null) {
                sections.put(y, layer);
            }
        }
        return new UvLightPacket(level.dimension().location(), chunk, true, sections);
    }

    private static final class Lamp {
        private final BlockPos origin;
        private final Set<BlockPos> changedBlocks = new HashSet<>();
        private boolean rebuild = true;
        private Map<Long, DataLayer> sections = Map.of();

        private Lamp(BlockPos origin) {
            this.origin = origin;
        }
    }
}
