package com.scarasol.zombiekit.item.armor;

import com.scarasol.zombiekit.item.api.ArmorAttachmentHost;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.sona.accessor.IGasMask;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;

public class TacticalArmor extends CamouflageArmor implements ArmorAttachmentHost, IGasMask {
    @Override
    public Component getName(ItemStack stack) {
        Camouflage color = Camouflage.of(stack);
        if (color == Camouflage.STANDARD) return super.getName(stack);
        return Component.translatable("armor.zombiekit.painted_piece", color.label(),
                Component.translatable("armor.zombiekit.piece." + getEquipmentSlot().getName()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("item.zombiekit.modification", Component.keybind("key.zombiekit.modification_gui")));
    }

    @Override
    public boolean isGasMask(LivingEntity wearer, ItemStack stack) {
        return getEquipmentSlot() == EquipmentSlot.HEAD && ArmorLoadout.child(stack, ArmorSlot.MASK.slotId()).is(ZombieKitItems.HALF_RESPIRATOR.get());
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) {
        return super.canEquip(stack,slot,entity) && (!(entity instanceof LivingEntity wearer)
                || ArmorLoadout.canWear(wearer,slot,stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return canEquip(stack,getEquipmentSlot(),player) ? super.use(level,player,hand) : InteractionResultHolder.fail(stack);
    }

    public List<ArmorSlot> getSlots(ItemStack host) {
        return switch (getEquipmentSlot()) {
            case HEAD -> List.of(ArmorSlot.FRONT, ArmorSlot.MASK, ArmorSlot.LAMP);
            case CHEST -> List.of(ArmorSlot.VEST, ArmorSlot.ARMS);
            case LEGS -> List.of(ArmorSlot.LEGS);
            default -> List.of();
        };
    }


    public TacticalArmor(ArmorMaterial armorMaterial, Type equipmentSlot, Properties properties) {
        super(armorMaterial, equipmentSlot, properties);
    }

}
