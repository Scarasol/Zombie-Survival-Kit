package com.scarasol.zombiekit.item;

import com.scarasol.zombiekit.entity.projectile.FlareGunEntity;
import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import com.scarasol.zombiekit.api.client.ThermalItemRegions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

public class FlareGun extends Item implements ThermalItemRegions {
    private static final String FLASH_UNTIL = "ThermalFlashUntil";

    public FlareGun(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
        entity.getItemInHand(hand).getOrCreateTag().putLong(FLASH_UNTIL, world.getGameTime() + 3);
        if (!world.isClientSide()) {
            FlareGunEntity entityarrow = FlareGunEntity.shoot(world, entity, world.getRandom(), 1.5f, 5, 5);
            entityarrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            if (!entity.getAbilities().instabuild){
                ItemStack itemStack = entity.getItemInHand(hand);
                itemStack.shrink(1);
            }
        }
        return new InteractionResultHolder<>(InteractionResult.CONSUME, entity.getItemInHand(hand));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (stack.hasTag() && stack.getTag().contains(FLASH_UNTIL) && level.getGameTime() >= stack.getTag().getLong(FLASH_UNTIL))
            stack.removeTagKey(FLASH_UNTIL);
    }

    @Override
    public ThermalRegionProvider bindThermalRegions(ItemStack stack, LivingEntity holder, ItemDisplayContext context) {
        float heat = stack.hasTag() ? (stack.getTag().getLong(FLASH_UNTIL) - holder.level().getGameTime()) / 3f : 0;
        return () -> List.of(new ThermalRegion(ThermalRegion.WHOLE, heat));
    }
}
