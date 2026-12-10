package com.scarasol.zombiekit.item.medical;

import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.init.SonaMobEffects;
import net.minecraft.ChatFormatting;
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

public class SpecificImmunoglobulin extends Item {
    private static final int IMMUNITY_TICKS = 600;

    public SpecificImmunoglobulin(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
        ItemStack itemStack = entity.getItemInHand(hand);
        if ((!world.isClientSide() && !CommonConfig.INFECTION_OPEN.get()) || hasBetterImmunity(entity))
            return InteractionResultHolder.fail(itemStack);
        entity.startUsingItem(hand);
        return InteractionResultHolder.consume(itemStack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack itemStack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack itemStack) {
        return 30;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack itemStack, Level world, LivingEntity entity) {
        if (world.isClientSide() || !CommonConfig.INFECTION_OPEN.get() || hasBetterImmunity(entity))
            return itemStack;
        if (entity.addEffect(new MobEffectInstance(SonaMobEffects.IMMUNITY.get(), IMMUNITY_TICKS, 0))
                && (!(entity instanceof Player player) || !player.isCreative()))
            itemStack.shrink(1);
        return itemStack;
    }

    private boolean hasBetterImmunity(LivingEntity entity) {
        MobEffectInstance immunity = entity.getEffect(SonaMobEffects.IMMUNITY.get());
        return immunity != null && (immunity.getAmplifier() > 0
                || immunity.isInfiniteDuration() || immunity.getDuration() >= IMMUNITY_TICKS);
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level world, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable("item.zombiekit.specific_immunoglobulin.description"));
        list.add(Component.translatable("item.zombiekit.specific_immunoglobulin.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
