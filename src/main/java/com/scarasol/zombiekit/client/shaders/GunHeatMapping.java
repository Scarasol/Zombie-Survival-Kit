package com.scarasol.zombiekit.client.shaders;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Predicate;

public record GunHeatMapping(Map<String, String> bones) {
    private static final String DIRECTORY = "thermal/guns/";
    private static final GunHeatMapping DEFAULT = new GunHeatMapping(Map.of(
            "muzzle", "flash", "flare", "flash", "muzzle_flash", "flash", "barrel", "barrel"));
    private static Map<ResourceLocation, GunHeatMapping> mappings = Map.of();

    static void reload(ResourceManager manager) {
        HashMap<ResourceLocation, GunHeatMapping> loaded = new HashMap<ResourceLocation, GunHeatMapping>();
        manager.listResources("thermal/guns", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (BufferedReader reader = resource.openAsReader()) {
                JsonObject entries = GsonHelper.getAsJsonObject(GsonHelper.parse(reader), "bones");
                HashMap<String, String> bones = new HashMap<String, String>();
                entries.entrySet().forEach(entry -> {
                    String source = entry.getValue().getAsString();
                    if (!source.equals("barrel") && !source.equals("flash") && !source.equals("cold")
                            && (!source.contains(":") || ResourceLocation.tryParse(source) == null))
                        throw new IllegalArgumentException("Unknown thermal source " + source);
                    bones.put(entry.getKey(), source);
                });
                String path = id.getPath();
                loaded.put(new ResourceLocation(id.getNamespace(), path.substring(DIRECTORY.length(), path.length() - 5)),
                        new GunHeatMapping(Map.copyOf(bones)));
            } catch (Exception ex) {
                LogUtils.getLogger().warn("Invalid gun heat mapping {}", id, ex);
            }
        });
        mappings = Map.copyOf(loaded);
    }

    public static GunHeatMapping get(ResourceLocation gun) {
        return mappings.getOrDefault(gun, DEFAULT);
    }

    public record Signature(Map<String, Float> bones, float whole, float flash, boolean hot) {
        public float heat(String name, float inherited) {
            return name == null ? inherited : bones.getOrDefault(name, inherited);
        }
    }

    public Signature bind(ItemStack stack, LivingEntity holder, ItemDisplayContext context, float barrel, float flash,
                          Predicate<String> hasBone) {
        ThermalRegionProvider provider = holder == null ? null : HeldItemHeat.regions(stack, holder, context);
        Iterable<ThermalRegion> regions = provider == null
                ? List.of(new ThermalRegion(ThermalRegion.BARREL, barrel), new ThermalRegion(ThermalRegion.MUZZLE, flash))
                : provider.getThermalRegions();
        Map<ResourceLocation, Float> values = new HashMap<>();
        regions.forEach(region -> values.put(region.region(), region.heat()));
        float whole = values.getOrDefault(ThermalRegion.WHOLE, 0f);
        if (values.values().stream().noneMatch(value -> value > 0)) return new Signature(Map.of(), 0, 0, false);
        HashMap<String, Float> mapped = new HashMap<String, Float>();
        boolean located = false;
        for (Map.Entry<String, String> entry : bones.entrySet()) {
            float heat = switch (entry.getValue()) {
                case "cold" -> 0;
                case "barrel" -> values.getOrDefault(ThermalRegion.BARREL, whole);
                case "flash" -> values.getOrDefault(ThermalRegion.MUZZLE, whole);
                default -> values.getOrDefault(new ResourceLocation(entry.getValue()), whole);
            };
            mapped.put(entry.getKey(), heat);
            if (hasBone.test(entry.getKey())) located = true;
        }
        if (provider == null && !located) whole = Math.max(barrel, flash);
        return new Signature(mapped, whole, values.getOrDefault(ThermalRegion.MUZZLE, 0f), true);
    }
}
