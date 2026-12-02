package com.scarasol.zombiekit.api.client;

import com.scarasol.zombiekit.api.ThermalRegionProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Implement on the item or its client extension. Baked models use their sprite IDs as regions. */
public interface ThermalItemRegions {
    ThermalRegionProvider bindThermalRegions(ItemStack stack, LivingEntity holder, ItemDisplayContext context);
}
