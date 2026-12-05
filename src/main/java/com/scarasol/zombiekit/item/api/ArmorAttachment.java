package com.scarasol.zombiekit.item.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import java.util.Set;

/** 一级、二级配件共用的装配规则与效果。 */
public interface ArmorAttachment {
    /** 配件支持的标准安装位；自定义槽也可提供自己的筛选函数。 */
    default boolean fits(ResourceLocation slot) { return false; }
    default Set<ResourceLocation> getLockedSlots() { return Set.of(); }
    default List<ArmorEffect> getEffects(ItemStack stack) { return List.of(); }

    /** Skips the host's durability loss when this attachment handles the hit. */
    default boolean absorbsArmorWear(ItemStack stack) { return false; }

    default void appendAttachmentTooltip(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        for (ArmorEffect effect : getEffects(stack)) {
            effect.appendTooltip(stack, lines, flag);
        }
    }
}
