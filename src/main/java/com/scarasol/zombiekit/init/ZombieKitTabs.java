package com.scarasol.zombiekit.init;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.item.Battery;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class ZombieKitTabs {

    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ZombieKitMod.MODID);

    public static RegistryObject<CreativeModeTab> ZOMBIEKIT_MISC = REGISTRY.register("zombiekit_misc",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.zombiekit_misc"))
                    .icon(() -> new ItemStack(ZombieKitItems.PLASTICS.get()))
                    .displayItems((features, output) -> {
                        AtomicBoolean flag = new AtomicBoolean(false);
                        ZombieKitItems.REGISTRY.getEntries().forEach(item -> {
                            if (item.get() == ZombieKitItems.DESERT_CAMOUFLAGE_DYE.get())
                                flag.set(true);
                            if (item.get() == ZombieKitItems.SCARASOL.get())
                                flag.set(false);
                            if (flag.get())
                                output.accept(item.get());
                        });
                    }).build());

    public static RegistryObject<CreativeModeTab> TAB_ZOMBIEKIT_COMBAT = REGISTRY.register("zombiekit_combat",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.zombiekit_combat"))
                    .icon(() -> new ItemStack(ZombieKitItems.MOLOTOV_COCKTAIL.get()))
                    .displayItems((features, output) -> {
                        AtomicBoolean flag = new AtomicBoolean(true);
                        ZombieKitItems.REGISTRY.getEntries().forEach(item -> {
                            if (item.get() == ZombieKitItems.PRIMARY_LIGHT_WEIGHTED_GRIP.get())
                                flag.set(false);
                            if (flag.get() && !(item.get() instanceof ArmorAttachment))
                                output.accept(item.get());
                        });
                    }).build());

    public static RegistryObject<CreativeModeTab> TAB_ZOMBIEKIT_TOOL = REGISTRY.register("zombiekit_tool",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.zombiekit_tool"))
                    .icon(() -> new ItemStack(ZombieKitItems.MIRACLE.get()))
                    .displayItems((features, output) -> {
                        AtomicBoolean flag = new AtomicBoolean(false);
                        ZombieKitItems.REGISTRY.getEntries().forEach(item -> {
                            if (item.get() == ZombieKitItems.BANDAGE.get())
                                flag.set(true);
                            if (item.get() == ZombieKitItems.DESERT_CAMOUFLAGE_DYE.get())
                                flag.set(false);
                            if (flag.get()) {
                                if (item.get() == ZombieKitItems.BATTERY.get()) {
                                    ItemStack battery = new ItemStack(item.get());
                                    Battery.setEnergy(battery, CommonConfig.BATTERY_CAPACITY.get());
                                    output.accept(battery);
                                } else
                                    output.accept(item.get());
                            }
                        });
                    }).build());

    public static RegistryObject<CreativeModeTab> TAB_ZOMBIEKIT_PARTS = REGISTRY.register("zombiekit_parts",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.zombiekit_parts"))
                    .icon(() -> new ItemStack(ZombieKitItems.PRIMARY_LIGHT_WEIGHTED_GRIP.get()))
                    .displayItems((features, output) -> {
                        List.of(
                                ZombieKitItems.PRIMARY_LIGHT_WEIGHTED_GRIP, ZombieKitItems.IMPROVED_LIGHT_WEIGHTED_GRIP, ZombieKitItems.ADVANCED_LIGHT_WEIGHTED_GRIP,
                                ZombieKitItems.PRIMARY_HEAVY_WEIGHTED_GRIP, ZombieKitItems.IMPROVED_HEAVY_WEIGHTED_GRIP, ZombieKitItems.ADVANCED_HEAVY_WEIGHTED_GRIP,
                                ZombieKitItems.PRIMARY_EXTEND_WEIGHTED_GRIP, ZombieKitItems.IMPROVED_EXTEND_WEIGHTED_GRIP, ZombieKitItems.ADVANCED_EXTEND_WEIGHTED_GRIP,

                                ZombieKitItems.PRIMARY_BURNING_CHARGING_PARTS, ZombieKitItems.IMPROVED_BURNING_CHARGING_PARTS, ZombieKitItems.ADVANCED_BURNING_CHARGING_PARTS,
                                ZombieKitItems.PRIMARY_FREEZING_CHARGING_PARTS, ZombieKitItems.IMPROVED_FREEZING_CHARGING_PARTS, ZombieKitItems.ADVANCED_FREEZING_CHARGING_PARTS,
                                ZombieKitItems.PRIMARY_ELECTRIC_CHARGING_PARTS, ZombieKitItems.IMPROVED_ELECTRIC_CHARGING_PARTS, ZombieKitItems.ADVANCED_ELECTRIC_CHARGING_PARTS,

                                ZombieKitItems.PRIMARY_BURNING_BATTLE_PARTS, ZombieKitItems.IMPROVED_BURNING_BATTLE_PARTS, ZombieKitItems.ADVANCED_BURNING_BATTLE_PARTS,
                                ZombieKitItems.PRIMARY_FREEZING_BATTLE_PARTS, ZombieKitItems.IMPROVED_FREEZING_BATTLE_PARTS, ZombieKitItems.ADVANCED_FREEZING_BATTLE_PARTS,
                                ZombieKitItems.PRIMARY_ELECTRIC_BATTLE_PARTS, ZombieKitItems.IMPROVED_ELECTRIC_BATTLE_PARTS, ZombieKitItems.ADVANCED_ELECTRIC_BATTLE_PARTS,

                                ZombieKitItems.MAGAZINE_TORSO_GUARD, ZombieKitItems.MAGAZINE_UPPER_GUARD, ZombieKitItems.MAGAZINE_LOWER_GUARD,
                                ZombieKitItems.LEATHER_TORSO_GUARD, ZombieKitItems.LEATHER_UPPER_GUARD, ZombieKitItems.LEATHER_LOWER_GUARD,
                                ZombieKitItems.SPORTS_FACEGUARD, ZombieKitItems.SPORTS_TORSO_GUARD, ZombieKitItems.SPORTS_UPPER_GUARD, ZombieKitItems.SPORTS_LOWER_GUARD,
                                ZombieKitItems.RIOT_VISOR, ZombieKitItems.RIOT_SUIT_TORSO_GUARD, ZombieKitItems.RIOT_ARM_GUARD, ZombieKitItems.RIOT_LEG_GUARD,

                                ZombieKitItems.CORRECTIONS_STAB_VEST, ZombieKitItems.PLATE_CARRIER,
                                ZombieKitItems.PAPER_MACHE_PLATE, ZombieKitItems.WOVEN_BAMBOO_PLATE, ZombieKitItems.SHEET_IRON_PLATE,
                                ZombieKitItems.SPECIAL_STEEL_PLATE, ZombieKitItems.CERAMIC_COMPOSITE_PLATE,
                                ZombieKitItems.HELMET_FLASHLIGHT, ZombieKitItems.NIGHT_OPTIC, ZombieKitItems.THERMAL_OPTIC,
                                ZombieKitItems.HALF_RESPIRATOR, ZombieKitItems.GHILLIE_CAPE
                        ).forEach(item -> output.accept(item.get()));
                    }).build());

}
