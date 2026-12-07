package com.scarasol.zombiekit.item.armor;

import com.scarasol.zombiekit.init.ZombieKitTags;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.GhillieCape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record CamouflageProfile(double score, boolean smearedCape) {
    public static CamouflageProfile read(Player player) {
        Camouflage head = Camouflage.of(player.getItemBySlot(EquipmentSlot.HEAD));
        Camouflage chest = Camouflage.of(player.getItemBySlot(EquipmentSlot.CHEST));
        Camouflage legs = Camouflage.of(player.getItemBySlot(EquipmentSlot.LEGS));
        Camouflage feet = Camouflage.of(player.getItemBySlot(EquipmentSlot.FEET));
        Terrain terrain = Terrain.read(player, head, chest, legs, feet);
        int chestScore = terrain.score(chest);
        double pattern = (2 * terrain.score(head) + 4 * chestScore
                + 3 * terrain.score(legs) + terrain.score(feet)) / 10.0;
        int attachments = 0;
        boolean hasSource = pattern > 0;
        boolean smearedCape = false;
        if (ArmorLoadout.hasAttachments(player)) {
            for (ArmorLoadout.Entry entry : ArmorLoadout.slots(player)) {
                if (!(entry.stack().getItem() instanceof ArmorAttachment part)) continue;
                for (ArmorEffect effect : part.getEffects(entry.stack())) {
                    if (effect instanceof ArmorEffect.Camouflage camouflage) {
                        int contribution = effect instanceof GhillieCape && chestScore == 0
                                ? 6 : camouflage.camouflageScore(entry.stack());
                        attachments += contribution;
                        hasSource |= contribution > 0;
                    }
                    if (effect instanceof GhillieCape) smearedCape |= GhillieCape.isSmeared(entry.stack());
                }
            }
        }
        double score = pattern + attachments;
        if (player.isSprinting()) score *= 0.55;
        else if (hasSource && player.isCrouching()) score += 10;
        return new CamouflageProfile(Mth.clamp(score, 0, 80), smearedCape);
    }

    private record Terrain(boolean desert, boolean forest, boolean snow, int light) {
        static Terrain read(Player player, Camouflage... colors) {
            boolean desert = false, forest = false, snow = false, black = false;
            for (Camouflage color : colors) {
                desert |= color == Camouflage.DESERT;
                forest |= color == Camouflage.FOREST;
                snow |= color == Camouflage.SNOW;
                black |= color == Camouflage.BLACK;
            }
            Level level = player.level();
            BlockPos pos = player.blockPosition();
            int light = black ? level.getMaxLocalRawBrightness(BlockPos.containing(
                    player.getX(), player.getEyeY(), player.getZ())) : 0;
            if (!desert && !forest && !snow) return new Terrain(false, false, false, light);
            Holder<Biome> biome = level.getBiome(pos);
            desert &= biome.is(ZombieKitTags.DESERT) || biome.is(ZombieKitTags.DESERT_CAVE);
            forest &= biome.is(ZombieKitTags.FOREST) || biome.is(ZombieKitTags.FOREST_CAVE);
            snow &= biome.is(ZombieKitTags.SNOW) || biome.is(ZombieKitTags.SNOW_CAVE);
            if (!desert && !forest && !snow) return new Terrain(false, false, false, light);

            int sand = 0, plants = 0, ice = 0;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos sample = pos.offset(x, 0, z);
                    BlockState ground = level.getBlockState(sample.below());
                    BlockState surface = level.getBlockState(sample);
                    if (desert && (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA)
                            || ground.is(Blocks.SANDSTONE) || ground.is(Blocks.RED_SANDSTONE))) sand++;
                    if (forest && (ground.is(BlockTags.DIRT) || ground.is(BlockTags.LEAVES)
                            || ground.is(Blocks.MOSS_BLOCK) || surface.is(BlockTags.LEAVES))) plants++;
                    if (snow && (ground.is(BlockTags.SNOW) || ground.is(BlockTags.ICE)
                            || surface.is(BlockTags.SNOW))) ice++;
                }
            }
            return new Terrain(sand >= 5, plants >= 5, ice >= 5, light);
        }

        int score(Camouflage color) {
            return switch (color) {
                case STANDARD -> 0;
                case UNIVERSAL -> 28;
                case DESERT -> desert ? 44 : 0;
                case FOREST -> forest ? 44 : 0;
                case SNOW -> snow ? 44 : 0;
                case BLACK -> light <= 4 ? 44 : light <= 7 ? 24 : 0;
            };
        }
    }
}
