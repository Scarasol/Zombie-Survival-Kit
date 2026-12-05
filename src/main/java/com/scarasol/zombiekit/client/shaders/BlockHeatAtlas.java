package com.scarasol.zombiekit.client.shaders;

import com.mojang.blaze3d.platform.NativeImage;
import com.scarasol.zombiekit.api.BlockHeatProvider;
import com.scarasol.zombiekit.init.ZombieKitTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

final class BlockHeatAtlas implements AutoCloseable {
    private static final int TILE_WIDTH = 64;
    private static final int COLUMNS = 64;
    private static final int WIDTH = COLUMNS * TILE_WIDTH;
    private static final int SECTIONS_PER_FRAME = 4;
    private static final long UPDATE_BUDGET_NS = 1_000_000L;
    final ThermalSurfaces surfaces;
    private DynamicTexture texture = new DynamicTexture(WIDTH, 16, true);
    private DynamicTexture directory;
    private final Map<Long, Integer> tiles = new HashMap<>();
    private final Map<Long, java.util.List<BlockPos>> surfacePositions = new HashMap<>();
    private final Set<Long> surfaceUpdates = new java.util.LinkedHashSet<>();
    private final ArrayDeque<Integer> freeTiles = new ArrayDeque<>();
    private final Set<Long> chunks = new HashSet<>();
    private TreeSet<Long> pending = new TreeSet<>();
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final int[] packed = new int[TILE_WIDTH * 16];
    private ClientLevel world;
    private SectionPos center;
    private int radius;
    private int nextTile;
    private boolean directoryDirty;

    BlockHeatAtlas() throws IOException {
        surfaces = new ThermalSurfaces();
    }

    private void updateDirectory(long key, int entry) {
        int grid = radius * 2 + 1;
        int row = (SectionPos.y(key) - world.getMinSection()) * grid + Math.floorMod(SectionPos.z(key), grid);
        directory.getPixels().setPixelRGBA(Math.floorMod(SectionPos.x(key), grid), row, entry);
        directoryDirty = true;
    }

    private void discard(long key) {
        surfacePositions.remove(key);
        surfaceUpdates.remove(key);
        surfaces.remove(key);
        Integer tile = tiles.remove(key);
        if (tile != null) {
            freeTiles.push(tile);
            updateDirectory(key, 0);
        }
        pending.remove(key);
    }

    void changed(ClientLevel level, BlockPos pos) {
        CompiledHeatFaces.invalidate(SectionPos.asLong(pos));
        if (level == world && !level.isOutsideBuildHeight(pos) && chunks.contains(ChunkPos.asLong(pos))) {
            long key = SectionPos.asLong(pos);
            discard(key);
            pending.add(key);
        }
    }

    boolean refresh(ClientLevel level, BlockPos pos) {
        if (level != world || !chunks.contains(ChunkPos.asLong(pos))) return false;
        long section = SectionPos.asLong(pos);
        if (surfacePositions.containsKey(section)) surfaceUpdates.add(section);
        return true;
    }

    void invalidate() {
        // Rebuild both the heat tiles and the surface meshes on the next prepare().
        world = null;
    }

    private void forgetChunk(int x, int z) {
        for (int y = world.getMinSection(); y < world.getMaxSection(); y++) {
            long key = SectionPos.asLong(x, y, z);
            CompiledHeatFaces.invalidate(key);
            discard(key);
        }
    }

    void chunkChanged(ClientLevel level, LevelChunk chunk, boolean loaded) {
        if (level != world || center == null) return;
        ChunkPos pos = chunk.getPos();
        if (chunks.remove(pos.toLong())) forgetChunk(pos.x, pos.z);
        if (loaded && inRange(pos.x, pos.z)) track(chunk);
    }

    private boolean inRange(int x, int z) {
        return Math.abs(x - center.x()) <= radius && Math.abs(z - center.z()) <= radius;
    }

    private void track(LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        chunks.add(pos.toLong());
        for (int y = world.getMinSection(); y < world.getMaxSection(); y++) {
            if (!chunk.getSection(world.getSectionIndexFromSectionY(y)).hasOnlyAir()) {
                pending.add(SectionPos.asLong(pos.x, y, pos.z));
            }
        }
    }

    private void move(ClientLevel level, SectionPos next, int distance) {
        boolean resize = world != level || radius != distance;
        boolean horizontal = resize || center.x() != next.x() || center.z() != next.z();
        if (resize) {
            surfaces.close();
            surfacePositions.clear();
            surfaceUpdates.clear();
            CompiledHeatFaces.clearVisible();
            tiles.clear();
            freeTiles.clear();
            nextTile = 0;
            pending.clear();
            chunks.clear();
            if (directory != null) directory.close();
            int grid = distance * 2 + 1;
            directory = new DynamicTexture(grid, grid * level.getSectionsCount(), true);
            directoryDirty = true;
        }
        world = level;
        radius = distance;
        center = next;
        Comparator<Long> order = Comparator.comparingDouble(key -> {
            int x = SectionPos.x(key) - next.x(), y = SectionPos.y(key) - next.y(), z = SectionPos.z(key) - next.z();
            return x * x + y * y + z * z;
        });
        TreeSet<Long> sorted = new TreeSet<>(order.thenComparingLong(Long::longValue));
        sorted.addAll(pending);
        pending = sorted;
        if (!horizontal) return;
        chunks.removeIf(pos -> {
            int x = ChunkPos.getX(pos), z = ChunkPos.getZ(pos);
            if (inRange(x, z)) return false;
            forgetChunk(x, z);
            return true;
        });
        for (int z = next.z() - radius; z <= next.z() + radius; z++) {
            for (int x = next.x() - radius; x <= next.x() + radius; x++) {
                if (chunks.contains(ChunkPos.asLong(x, z))) continue;
                LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk != null) track(chunk);
            }
        }
    }

    void prepare(ClientLevel level, Vec3 camera, EffectInstance effect) {
        SectionPos next = SectionPos.of(BlockPos.containing(camera));
        int distance = Minecraft.getInstance().options.getEffectiveRenderDistance() + 1;
        if (world != level || !next.equals(center) || radius != distance) move(level, next, distance);
        long start = System.nanoTime();
        for (int i = 0; i < SECTIONS_PER_FRAME && !pending.isEmpty(); i++) {
            long key = pending.pollFirst();
            LevelChunk chunk = level.getChunkSource().getChunk(SectionPos.x(key), SectionPos.z(key), ChunkStatus.FULL, false);
            if (chunk != null) {
                LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(SectionPos.y(key)));
                if (!section.hasOnlyAir()) writeSection(section, key);
            }
            if (System.nanoTime() - start >= UPDATE_BUDGET_NS) break;
        }
        if (directoryDirty) {
            directory.upload();
            directoryDirty = false;
        }
        Iterator<Long> updates = surfaceUpdates.iterator();
        while (updates.hasNext() && System.nanoTime() - start < UPDATE_BUDGET_NS) {
            long key = updates.next();
            updates.remove();
            surfaces.remove(key);
            surfaces.begin();
            for (BlockPos pos : surfacePositions.get(key)) {
                cursor.set(pos);
                BlockState state = world.getBlockState(pos);
                int heat = heatValue(state);
                if (heat > 0) surfaces.add(state, world, pos, heat);
            }
            surfaces.finish(key);
        }
        int grid = radius * 2 + 1;
        effect.safeGetUniform("CameraInSection").set((float) (camera.x - center.minBlockX()),
                (float) (camera.y - center.minBlockY()), (float) (camera.z - center.minBlockZ()));
        effect.safeGetUniform("CenterSlot").set((float) Math.floorMod(center.x(), grid),
                (float) (center.y() - level.getMinSection()), (float) Math.floorMod(center.z(), grid));
    }

    private void writeSection(LevelChunkSection section, long key) {
        SectionPos pos = SectionPos.of(key);
        boolean hot = false;
        surfaces.begin();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                int word = 0;
                for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    cursor.set(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
                    int heat = heatValue(state);
                    if (heat != 0 && surfaces.usesMask(state)) {
                        surfacePositions.computeIfAbsent(key, ignored -> new java.util.ArrayList<>()).add(cursor.immutable());
                        surfaces.add(state, world, cursor, heat);
                        heat = 0;
                    }
                    hot |= heat != 0;
                    word |= heat << ((x & 3) * 8);
                    if ((x & 3) == 3) {
                        packed[y * TILE_WIDTH + z * 4 + x / 4] = word;
                        word = 0;
                    }
                }
            }
        }
        surfaces.finish(key);
        if (!hot) return;
        int tile = freeTiles.isEmpty() ? nextTile++ : freeTiles.pop();
        int left = tile % COLUMNS * TILE_WIDTH, top = tile / COLUMNS * 16;
        if (top >= texture.getPixels().getHeight()) {
            DynamicTexture larger = new DynamicTexture(WIDTH, texture.getPixels().getHeight() * 2, true);
            larger.getPixels().copyFrom(texture.getPixels());
            larger.upload();
            texture.close();
            texture = larger;
        }
        NativeImage pixels = texture.getPixels();
        for (int i = 0; i < packed.length; i++) {
            pixels.setPixelRGBA(left + i % TILE_WIDTH, top + i / TILE_WIDTH, packed[i]);
        }
        texture.bind();
        pixels.upload(0, left, top, left, top, TILE_WIDTH, 16, false, false);
        tiles.put(key, tile);
        updateDirectory(key, tile + 1);
    }

    private int heatValue(BlockState state) {
        if (state.is(ZombieKitTags.THERMAL_BLOCK_BLACKLIST)) return 0;
        Integer configured = BlockHeatRules.get(state);
        if (configured != null) return configured;
        int emission = state.getBlock() instanceof BlockHeatProvider special
                ? special.getBlockHeat(state, world, cursor) : state.getLightEmission(world, cursor);
        return Mth.clamp(emission, 0, 15) * 17;
    }

    int textureId() {
        return texture.getId();
    }

    int directoryId() {
        return directory.getId();
    }

    @Override
    public void close() {
        surfaces.close();
        texture.close();
        if (directory != null) directory.close();
    }
}
