package com.scarasol.zombiekit.client.shaders;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.api.BlockSurfaceHeatProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ThermalSurfaces implements AutoCloseable {
    private final Set<Block> maskedBlocks = new HashSet<>();
    private final Set<ResourceLocation> emittingSprites = new HashSet<>();
    private final Set<TextureAtlasSprite> animatedMasks = new HashSet<>();
    private static final Direction[] DIRECTIONS = Direction.values();
    private final Map<TextureAtlasSprite, TextureAtlasSprite> masks = new IdentityHashMap<>();
    private final Map<Long, VertexBuffer> sections = new HashMap<>();
    private final BufferBuilder builder = new BufferBuilder(4096);
    private final RandomSource random = RandomSource.create();

    ThermalSurfaces() throws IOException {
        ResourceLocation id = new ResourceLocation(ZombieKitMod.MODID, "thermal/surface_blocks.json");
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(id)) {
            JsonObject rules = GsonHelper.parse(reader);
            for (JsonElement entry : GsonHelper.getAsJsonArray(rules, "values")) {
                BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(entry.getAsString())).ifPresent(maskedBlocks::add);
            }
            if (rules.has("emitting_sprites")) {
                for (JsonElement entry : GsonHelper.getAsJsonArray(rules, "emitting_sprites")) {
                    emittingSprites.add(new ResourceLocation(entry.getAsString()));
                }
            }
        }
        CompiledHeatFaces.reset(maskedBlocks);
    }

    boolean usesMask(BlockState state) {
        return state.getBlock() instanceof BlockSurfaceHeatProvider || hasSpriteMasks(state.getBlock());
    }

    boolean hasSpriteMasks(Block block) {
        return maskedBlocks.contains(block);
    }

    void remove(long section) {
        VertexBuffer previous = sections.remove(section);
        if (previous != null) {
            previous.close();
        }
    }

    void begin() {
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    void add(BlockState state, ClientLevel world, BlockPos pos, int heat) {
        List<BakedQuad> faces = CompiledHeatFaces.get(state, pos);
        if (faces != null) {
            addFaces(faces, state, world, pos, heat, state.getOffset(world, pos));
            return;
        }
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        ModelData initial = world.getModelDataManager().getAt(pos);
        ModelData data = model.getModelData(world, pos, state, initial == null ? ModelData.EMPTY : initial);
        Vec3 offset = state.getOffset(world, pos);
        long seed = state.getSeed(pos);
        for (int face = 0; face <= DIRECTIONS.length; face++) {
            Direction side = face == DIRECTIONS.length ? null : DIRECTIONS[face];
            random.setSeed(seed);
            addFaces(model.getQuads(state, side, random, data, null), state, world, pos, heat, offset);
        }
    }

    private void addFaces(java.util.List<BakedQuad> faces, BlockState state, ClientLevel world, BlockPos pos, int heat, Vec3 offset) {
        BlockSurfaceHeatProvider provider = state.getBlock() instanceof BlockSurfaceHeatProvider custom ? custom : null;
        for (BakedQuad quad : faces) {
                TextureAtlasSprite original = quad.getSprite();
                TextureAtlasSprite mask;
                int quadHeat = heat;
                if (provider != null) {
                    quadHeat = 17 * Mth.clamp(provider.getSurfaceHeat(state, world, pos, quad.getDirection(),
                            original.contents().name(), heat / 17), 0, 15);
                    if (quadHeat == 0) continue;
                    mask = original;
                } else {
                    mask = masks.computeIfAbsent(original, this::getMask);
                }
                if (mask.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                    continue;
                }
                int[] vertices = quad.getVertices();
                int stride = vertices.length / 4;
                for (int i = 0; i < vertices.length; i += stride) {
                    float u = Float.intBitsToFloat(vertices[i + 4]);
                    float v = Float.intBitsToFloat(vertices[i + 5]);
                    if (mask != original) {
                        u = mask.getU(original.getUOffset(u));
                        v = mask.getV(original.getVOffset(v));
                    }
                    builder.vertex((pos.getX() & 15) + offset.x + Float.intBitsToFloat(vertices[i]),
                                    (pos.getY() & 15) + offset.y + Float.intBitsToFloat(vertices[i + 1]),
                                    (pos.getZ() & 15) + offset.z + Float.intBitsToFloat(vertices[i + 2]))
                            .uv(u, v).color(quadHeat, mask == original ? 255 : 0, provider != null ? 255 : 0, 255).endVertex();
                }
        }
    }

    private TextureAtlasSprite getMask(TextureAtlasSprite original) {
        ResourceLocation id = original.contents().name();
        if (emittingSprites.contains(id)) {
            return original;
        }
        ResourceLocation mask = new ResourceLocation(ZombieKitMod.MODID,
                "block/thermal/" + id.getNamespace() + "/" + id.getPath());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(mask);
        if (ModList.get().isLoaded("embeddium") && EmbeddiumAnimations.isTracked(sprite)) {
            animatedMasks.add(sprite);
        }
        return sprite;
    }

    TextureAtlasSprite itemMask(TextureAtlasSprite original) {
        return masks.computeIfAbsent(original, this::getMask);
    }

    private static final class EmbeddiumAnimations {
        static boolean isTracked(TextureAtlasSprite sprite) {
            return sprite.contents() instanceof me.jellysquid.mods.sodium.client.render.texture.SpriteContentsExtended tracked
                    && tracked.sodium$hasAnimation();
        }

        static void markActive(TextureAtlasSprite sprite) {
            me.jellysquid.mods.sodium.client.render.texture.SpriteUtil.markSpriteActive(sprite);
        }
    }

    void finish(long section) {
        BufferBuilder.RenderedBuffer mesh = builder.endOrDiscardIfEmpty();
        if (mesh != null) {
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(mesh);
            VertexBuffer.unbind();
            sections.put(section, buffer);
        }
    }

    void draw(Vec3 camera, Matrix4f view, Matrix4f projection, Frustum frustum, int worldDepth) {
        if (sections.isEmpty()) {
            return;
        }
        // Section VBOs reuse baked UVs, bypassing Embeddium's sprite visibility tracking.
        for (TextureAtlasSprite sprite : animatedMasks) {
            EmbeddiumAnimations.markActive(sprite);
        }
        int previousSampler = RenderSystem.getShaderTexture(1);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.setShaderTexture(1, worldDepth);
        try {
            Matrix4f transform = new Matrix4f();
            for (Map.Entry<Long, VertexBuffer> entry : sections.entrySet()) {
                SectionPos section = SectionPos.of(entry.getKey());
                int x = section.minBlockX(), y = section.minBlockY(), z = section.minBlockZ();
                if (frustum.isVisible(new AABB(x - 1, y - 1, z - 1, x + 17, y + 17, z + 17))) {
                    transform.set(view).translate((float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z));
                    entry.getValue().bind();
                    entry.getValue().drawWithShader(transform, projection, ThermalShader.surfaceShader);
                }
            }
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShaderTexture(1, previousSampler);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
    }

    @Override
    public void close() {
        sections.values().forEach(VertexBuffer::close);
        sections.clear();
    }
}
