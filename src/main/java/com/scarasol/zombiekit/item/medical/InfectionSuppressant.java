package com.scarasol.zombiekit.item.medical;

import com.scarasol.sona.accessor.mixin.ILivingEntityAccessor;
import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.manager.InfectionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class InfectionSuppressant extends Item {
    private static final int INFECTION_REDUCTION = 12;
    private static final int SEVERE_INFECTION_THRESHOLD = 70;

    public InfectionSuppressant(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
        ItemStack itemStack = entity.getItemInHand(hand);
        if (!world.isClientSide() && (!(entity instanceof ILivingEntityAccessor livingEntityAccessor)
                || !canTreat(livingEntityAccessor)))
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
        return 50;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack itemStack, Level world, LivingEntity entity) {
        if (world.isClientSide() || !(entity instanceof ILivingEntityAccessor livingEntityAccessor)
                || !canTreat(livingEntityAccessor))
            return itemStack;
        InfectionManager.addInfection(livingEntityAccessor, -INFECTION_REDUCTION);
        if (!(entity instanceof Player player) || !player.isCreative())
            itemStack.shrink(1);
        return itemStack;
    }

    private static boolean canTreat(ILivingEntityAccessor entity) {
        return CommonConfig.INFECTION_OPEN.get() && InfectionManager.getInfection(entity) <= SEVERE_INFECTION_THRESHOLD;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level world, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable("item.zombiekit.infection_suppressant.description"));
        list.add(Component.translatable("item.zombiekit.infection_suppressant.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
