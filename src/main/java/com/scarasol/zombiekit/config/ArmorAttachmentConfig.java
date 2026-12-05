package com.scarasol.zombiekit.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** 防具配件的数值配置。 */
public class ArmorAttachmentConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder PLATES = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.IntValue LIGHT_RANGE = BUILDER
            .comment("Reference distance in blocks for flashlight intensity. Light falls off with distance squared.")
            .defineInRange("flashlight.range", 16, 1, 64);

    public static final PlatePiece PAPER_MACHE_PLATE = plate("paper_mache", 1, 0.10, 2.5, 80);
    public static final PlatePiece WOVEN_BAMBOO_PLATE = plate("woven_bamboo", 1.5, 0.20, 4, 105);
    public static final PlatePiece SHEET_IRON_PLATE = plate("sheet_iron", 2, 0.30, 6, 170);
    public static final PlatePiece SPECIAL_STEEL_PLATE = plate("special_steel", 3, 0.40, 9, 400);
    public static final PlatePiece CERAMIC_COMPOSITE_PLATE = plate("ceramic_composite", 4, 0.50, 13, 280);
    public static final ForgeConfigSpec PLATE_SPEC = PLATES.build();

    private static final GuardTier MAGAZINE = new GuardTier("magazine", 2, 2, 2);
    public static final GuardPiece MAGAZINE_TORSO = MAGAZINE.piece("torso", 2, 2, 12, 0, 90);
    public static final GuardPiece MAGAZINE_ARMS = MAGAZINE.piece("arms", 1, 1, 9, 0, 72);
    public static final GuardPiece MAGAZINE_LEGS = MAGAZINE.piece("legs", 1, 1, 9, 0, 84);

    private static final GuardTier LEATHER = new GuardTier("leather", 3, 4, 3);
    public static final GuardPiece LEATHER_TORSO = LEATHER.piece("torso", 3, 4, 19, 6, 265);
    public static final GuardPiece LEATHER_ARMS = LEATHER.piece("arms", 2, 2, 13, 3, 215);
    public static final GuardPiece LEATHER_LEGS = LEATHER.piece("legs", 2, 2, 13, 3, 250);

    private static final GuardTier SPORTS = new GuardTier("sports", 3, 5, 4);
    public static final GuardPiece SPORTS_HEAD = SPORTS.piece("head", 1, 2, 10, 3, 400);
    public static final GuardPiece SPORTS_TORSO = SPORTS.piece("torso", 4, 5, 25, 7, 580);
    public static final GuardPiece SPORTS_ARMS = SPORTS.piece("arms", 2, 3, 15, 5, 475);
    public static final GuardPiece SPORTS_LEGS = SPORTS.piece("legs", 3, 4, 15, 5, 545);

    private static final GuardTier RIOT = new GuardTier("riot", 4, 8, 6);
    public static final GuardPiece RIOT_HEAD = RIOT.piece("head", 3, 4, 20, 5, 450);
    public static final GuardPiece RIOT_TORSO = RIOT.piece("torso", 7, 7, 36, 11, 650);
    public static final GuardPiece RIOT_ARMS = RIOT.piece("arms", 4, 4, 22, 7, 530);
    public static final GuardPiece RIOT_LEGS = RIOT.piece("legs", 4, 5, 22, 7, 610);

    private static final GuardTier STAB_VEST = new GuardTier("stab_vest", 4, 8, 5);
    public static final GuardPiece STAB_VEST_TORSO = STAB_VEST.piece("torso", 5, 4, 45, 18, 620);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public record PlatePiece(PlateReduction normal, PlateReduction piercing, int durability) {}

    public record PlateReduction(ForgeConfigSpec.DoubleValue flat, ForgeConfigSpec.DoubleValue ratio,
                                 ForgeConfigSpec.DoubleValue cap) {}

    private static PlatePiece plate(String tier, double flat, double ratio, double cap, int durability) {
        return new PlatePiece(plateReduction(tier + ".normal", flat, ratio, cap),
                plateReduction(tier + ".piercing", 0, 0, 0), durability);
    }

    private static PlateReduction plateReduction(String path, double flat, double ratio, double cap) {
        return new PlateReduction(
                PLATES.defineInRange(path + ".flat", flat, 0, Double.MAX_VALUE),
                PLATES.defineInRange(path + ".ratio", ratio, 0, 1),
                PLATES.defineInRange(path + ".cap", cap, 0, Double.MAX_VALUE));
    }

    public record GuardPiece(ForgeConfigSpec.DoubleValue armor, ForgeConfigSpec.DoubleValue toughness,
                             ForgeConfigSpec.DoubleValue lightBelow, ForgeConfigSpec.DoubleValue heavyThrough,
                             ForgeConfigSpec.IntValue lightBlockPercent, ForgeConfigSpec.IntValue heavyBlockPercent,
                             int durability, int camouflagePenalty) {}

    private record GuardTier(String path, ForgeConfigSpec.DoubleValue lightBelow, ForgeConfigSpec.DoubleValue heavyThrough,
                             int camouflagePenalty) {
        private GuardTier(String tier, double lightBelow, double heavyThrough, int camouflagePenalty) {
            this("guards." + tier,
                    BUILDER.comment("Light block chance applies below this raw melee damage.")
                            .defineInRange("guards." + tier + ".lightBelow", lightBelow, 0, Double.MAX_VALUE),
                    BUILDER.comment("Heavy block chance applies from lightBelow through this raw melee damage, inclusive.")
                            .defineInRange("guards." + tier + ".heavyThrough", heavyThrough, 0, Double.MAX_VALUE),
                    camouflagePenalty);
        }

        private GuardPiece piece(String location, double armor, double toughness, int lightPercent, int heavyPercent, int durability) {
            String prefix = path + "." + location + ".";
            return new GuardPiece(
                    BUILDER.defineInRange(prefix + "armor", armor, 0, 30),
                    BUILDER.defineInRange(prefix + "toughness", toughness, 0, 20),
                    lightBelow, heavyThrough,
                    BUILDER.defineInRange(prefix + "lightBlockPercent", lightPercent, 0, 100),
                    BUILDER.defineInRange(prefix + "heavyBlockPercent", heavyPercent, 0, 100), durability, camouflagePenalty);
        }
    }
}
