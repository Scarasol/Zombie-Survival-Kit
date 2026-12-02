package com.scarasol.zombiekit.manager;

import com.scarasol.zombiekit.entity.mechanics.UvLampEntity;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class UvLightField {
    static final int MAX_LIGHT = 15;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Map<Long, List<BlockPos>> SOURCE_PATHS = createSourcePaths();

    static Map<Long, DataLayer> build(ServerLevel level, BlockPos origin, int radius) {
        LoadedBlocks blocks = new LoadedBlocks(level, origin, radius + MAX_LIGHT - 1);
        Map<Long, DataLayer> sections = new HashMap<>();
        LongArrayFIFOQueue[] pending = new LongArrayFIFOQueue[MAX_LIGHT + 1];
        for (int light = 2; light <= MAX_LIGHT; light++) {
            pending[light] = new LongArrayFIFOQueue();
        }

        Vec3 center = origin.getCenter();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius),
                origin.offset(radius, radius, radius))) {
            if (origin.distSqr(pos) <= radius * radius && isSource(blocks, origin, center, pos)) {
                raise(sections, pos, MAX_LIGHT);
                pending[MAX_LIGHT].enqueue(pos.asLong());
            }
        }

        // Process brighter cells first so overlapping paths only propagate the strongest value.
        BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos to = new BlockPos.MutableBlockPos();
        for (int light = MAX_LIGHT; light > 1; light--) {
            while (!pending[light].isEmpty()) {
                from.set(pending[light].dequeueLong());
                if (get(sections, from) != light) {
                    continue;
                }
                BlockState source = blocks.getBlockState(from);
                for (Direction direction : DIRECTIONS) {
                    to.setWithOffset(from, direction);
                    if (get(sections, to) >= light - 1) {
                        continue;
                    }
                    BlockState target = blocks.getBlockState(to);
                    int opacity = Math.max(1, target.getLightBlock(blocks, to));
                    int next = light - LightEngine.getLightBlockInto(blocks, source, from, target, to, direction, opacity);
                    if (next > 0 && raise(sections, to, next) && next > 1) {
                        pending[next].enqueue(to.asLong());
                    }
                }
            }
        }
        return sections;
    }

    private static boolean isSource(BlockGetter blocks, BlockPos origin, Vec3 center, BlockPos pos) {
        return blocks.getBlockState(pos).isAir()
                && (pos.equals(origin) || blocks.clip(new ClipContext(center, pos.getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null)).getType() == HitResult.Type.MISS);
    }

    private static Map<Long, List<BlockPos>> createSourcePaths() {
        int radius = UvLampEntity.RANGE;
        Map<Long, List<BlockPos>> paths = new HashMap<>();
        Vec3 center = BlockPos.ZERO.getCenter();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-radius, -radius, -radius),
                new BlockPos(radius, radius, radius))) {
            if (pos.distSqr(BlockPos.ZERO) > radius * radius) {
                continue;
            }
            BlockPos source = pos.immutable();
            Set<BlockPos> path = new HashSet<>();
            path.add(source);
            BlockGetter.traverseBlocks(center, source.getCenter(), path, (visited, block) -> {
                visited.add(block.immutable());
                return null;
            }, visited -> null);
            Set<Long> affected = new HashSet<>();
            for (BlockPos block : path) {
                // Include nearby shape dependencies and voxel boundary ties in the ray traversal.
                for (BlockPos neighbor : BlockPos.betweenClosed(block.offset(-2, -2, -2), block.offset(2, 2, 2))) {
                    affected.add(neighbor.asLong());
                }
            }
            for (long key : affected) {
                paths.computeIfAbsent(key, ignored -> new ArrayList<>()).add(source);
            }
        }
        return paths;
    }

    static Set<Long> update(ServerLevel level, BlockPos origin, Map<Long, DataLayer> sections,
                            Set<BlockPos> changedBlocks) {
        LoadedBlocks blocks = new LoadedBlocks(level, origin, UvLampEntity.RANGE + MAX_LIGHT - 1);
        Map<Long, DataLayer> previous = new HashMap<>(sections);
        Set<Long> changedSections = new HashSet<>();
        Set<BlockPos> affectedSources = new HashSet<>();
        Set<BlockPos> seeds = new HashSet<>();
        for (BlockPos pos : changedBlocks) {
            List<BlockPos> sources = SOURCE_PATHS.get(pos.subtract(origin).asLong());
            if (sources != null) {
                affectedSources.addAll(sources);
            }
            seeds.add(pos);
            for (Direction direction : DIRECTIONS) {
                BlockPos neighbor = pos.relative(direction);
                seeds.add(neighbor);
                for (Direction next : DIRECTIONS) {
                    seeds.add(neighbor.relative(next));
                }
            }
        }

        LongOpenHashSet addedSources = new LongOpenHashSet();
        LongOpenHashSet removedSources = new LongOpenHashSet();
        Vec3 center = origin.getCenter();
        for (BlockPos offset : affectedSources) {
            BlockPos pos = origin.offset(offset);
            boolean wasSource = get(previous, pos) == MAX_LIGHT;
            boolean source = isSource(blocks, origin, center, pos);
            if (wasSource != source) {
                (source ? addedSources : removedSources).add(pos.asLong());
                seeds.add(pos);
            }
        }

        LongArrayFIFOQueue pending = new LongArrayFIFOQueue();
        LongOpenHashSet queued = new LongOpenHashSet();
        LongOpenHashSet relight = new LongOpenHashSet();
        for (BlockPos pos : seeds) {
            enqueue(pending, queued, pos.asLong());
            relight.add(pos.asLong());
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();

        // Remove unsupported brightness first, then restore light from surviving sources and paths.
        while (!pending.isEmpty()) {
            long key = pending.dequeueLong();
            queued.remove(key);
            pos.set(key);
            int old = get(sections, pos);
            if (old == 0 || desiredLight(blocks, sections, previous, addedSources, removedSources, pos, neighbor) >= old) {
                continue;
            }
            set(sections, changedSections, pos, 0);
            relight.add(key);
            for (Direction direction : DIRECTIONS) {
                long adjacent = BlockPos.offset(key, direction);
                enqueue(pending, queued, adjacent);
                relight.add(adjacent);
            }
        }

        for (long key : relight) {
            enqueue(pending, queued, key);
        }
        while (!pending.isEmpty()) {
            long key = pending.dequeueLong();
            queued.remove(key);
            pos.set(key);
            int old = get(sections, pos);
            int next = desiredLight(blocks, sections, previous, addedSources, removedSources, pos, neighbor);
            if (next <= old) {
                continue;
            }
            set(sections, changedSections, pos, next);
            if (next > 1) {
                for (Direction direction : DIRECTIONS) {
                    enqueue(pending, queued, BlockPos.offset(key, direction));
                }
            }
        }

        changedSections.removeIf(key -> {
            DataLayer layer = sections.get(key);
            byte[] data = layer.getData();
            boolean empty = true;
            for (byte value : data) {
                if (value != 0) {
                    empty = false;
                    break;
                }
            }
            if (empty) {
                sections.remove(key);
                return !previous.containsKey(key);
            }
            DataLayer old = previous.get(key);
            if (old != null && Arrays.equals(data, old.getData())) {
                sections.put(key, old);
                return true;
            }
            return false;
        });
        return changedSections;
    }

    private static int desiredLight(LoadedBlocks blocks, Map<Long, DataLayer> sections,
                                    Map<Long, DataLayer> previous, LongOpenHashSet addedSources,
                                    LongOpenHashSet removedSources, BlockPos pos, BlockPos.MutableBlockPos neighbor) {
        long key = pos.asLong();
        if (addedSources.contains(key) || (get(previous, pos) == MAX_LIGHT && !removedSources.contains(key))) {
            return MAX_LIGHT;
        }
        BlockState target = blocks.getBlockState(pos);
        int opacity = Math.max(1, target.getLightBlock(blocks, pos));
        if (opacity >= MAX_LIGHT) {
            return 0;
        }
        int result = 0;
        for (Direction direction : DIRECTIONS) {
            neighbor.setWithOffset(pos, direction);
            int value = get(sections, neighbor);
            if (value - opacity <= result) {
                continue;
            }
            BlockState source = blocks.getBlockState(neighbor);
            int next = value - LightEngine.getLightBlockInto(blocks, source, neighbor, target, pos,
                    direction.getOpposite(), opacity);
            result = Math.max(result, next);
        }
        return result;
    }

    private static void enqueue(LongArrayFIFOQueue pending, LongOpenHashSet queued, long key) {
        if (queued.add(key)) {
            pending.enqueue(key);
        }
    }

    private static void set(Map<Long, DataLayer> sections, Set<Long> changedSections, BlockPos pos, int value) {
        long key = SectionPos.asLong(pos);
        DataLayer layer = sections.get(key);
        // The old DataLayer may still be visible to the light engine or network encoder.
        if (changedSections.add(key)) {
            layer = layer == null ? new DataLayer() : layer.copy();
            sections.put(key, layer);
        }
        layer.set(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, value);
    }

    private static int get(Map<Long, DataLayer> sections, BlockPos pos) {
        DataLayer layer = sections.get(SectionPos.asLong(pos));
        return layer == null ? 0 : layer.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    private static boolean raise(Map<Long, DataLayer> sections, BlockPos pos, int value) {
        DataLayer layer = sections.computeIfAbsent(SectionPos.asLong(pos), ignored -> new DataLayer());
        int x = pos.getX() & 15;
        int y = pos.getY() & 15;
        int z = pos.getZ() & 15;
        if (layer.get(x, y, z) >= value) {
            return false;
        }
        layer.set(x, y, z, value);
        return true;
    }

    private static final class LoadedBlocks implements BlockGetter {
        private final ServerLevel level;
        private final int minChunkX;
        private final int minChunkZ;
        private final LevelChunk[][] chunks;

        private LoadedBlocks(ServerLevel level, BlockPos origin, int reach) {
            this.level = level;
            minChunkX = (origin.getX() - reach) >> 4;
            minChunkZ = (origin.getZ() - reach) >> 4;
            chunks = new LevelChunk[((origin.getX() + reach) >> 4) - minChunkX + 1]
                    [((origin.getZ() + reach) >> 4) - minChunkZ + 1];
            for (int x = 0; x < chunks.length; x++) {
                for (int z = 0; z < chunks[x].length; z++) {
                    chunks[x][z] = level.getChunkSource().getChunkNow(minChunkX + x, minChunkZ + z);
                }
            }
        }

        @Nullable
        private LevelChunk chunk(BlockPos pos) {
            int x = (pos.getX() >> 4) - minChunkX;
            int z = (pos.getZ() >> 4) - minChunkZ;
            return level.isOutsideBuildHeight(pos) || x < 0 || x >= chunks.length || z < 0 || z >= chunks[x].length
                    ? null : chunks[x][z];
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            LevelChunk chunk = chunk(pos);
            return chunk == null ? Blocks.BEDROCK.defaultBlockState() : chunk.getBlockState(pos);
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        @Nullable
        public BlockEntity getBlockEntity(BlockPos pos) {
            LevelChunk chunk = chunk(pos);
            return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }
}
