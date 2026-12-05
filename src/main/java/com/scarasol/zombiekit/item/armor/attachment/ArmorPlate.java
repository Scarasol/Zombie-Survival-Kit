package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.config.ArmorAttachmentConfig;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig.PlatePiece;
import com.scarasol.zombiekit.config.ArmorAttachmentConfig.PlateReduction;
import com.scarasol.zombiekit.init.ZombieKitTags;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeConfigSpec;

import java.math.BigDecimal;
import java.util.List;

public record ArmorPlate(PlatePiece stats) implements ArmorEffect.Damage {
    @Override
    public boolean matches(LivingEntity wearer, DamageSource source, ItemStack stack, double incoming) {
        return !source.is(DamageTypeTags.IS_EXPLOSION)
                && (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(ZombieKitTags.PLATE_PROJECTILES));
    }

    @Override
    public double apply(LivingEntity wearer, DamageSource source, ItemStack stack, double incoming) {
        PlateReduction reduction = source.is(DamageTypeTags.BYPASSES_ARMOR) ? stats.piercing() : stats.normal();
        return incoming - Math.min(incoming, Math.min(value(reduction.cap()),
                incoming * value(reduction.ratio()) + value(reduction.flat())));
    }

    @Override
    public double durabilityCost(ArmorLoadout.Entry entry, List<ArmorLoadout.Entry> wearOrder, List<Hit> hits) {
        double absorbed = 0;
        double normalThrough = 0;
        double piercingThrough = 0;
        for (Hit hit : hits) {
            absorbed += hit.before() - hit.after();
            if (hit.source().is(DamageTypeTags.BYPASSES_ARMOR)) piercingThrough += hit.after();
            else normalThrough += hit.after();
        }
        return 0.25 * absorbed + 0.50 * normalThrough + 0.75 * piercingThrough
                + 2.00 * Math.max(0, normalThrough + piercingThrough - 8);
    }

    @Override
    public void appendTooltip(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        appendReduction(lines, "armor.zombiekit.tooltip.plate_normal", stats.normal());
        appendReduction(lines, "armor.zombiekit.tooltip.plate_piercing", stats.piercing());
        if (!flag.isAdvanced() || !stack.isDamaged()) {
            lines.add(Component.translatable("item.durability", stack.getMaxDamage() - stack.getDamageValue(),
                    stack.getMaxDamage()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void appendReduction(List<Component> lines, String key, PlateReduction reduction) {
        String percentage = BigDecimal.valueOf(value(reduction.ratio())).movePointRight(2).stripTrailingZeros().toPlainString();
        lines.add(Component.translatable(key, format(value(reduction.flat())), percentage,
                format(value(reduction.cap()))).withStyle(ChatFormatting.GRAY));
    }

    private static double value(ForgeConfigSpec.DoubleValue value) {
        return ArmorAttachmentConfig.PLATE_SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static String format(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
