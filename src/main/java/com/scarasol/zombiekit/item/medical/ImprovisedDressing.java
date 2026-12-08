package com.scarasol.zombiekit.item.medical;

import com.scarasol.sona.accessor.mixin.ILivingEntityAccessor;
import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.manager.InjuryManager;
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

public class ImprovisedDressing extends Item {
    private static final int BANDAGE_TARGET = 10;

    public ImprovisedDressing(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player entity, InteractionHand hand) {
        ItemStack itemStack = entity.getItemInHand(hand);
        if (!world.isClientSide() && (!CommonConfig.INJURY_OPEN.get()
                || !(entity instanceof ILivingEntityAccessor livingEntityAccessor)
                || InjuryManager.getBandage(livingEntityAccessor) >= getBandageTarget(livingEntityAccessor)))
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
        if (world.isClientSide() || !CommonConfig.INJURY_OPEN.get()
                || !(entity instanceof ILivingEntityAccessor livingEntityAccessor))
            return itemStack;
        float target = getBandageTarget(livingEntityAccessor);
        if (InjuryManager.getBandage(livingEntityAccessor) >= target)
            return itemStack;
        InjuryManager.setBandageSafe(livingEntityAccessor, target);
        if (!(entity instanceof Player player) || !player.isCreative())
            itemStack.shrink(1);
        return itemStack;
    }

    private static float getBandageTarget(ILivingEntityAccessor entity) {
        return Math.min(BANDAGE_TARGET, 100 - InjuryManager.getInjury(entity));
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level world, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable("item.zombiekit.improvised_dressing.description"));
    }
}
