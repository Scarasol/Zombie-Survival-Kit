package com.scarasol.zombiekit.client.shaders;

import com.scarasol.zombiekit.api.BlockSurfaceHeatProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public final class CompiledHeatFaces {
    private record Faces(BlockState state, List<BakedQuad> quads) {}
    private record Batch(long epoch, Map<Long, Faces> blocks) {}
    private static final AtomicLong epoch = new AtomicLong();
    private static volatile Set<Block> masked = Set.of();
    private static final ThreadLocal<Batch> compiling = new ThreadLocal<>();
    private static final Map<Object, Batch> builds = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Long, Batch> visible = new HashMap<>();
    static int reused;

    static void reset(Set<Block> blocks) {
        masked = Set.copyOf(blocks);
        epoch.incrementAndGet();
        visible.clear();
        builds.clear();
    }

    static void invalidate(long section) {
        epoch.incrementAndGet();
        visible.remove(section);
    }

    static void clearVisible() {
        epoch.incrementAndGet();
        visible.clear();
    }

    public static void begin() {
        if (!masked.isEmpty()) compiling.set(new Batch(epoch.get(), new HashMap<>()));
    }

    public static void record(BlockState state, BlockPos pos, BakedQuad quad) {
        if (!masked.contains(state.getBlock()) && !(state.getBlock() instanceof BlockSurfaceHeatProvider)) return;
        Batch batch = compiling.get();
        if (batch != null)
            batch.blocks.computeIfAbsent(pos.asLong(), key -> new Faces(state, new ArrayList<>())).quads.add(quad);
    }

    public static void record(BlockState state, BlockPos pos, List<BakedQuad> quads) {
        if (quads.isEmpty() || (!masked.contains(state.getBlock()) && !(state.getBlock() instanceof BlockSurfaceHeatProvider))) return;
        Batch batch = compiling.get();
        if (batch != null) batch.blocks.computeIfAbsent(pos.asLong(), key -> new Faces(state, new ArrayList<>())).quads.addAll(quads);
    }

    public static void bind(Object compiled) {
        Batch batch = compiling.get();
        if (compiled != null && batch != null && !batch.blocks.isEmpty()) builds.put(compiled, batch);
    }

    public static void end() {
        compiling.remove();
    }

    public static void published(ChunkRenderDispatcher.RenderChunk chunk) {
        ChunkRenderDispatcher.CompiledChunk compiled = chunk.getCompiledChunk();
        BlockPos origin = chunk.getOrigin().immutable();
        Minecraft.getInstance().execute(() -> {
            if (chunk.getCompiledChunk() == compiled && chunk.getOrigin().equals(origin)) published(compiled, origin);
        });
    }

    public static void published(Object compiled, BlockPos origin) {
        Batch batch = builds.remove(compiled);
        long section = SectionPos.asLong(origin);
        if (batch == null || epoch.get() != batch.epoch) {
            if (visible.remove(section) != null) ThermalShader.refreshCompiledSection(origin);
        } else if (ThermalShader.refreshCompiledSection(origin)) {
            visible.put(section, batch);
        }
    }

    static List<BakedQuad> get(BlockState state, BlockPos pos) {
        Batch batch = visible.get(SectionPos.asLong(pos));
        Faces faces = batch == null ? null : batch.blocks.get(pos.asLong());
        if (faces == null || faces.state != state) return null;
        reused++;
        return faces.quads;
    }
}
