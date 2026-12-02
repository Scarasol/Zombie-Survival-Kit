package com.scarasol.zombiekit.client.shaders;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.Map;

final class BlockHeatRules {
    private static Map<BlockState, Integer> values = Map.of();

    static void reload(ResourceManager manager) {
        Map<BlockState, Integer> next = new HashMap<>();
        String directory = "thermal/blocks";
        manager.listResources(directory, id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            String path = id.getPath();
            var blockId = new ResourceLocation(id.getNamespace(), path.substring(directory.length() + 1, path.length() - 5));
            Block block = BuiltInRegistries.BLOCK.getOptional(blockId).orElse(null);
            if (block == null) return;
            try (var reader = resource.openAsReader()) {
                var rules = GsonHelper.getAsJsonArray(GsonHelper.parse(reader), "states");
                Map<BlockState, Integer> parsed = new HashMap<>();
                for (JsonElement element : rules) {
                    var rule = element.getAsJsonObject();
                    float heat = GsonHelper.getAsFloat(rule, "heat");
                    if (!(heat >= 0 && heat <= 1)) throw new IllegalArgumentException("Invalid heat " + heat);
                    var states = new java.util.ArrayList<>(block.getStateDefinition().getPossibleStates());
                    if (rule.has("when")) rule.getAsJsonObject("when").entrySet().forEach(condition -> {
                        var property = block.getStateDefinition().getProperty(condition.getKey());
                        if (property == null) throw new IllegalArgumentException(condition.getKey());
                        var value = property.getValue(condition.getValue().getAsString()).orElseThrow();
                        states.removeIf(state -> !state.getValue(property).equals(value));
                    });
                    for (BlockState state : states) parsed.put(state, Math.round(heat * 255));
                }
                next.putAll(parsed);
            } catch (Exception ex) {
                LogUtils.getLogger().warn("Invalid block heat declaration {}", id, ex);
            }
        });
        values = Map.copyOf(next);
    }

    static Integer get(BlockState state) {
        return values.get(state);
    }
}
