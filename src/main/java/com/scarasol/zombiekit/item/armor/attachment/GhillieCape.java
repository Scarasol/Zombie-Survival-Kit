package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.item.api.ArmorEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeMod;

import java.util.List;
import java.util.Optional;

public class GhillieCape implements ArmorEffect.Action, ArmorEffect.Tick, ArmorEffect.Camouflage {
    private static final int FULL_CAMOUFLAGE_SCORE = 18;

    @Override
    public int camouflageScore(ItemStack stack) {
        return FULL_CAMOUFLAGE_SCORE;
    }

    public static boolean isSmeared(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Smeared");
    }

    @Override
    public ResourceLocation id() {
        return ArmorSlot.id("smear_rotten_flesh");
    }

    @Override
    public State state(Player wearer, ItemStack stack) {
        return !isSmeared(stack) && wearer.getInventory().countItem(Items.ROTTEN_FLESH) > 0
                ? State.ENABLED : State.DISABLED;
    }

    @Override
    public void execute(ServerPlayer wearer, ItemStack stack) {
        if (state(wearer, stack) != State.ENABLED) return;
        Inventory inventory = wearer.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!inventory.getItem(i).is(Items.ROTTEN_FLESH)) continue;
            inventory.removeItem(i, 1);
            stack.getOrCreateTag().putBoolean("Smeared", true);
            inventory.setChanged();
            return;
        }
    }

    @Override
    public void tick(LivingEntity wearer, ItemStack stack) {
        if (!isSmeared(stack)) return;
        double waterHeight = wearer.getFluidTypeHeight(ForgeMod.WATER_TYPE.get());
        BlockPos rainPos = BlockPos.containing(wearer.getX(), wearer.getBoundingBox().maxY, wearer.getZ());
        if (waterHeight > wearer.getBbHeight() * 0.5 || wearer.level().isRainingAt(rainPos)) {
            stack.removeTagKey("Smeared");
        }
    }

    @Override
    public Optional<Component> text(ItemStack stack) {
        return Optional.of(Component.translatable("armor.zombiekit.smear_rotten_flesh"));
    }

    @Override
    public Component unavailableText(ItemStack stack) {
        return Component.translatable(isSmeared(stack)
                ? "armor.zombiekit.cape_smeared" : "armor.zombiekit.cape_needs_rotten_flesh");
    }

    @Override
    public void appendTooltip(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("armor.zombiekit.tooltip.cape_camouflage").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("armor.zombiekit.tooltip.cape_scent").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("armor.zombiekit.tooltip.cape_wash_off").withStyle(ChatFormatting.GRAY));
        if (isSmeared(stack)) {
            lines.add(Component.translatable("armor.zombiekit.cape_smeared").withStyle(ChatFormatting.GRAY));
        }
    }
}
