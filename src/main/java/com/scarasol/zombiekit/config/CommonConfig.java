package com.scarasol.zombiekit.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class CommonConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<Double> BASEBALL_BAT_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> STUDDED_BASEBALL_BAT_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_BASEBALL_BAT_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> BASEBALL_BAT_SPEED;

    public static final ForgeConfigSpec.ConfigValue<Double> CHAINSAW_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> CHAINSAW_POWER;
    public static final ForgeConfigSpec.ConfigValue<Integer> BATTERY_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> BATTERY_TRANSFER;
    public static final ForgeConfigSpec.ConfigValue<Integer> DEVICE_TRANSFER;
    public static final ForgeConfigSpec.ConfigValue<Integer> CHARGER_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> RADAR_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> RADIO_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> LAMP_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> VACUUM_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> VACUUM_POWER;
    public static final ForgeConfigSpec.ConfigValue<Integer> ELECTROLYSIS_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> ELECTROLYSIS_RECEIVE_RATE;
    public static final ForgeConfigSpec.ConfigValue<Integer> ELECTROLYSIS_POWER;
    public static final ForgeConfigSpec.ConfigValue<Integer> RADIO_POWER;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_RATE;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_CAPACITY;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_OUTPUT;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_RANGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_REFRESH_INTERVAL;
    public static final ForgeConfigSpec.ConfigValue<Integer> GENERATOR_ALCOHOL_BURN_TIME;


    public static final ForgeConfigSpec.ConfigValue<Double> CROWBAR_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_CROWBAR_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> CROWBAR_SPEED;

    public static final ForgeConfigSpec.ConfigValue<Double> FIRE_AXE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_FIRE_AXE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> FIRE_AXE_SPEED;

    public static final ForgeConfigSpec.ConfigValue<Double> KNIFE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_KNIFE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> TRIANGULAR_THORN_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> KNIFE_SPEED;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_KNIFE_SPEED;
    public static final ForgeConfigSpec.ConfigValue<Double> ASSASSINATE_MULTIPLIER;

    public static final ForgeConfigSpec.ConfigValue<Double> MACHETE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_MACHETE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> MACHETE_SPEED;

    public static final ForgeConfigSpec.ConfigValue<Double> RAKE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_RAKE_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> RAKE_SPEED;
    public static final ForgeConfigSpec.ConfigValue<Double> RAKE_RANGE_INCREASE;
    public static final ForgeConfigSpec.ConfigValue<Double> NETHERITE_RAKE_RANGE_INCREASE;

    public static final ForgeConfigSpec.ConfigValue<Double> WRENCH_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> WRENCH_COOLDOWN;

    public static final ForgeConfigSpec.ConfigValue<Integer> FUEL_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> NAPALM_FUEL_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> HIGH_TEMPERATURE_FUEL_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> FUEL_CONSUME;

    public static final ForgeConfigSpec.ConfigValue<Boolean> FLY_FUNCTION;
    public static final ForgeConfigSpec.ConfigValue<Integer> EXO_HUD_WIDTH;
    public static final ForgeConfigSpec.ConfigValue<Integer> EXO_HUD_HEIGHT;

    public static final ForgeConfigSpec.ConfigValue<Double> DAMAGE_COEFFICIENT;

    public static final ForgeConfigSpec.ConfigValue<Boolean> SWEEP;
    public static final ForgeConfigSpec.ConfigValue<Double> SWEEP_MULTIPLIER;

    public static final ForgeConfigSpec.ConfigValue<Integer> BANDAGE_INJURY;
    public static final ForgeConfigSpec.ConfigValue<Integer> BANDAGE;

    public static final ForgeConfigSpec.ConfigValue<Integer> MEDICAL_INJURY;
    public static final ForgeConfigSpec.ConfigValue<Integer> MEDICAL_BANDAGE;

    public static final ForgeConfigSpec.ConfigValue<Integer> SUSPICIOUS_HEAL;
    public static final ForgeConfigSpec.ConfigValue<Double> SUSPICIOUS_SIDE_EFFECTS;

    public static final ForgeConfigSpec.ConfigValue<Integer> ENERGY_ROD_CHARGE;

    public static final ForgeConfigSpec.ConfigValue<Integer> WARHEAD_NUMBER;

    public static final ForgeConfigSpec.ConfigValue<Integer> SIGNAL_RANGE;

    public static final ForgeConfigSpec.ConfigValue<Boolean> LANDMINE_CHAIN;
    public static final ForgeConfigSpec.ConfigValue<Integer> CHAIN_RANGE;

    public static final ForgeConfigSpec.ConfigValue<Integer> RADAR_RANGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> RADAR_POWER;

    public static final ForgeConfigSpec.ConfigValue<Double> BROKEN_CHANCE;

    public static final ForgeConfigSpec.ConfigValue<Integer> CHARGING_RATE;

    public static final ForgeConfigSpec.ConfigValue<Double> ILLAGER_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<Integer> ILLAGER_NUMBER;
    public static final ForgeConfigSpec.ConfigValue<Double> VINDICATOR_CHANCE;

    public static final ForgeConfigSpec.ConfigValue<Integer> HEAVY_MACHINE_GUN_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Double> ARMOR_PIERCING_RATE;
    public static final ForgeConfigSpec.ConfigValue<Boolean> IGNORING_INVULNERABILITY;

    public static final ForgeConfigSpec.ConfigValue<Boolean> HIGH_PERFORMANCE_MODE;
    public static final ForgeConfigSpec.ConfigValue<Integer> LAMP_POWER;

    public static final ForgeConfigSpec.ConfigValue<Boolean> MORTAR_BREAK_BLOCK;
    public static final ForgeConfigSpec.ConfigValue<Integer> MORTAR_EXPLOSION_LEVEL;
    public static final ForgeConfigSpec.ConfigValue<Integer> NAPALM_DAMAGE;
    public static final ForgeConfigSpec.ConfigValue<Integer> NAPALM_BURN_TIME;
    public static final ForgeConfigSpec.ConfigValue<Integer> NAPALM_RANGE;

    public static final ForgeConfigSpec.ConfigValue<Boolean> RAIDER_INDEPENDENCE;
    public static final ForgeConfigSpec.ConfigValue<List<String>> ILLAGER_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<Double> EQUIPMENT_INITIALIZATION;
    public static final ForgeConfigSpec.ConfigValue<Double> BOMB_ARMOR_INITIALIZATION;

    static {
        BUILDER.push("Weapon & Armor");

        BUILDER.push("BaseballBat");
        BASEBALL_BAT_DAMAGE = BUILDER.defineInRange("Baseball Bat Damage", 9.0, 1, 5000);
        STUDDED_BASEBALL_BAT_DAMAGE = BUILDER.defineInRange("Studded Baseball Bat Damage", 12.0, 1, 5000);
        NETHERITE_BASEBALL_BAT_DAMAGE = BUILDER.defineInRange("Netherite Baseball Bat Damage", 15.0, 1, 5000);
        BASEBALL_BAT_SPEED = BUILDER.defineInRange("Baseball Bat Speed", 1.3, 0.0, 8.0);
        BUILDER.pop();

        BUILDER.push("Chainsaw");
        CHAINSAW_DAMAGE = BUILDER.comment("Damage per tick")
                .defineInRange("Chainsaw Damage", 1.2, 0, 5000);
        CHAINSAW_POWER = BUILDER.comment("Energy consumed per tick (FE).")
                .defineInRange("Chainsaw Energy Usage", 10, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Crowbar");
        CROWBAR_DAMAGE = BUILDER.defineInRange("Crowbar Damage", 15.0, 1, 5000);
        NETHERITE_CROWBAR_DAMAGE = BUILDER.defineInRange("Netherite Crowbar Damage", 24.0, 1, 5000);
        CROWBAR_SPEED = BUILDER.defineInRange("Crowbar Speed", 1.6, 0.0, 8.0);
        BUILDER.pop();

        BUILDER.push("FireAxe");
        FIRE_AXE_DAMAGE = BUILDER.defineInRange("FireAxe Damage", 18.0, 1, 5000);
        NETHERITE_FIRE_AXE_DAMAGE = BUILDER.defineInRange("Netherite FireAxe Damage", 27.0, 1, 5000);
        FIRE_AXE_SPEED = BUILDER.defineInRange("FireAxe Speed", 0.8, 0.0, 8.0);
        BUILDER.pop();

        BUILDER.push("Knife");
        KNIFE_DAMAGE = BUILDER.defineInRange("Knife Damage", 9.0, 1, 5000);
        NETHERITE_KNIFE_DAMAGE = BUILDER.defineInRange("Netherite Knife Damage", 12.0, 1, 5000);
        TRIANGULAR_THORN_DAMAGE = BUILDER.defineInRange("Triangular Thorn Damage", 15.0, 1, 5000);
        KNIFE_SPEED = BUILDER.defineInRange("Knife Speed", 2.5, 0.0, 8.0);
        NETHERITE_KNIFE_SPEED = BUILDER.defineInRange("Netherite Knife and Triangular Thorn Speed", 3.0, 0.0, 8.0);
        ASSASSINATE_MULTIPLIER = BUILDER.defineInRange("Assassinate Multiplier", 2.5, 1, 5000);
        BUILDER.pop();

        BUILDER.push("Machete");
        MACHETE_DAMAGE = BUILDER.defineInRange("Machete Damage", 12.0, 1, 5000);
        NETHERITE_MACHETE_DAMAGE = BUILDER.defineInRange("Netherite Machete Damage", 18.0, 1, 5000);
        MACHETE_SPEED = BUILDER.defineInRange("Machete Speed", 1.6, 0.0, 8.0);
        BUILDER.pop();

        BUILDER.push("Rake");
        RAKE_DAMAGE = BUILDER.defineInRange("Rake Damage", 10.0, 1, 5000);
        NETHERITE_RAKE_DAMAGE = BUILDER.defineInRange("Netherite Rake Damage", 15.0, 1, 5000);
        RAKE_SPEED = BUILDER.defineInRange("Rake Speed", 1.0, 0.0, 8.0);
        RAKE_RANGE_INCREASE = BUILDER.comment("Increased attack distance for rakes.")
                .defineInRange("Rake Attack Range", 0.25, 0.0, 1.0);
        NETHERITE_RAKE_RANGE_INCREASE = BUILDER.comment("Increased attack distance for netherite rakes.")
                .defineInRange("Netherite Rake Attack Range", 0.5, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Wrench");
        WRENCH_DAMAGE = BUILDER.defineInRange("Wrench Damage", 9.0, 1, 5000);
        WRENCH_COOLDOWN = BUILDER.comment("Cooldown on wrench power-up throws.")
                .defineInRange("Wrench Cooldown (Second)", 7, 1, Integer.MAX_VALUE);
        BUILDER.pop();

        BUILDER.push("Flamethrower");
        FUEL_DAMAGE = BUILDER.comment("The damage of flamethrower with fuel canister.")
                .defineInRange("Fuel Damage", 5, 1, 5000);
        NAPALM_FUEL_DAMAGE = BUILDER.comment("The damage of flamethrower with napalm fuel canister.")
                .defineInRange("Napalm Fuel Damage", 7, 1, 5000);
        HIGH_TEMPERATURE_FUEL_DAMAGE = BUILDER.comment("The damage of flamethrower with high temperature fuel canister.")
                .defineInRange("High Temperature Fuel Damage", 10, 1, 5000);
        FUEL_CONSUME = BUILDER.comment("Fuel consumed per tick.(total fuel amount is 10000)")
                .defineInRange("Fuel Consumption Rate", 2.5, 1, 10000);
        BUILDER.pop();

        BUILDER.push("EXO suit");
        FLY_FUNCTION = BUILDER.comment("Whether the exoskeleton suit can fly.")
                .define("Fly Function", true);
        EXO_HUD_WIDTH = BUILDER.comment("X offset of exo suit HUD")
                .defineInRange("X offset", 120, 0, 2048);
        EXO_HUD_HEIGHT = BUILDER.comment("Y offset of exo suit HUD")
                .defineInRange("Y offset", 90, 0, 2048);
        BUILDER.pop();

        BUILDER.push("Parts");
        DAMAGE_COEFFICIENT = BUILDER.comment("damage coefficient of parts")
                .defineInRange("Damage Coefficient", 1.0, 0, 5000);
        BUILDER.pop();

        BUILDER.push("Misc");
        SWEEP = BUILDER.comment("Whether or not the sweeping attacks of baseball bats and machetes deal damage based on their attack damage despite not having the Sweeping Edge enchantment.")
                .define("Sweep Improvement", true);
        SWEEP_MULTIPLIER = BUILDER.comment("Sweeping attacks without enchantment deal a percentage of the weapon's attack damage.")
                .defineInRange("Sweep Multiplier", 0.5, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.pop();


        BUILDER.push("Items");

        BUILDER.push("Bandage");
        BANDAGE_INJURY = BUILDER.comment("Injury value a bandage will recover.")
                .defineInRange("Bandage Heal", 10, 1, 100);
        BANDAGE = BUILDER.comment("Bandage value a bandage will recover.")
                .defineInRange("Dress Wound Value", 30, 1, 50);
        BUILDER.pop();

        BUILDER.push("Medical Kit");
        MEDICAL_INJURY = BUILDER.comment("Injury value a medical kit will recover.")
                .defineInRange("Medical Kit Heal", 25, 1, 100);
        MEDICAL_BANDAGE = BUILDER.comment("Bandage value a medical kit will recover.")
                .defineInRange("Medical Kit Bandage", 50, 1, 50);
        BUILDER.pop();

        BUILDER.push("Suspicious Drug");
        SUSPICIOUS_HEAL = BUILDER.comment("Infection values reduced by suspicious drugs. Halves the effect when it causes side effects.")
                .defineInRange("Infection Heal", 30, 1, 100);
        SUSPICIOUS_SIDE_EFFECTS = BUILDER.comment("Suspicious drug's chance of producing side effects.")
                .defineInRange("Side Effects Chance", 0.2, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Energy Rod");
        ENERGY_ROD_CHARGE = BUILDER.comment("How much each energy rod can energize the exo suit.")
                .defineInRange("Energy Charge", 20, 1, 100);
        BUILDER.pop();

        BUILDER.push("Flare Gun");
        WARHEAD_NUMBER = BUILDER.comment("How many warheads can a flare split into." +
                "\nWARNING: Excessive number of warheads can cause the game to lag.")
                .defineInRange("Warhead Number", 200, 1, 1000);
        BUILDER.pop();

        BUILDER.push("Pocket Radio");
        SIGNAL_RANGE = BUILDER.comment("How far away can a pocket radio search a structure.")
                .defineInRange("Signal Range", 500, 1, 10000);
        BUILDER.pop();

        BUILDER.pop();


        BUILDER.push("Blocks");

        BUILDER.push("Landmine & GasTank");
        LANDMINE_CHAIN = BUILDER.comment("Whether landmines and gas tanks explode in a chain.")
                .define("Landmine Chain", true);
        CHAIN_RANGE = BUILDER.comment("Range of chain explosions.")
                .defineInRange("Chain Range", 2, 1, 5);
        BUILDER.pop();

        BUILDER.push("Ultra Wide Band Radar");
        RADAR_RANGE = BUILDER.defineInRange("Radar Detection Range", 48, 2, 128);
        RADAR_POWER = BUILDER.comment("Energy consumed per tick (FE).")
                .defineInRange("Radar Energy Usage", 20, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Barbed Wire");
        BROKEN_CHANCE = BUILDER.comment("The probability that a barbed wire fence would be broken every tick when entities is trapped in it." +
                "\n1 sec = 20 ticks")
                .defineInRange("Broken Probability", 0.0005, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Charger");
        CHARGING_RATE = BUILDER.comment("Energy transferred to the battery per tick (FE).")
                .defineInRange("Charging Energy Rate", 10, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Shortwave Radio");
        BUILDER.comment("Survivors recruited by shortwave radio are randomly selected in the forge:survivors tag.");
        ILLAGER_CHANCE = BUILDER.comment("Probability of spawning illagers when shortwave radio spawns survivors.")
                .defineInRange("Spawning Illager Probability", 0.05, 0.0, 1.0);
        ILLAGER_NUMBER = BUILDER.comment("The charger will charge the battery by 1% after how many ticks.")
                .defineInRange("Number of illagers", 8, 1, 20);
        VINDICATOR_CHANCE = BUILDER.comment("Probability of spawning vindicator.")
                .defineInRange("Spawning Vindicator Probability", 0.3, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.pop();


        BUILDER.push("Entities");

        BUILDER.push("Heavy Machine Gun");
        BUILDER.comment("Entities tagged with forge:machine_gunner will use heavy machine guns.");
        HEAVY_MACHINE_GUN_DAMAGE = BUILDER.comment("Heavy machine gun bullet damage.")
                .defineInRange("Damage", 18, 1, 5000);
        ARMOR_PIERCING_RATE = BUILDER.comment("How much bullet damage ignores armor.")
                .defineInRange("Armor Piercing Rate", 0.5, 0.0, 1.0);
        IGNORING_INVULNERABILITY = BUILDER.comment("Whether bullet damage ignores damage invulnerability time.")
                .define("Ignoring Invulnerability", true);
        BUILDER.pop();

        BUILDER.push("UV Lamp");
        HIGH_PERFORMANCE_MODE = BUILDER.comment("UV lamps in this mode will ignite undead within range that are not resistant to UV light.")
                .define("High Performance Mode", false);
        LAMP_POWER = BUILDER.comment("Energy consumed per tick (FE).")
                .defineInRange("Lamp Energy Usage", 10, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Mortar");
        MORTAR_BREAK_BLOCK = BUILDER.comment("Whether the mortar shell can break block.")
                .define("Mortar Shell Destruction", false);
        MORTAR_EXPLOSION_LEVEL = BUILDER.comment("Explosion level of the mortar shell.")
                .defineInRange("Mortar Shell Explosion Level", 5, 1, 50);
        NAPALM_DAMAGE = BUILDER.comment("Damage of the napalm mortar shell.")
                .defineInRange("Napalm Shell Damage", 20, 1, 5000);
        NAPALM_BURN_TIME = BUILDER.comment("Burn duration in seconds on LivingEntity caused by the napalm mortar shell. Burning deals 4 damage per second.")
                .defineInRange("Napalm burn duration", 20, 0, 5000);
        NAPALM_RANGE = BUILDER.comment("Radius of the napalm mortar shell.")
                .defineInRange("Napalm Radius", 10, 1, 50);

        BUILDER.pop();

        BUILDER.push("Misc");
        RAIDER_INDEPENDENCE = BUILDER.comment("Whether Illagers will be enemy to other monsters.")
                .define("Illager Independence", true);
        ILLAGER_WHITELIST = BUILDER.comment("Monsters that don't hostile to illagers.")
                .define("Illager Whitelist", Arrays.asList("savageandravage:creepie", "minecraft:vex"), Objects::nonNull);
        EQUIPMENT_INITIALIZATION = BUILDER.comment("Probability that a zombie is equipped with weapons from this module at spawn.")
                .defineInRange("Weapon Chance", 0.05, 0.0, 1.0);
        BOMB_ARMOR_INITIALIZATION = BUILDER.comment("Probability that a zombie is equipped with bomb suit from this module at spawn.")
                .defineInRange("Bomb Chance", 0.02, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.pop();



        BUILDER.push("Energy");
        BATTERY_CAPACITY = BUILDER.defineInRange("Battery Capacity", 120000, 1, Integer.MAX_VALUE);
        BATTERY_TRANSFER = BUILDER.defineInRange("Battery Transfer Rate", 200, 1, Integer.MAX_VALUE);
        DEVICE_TRANSFER = BUILDER.defineInRange("Device Receive Rate", 200, 1, Integer.MAX_VALUE);
        CHARGER_CAPACITY = BUILDER.defineInRange("Charger Capacity", 12000, 1, Integer.MAX_VALUE);
        RADAR_CAPACITY = BUILDER.defineInRange("Radar Capacity", 12000, 1, Integer.MAX_VALUE);
        RADIO_CAPACITY = BUILDER.defineInRange("Radio Capacity", 12000, 1, Integer.MAX_VALUE);
        LAMP_CAPACITY = BUILDER.defineInRange("UV Lamp Capacity", 12000, 1, Integer.MAX_VALUE);
        VACUUM_CAPACITY = BUILDER.defineInRange("Vacuum Packaging Machine Capacity", 12000, 1, Integer.MAX_VALUE);
        RADIO_POWER = BUILDER.defineInRange("Radio Energy Usage", 10, 1, 1000000);
        VACUUM_POWER = BUILDER.defineInRange("Vacuum Packaging Machine Energy Usage", 5, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Electrolyzer");
        ELECTROLYSIS_CAPACITY = BUILDER.defineInRange("Energy Capacity", 60000, 1, Integer.MAX_VALUE);
        ELECTROLYSIS_RECEIVE_RATE = BUILDER.defineInRange("Energy Receive Rate", 300, 1, Integer.MAX_VALUE);
        ELECTROLYSIS_POWER = BUILDER.comment("Energy consumed by each active lane per processing tick (FE).")
                .defineInRange("Energy Usage", 50, 1, 1000000);
        BUILDER.pop();

        BUILDER.push("Generator");
        GENERATOR_RATE = BUILDER.comment("Energy generated per working tick (FE).")
                .defineInRange("Generation Rate", 150, 1, 1000000);
        GENERATOR_CAPACITY = BUILDER.defineInRange("Energy Capacity", 120000, 1, 100000000);
        GENERATOR_OUTPUT = BUILDER.comment("Shared output for adjacent and wireless receivers per tick (FE).")
                .defineInRange("Output Rate", 200, 1, 1000000);
        GENERATOR_RANGE = BUILDER.defineInRange("Wireless Range", 16, 1, 128);
        GENERATOR_REFRESH_INTERVAL = BUILDER.defineInRange("Wireless Refresh Interval", 20, 1, 1200);
        GENERATOR_ALCOHOL_BURN_TIME = BUILDER.comment("Number of working ticks per alcohol item.")
                .defineInRange("Alcohol Burn Time", 600, 1, 1000000);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }
}
