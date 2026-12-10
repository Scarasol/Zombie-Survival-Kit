package com.scarasol.zombiekit.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class Sandpaper extends Item {
    public Sandpaper(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return stack.getDamageValue() + 1 < stack.getMaxDamage();
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (!hasCraftingRemainingItem(stack))
            return ItemStack.EMPTY;
        ItemStack remaining = stack.copyWithCount(1);
        remaining.setDamageValue(stack.getDamageValue() + 1);
        return remaining;
    }
}
