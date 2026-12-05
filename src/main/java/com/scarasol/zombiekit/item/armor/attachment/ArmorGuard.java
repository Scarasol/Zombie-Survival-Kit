package com.scarasol.zombiekit.item.armor.attachment;

import com.google.common.collect.Multimap;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig.GuardPiece;
import com.scarasol.zombiekit.init.ZombieKitTags;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeConfigSpec;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
import static net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS;

public record ArmorGuard(GuardPiece stats) implements ArmorEffect.Attributes, ArmorEffect.Damage, ArmorEffect.Camouflage {
    @Override
    public int camouflageScore(ItemStack stack) {
        return -stats.camouflagePenalty();
    }

    @Override
    public boolean matches(LivingEntity wearer, DamageSource source, ItemStack stack, double incoming) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR) || source.isIndirect()
                || !(source.getDirectEntity() instanceof LivingEntity)) return false;
        return source.is(ZombieKitTags.GUARDABLE_MELEE) || (!source.is(DamageTypeTags.IS_PROJECTILE)
                && !source.is(ZombieKitTags.PLATE_PROJECTILES) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_FREEZING)
                && !source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC)
                && !source.is(DamageTypes.THORNS));
    }

    @Override
    public void collect(ArmorLoadout.Path path, ItemStack stack, Multimap<Attribute, AttributeModifier> modifiers) {
        String id = "zombiekit:guard/" + path.root().getName() + "/" + path.slots();
        addModifier(modifiers, ARMOR, id, "Armor guard", stats.armor().get());
        addModifier(modifiers, ARMOR_TOUGHNESS, id + "/toughness", "Armor guard toughness", stats.toughness().get());
    }

    private static void addModifier(Multimap<Attribute, AttributeModifier> modifiers, Attribute attribute,
                                    String id, String name, double value) {
        if (value == 0) return;
        UUID uuid = UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
        modifiers.put(attribute, new AttributeModifier(uuid, name, value, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public int blockWeight(ItemStack stack, float incomingDamage) {
        if (incomingDamage < stats.lightBelow().get()) return stats.lightBlockPercent().get();
        return incomingDamage <= stats.heavyThrough().get() ? stats.heavyBlockPercent().get() : 0;
    }

    @Override
    public double durabilityCost(ArmorLoadout.Entry entry, List<ArmorLoadout.Entry> wearOrder, List<Hit> hits) {
        double wear = 0;
        for (Hit hit : hits) {
            if (hit.blocked()) {
                wear++;
            } else if (hit.after() > 0 && takesArmorWear(entry, wearOrder)) {
                wear += Math.max(1, (int) (hit.after() / 4));
            }
        }
        return wear;
    }

    private static boolean takesArmorWear(ArmorLoadout.Entry entry, List<ArmorLoadout.Entry> wearOrder) {
        for (ArmorLoadout.Entry candidate : wearOrder) {
            if (candidate.path().root() == entry.path().root() && candidate.stack().isDamageableItem()
                    && candidate.stack().getItem() instanceof ArmorAttachment part
                    && part.getEffects(candidate.stack()).stream().anyMatch(ArmorGuard.class::isInstance)) {
                return candidate.path().equals(entry.path());
            }
        }
        return false;
    }

    @Override
    public void appendTooltip(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        appendAttribute(lines, ARMOR, tooltipValue(stats.armor()));
        appendAttribute(lines, ARMOR_TOUGHNESS, tooltipValue(stats.toughness()));

        double lightBelow = tooltipValue(stats.lightBelow());
        double heavyThrough = tooltipValue(stats.heavyThrough());
        int lightChance = tooltipValue(stats.lightBlockPercent());
        int heavyChance = tooltipValue(stats.heavyBlockPercent());
        if (lightBelow > 0 && lightChance > 0) {
            lines.add(Component.translatable("armor.zombiekit.tooltip.melee_block_below", format(lightBelow), lightChance)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (heavyThrough > 0 && heavyThrough >= lightBelow && heavyChance > 0) {
            lines.add(Component.translatable("armor.zombiekit.tooltip.melee_block_range",
                    format(lightBelow), format(heavyThrough), heavyChance).withStyle(ChatFormatting.GRAY));
        }
        if (camouflageScore(stack) < 0) {
            lines.add(Component.translatable("armor.zombiekit.tooltip.guard_camouflage_penalty")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!flag.isAdvanced() || !stack.isDamaged()) {
            lines.add(Component.translatable("item.durability", stack.getMaxDamage() - stack.getDamageValue(),
                    stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void appendAttribute(List<Component> lines, Attribute attribute, double value) {
        if (value > 0) {
            lines.add(Component.translatable("attribute.modifier.plus.0", format(value),
                    Component.translatable(attribute.getDescriptionId())).withStyle(ChatFormatting.BLUE));
        }
    }

    private static <T> T tooltipValue(ForgeConfigSpec.ConfigValue<T> value) {
        return ArmorAttachmentConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static String format(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
