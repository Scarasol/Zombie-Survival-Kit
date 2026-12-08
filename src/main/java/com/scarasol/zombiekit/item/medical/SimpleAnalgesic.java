package com.scarasol.zombiekit.item.medical;

import com.scarasol.sona.init.SonaMobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class SimpleAnalgesic extends Item {
    private static final int ANALGESIC_TICKS = 600;

    public SimpleAnalgesic(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
        ItemStack itemStack = entity.getItemInHand(hand);
        if (hasBetterAnalgesic(entity))
            return InteractionResultHolder.fail(itemStack);
        entity.startUsingItem(hand);
        return InteractionResultHolder.consume(itemStack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack itemStack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack itemStack) {
        return 40;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack itemStack, Level world, LivingEntity entity) {
        if (world.isClientSide() || hasBetterAnalgesic(entity))
            return itemStack;
        if (entity.addEffect(new MobEffectInstance(SonaMobEffects.ANALGESIC.get(), ANALGESIC_TICKS, 0))
                && (!(entity instanceof Player player) || !player.isCreative()))
            itemStack.shrink(1);
        return itemStack;
    }

    private boolean hasBetterAnalgesic(LivingEntity entity) {
        MobEffectInstance analgesic = entity.getEffect(SonaMobEffects.ANALGESIC.get());
        return analgesic != null && (analgesic.getAmplifier() > 0
                || analgesic.isInfiniteDuration() || analgesic.getDuration() >= ANALGESIC_TICKS);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level world, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable("item.zombiekit.simple_analgesic.description"));
    }
}
