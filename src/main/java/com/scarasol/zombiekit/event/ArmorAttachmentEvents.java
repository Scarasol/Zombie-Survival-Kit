package com.scarasol.zombiekit.event;

import com.scarasol.zombiekit.item.api.*;
import com.scarasol.zombiekit.item.armor.attachment.ArmorImpact;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import com.google.common.collect.ArrayListMultimap;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import java.util.*;

/** 穿戴配件的服务端结算与原版装备属性接入。 */
@Mod.EventBusSubscriber
public class ArmorAttachmentEvents {
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof ArmorAttachment attachment) {
            attachment.appendAttachmentTooltip(stack, event.getToolTip(), event.getFlags());
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide() || !ArmorLoadout.hasAttachments(wearer)) return;
        for (ArmorLoadout.Entry entry : ArmorLoadout.slots(wearer)) {
            if (!(entry.stack().getItem() instanceof ArmorAttachment part)) continue;
            for (ArmorEffect effect : part.getEffects(entry.stack())) {
                if (effect instanceof ArmorEffect.Tick ticking) {
                    ItemStack before = entry.stack().copy();
                    ticking.tick(wearer, entry.stack());
                    if (!ItemStack.matches(before, entry.stack())) ArmorLoadout.write(wearer.getItemBySlot(entry.path().root()), entry.path().slots(), entry.stack());
                }
            }
        }
    }
    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent event) {
        ItemStack host = event.getItemStack();
        if (!(host.getItem() instanceof ArmorAttachmentHost) || !event.getSlotType().isArmor()
                || net.minecraft.world.entity.Mob.getEquipmentSlotForItem(host) != event.getSlotType()) return;
        List<ArmorLoadout.Entry> entries = new ArrayList<>();
        ArmorLoadout.collect(entries, event.getSlotType(), host, List.of());
        ArrayListMultimap<Attribute, AttributeModifier> modifiers = ArrayListMultimap.<Attribute, AttributeModifier>create();
        for (ArmorLoadout.Entry entry : entries) if (entry.stack().getItem() instanceof ArmorAttachment part)
            for (ArmorEffect effect : part.getEffects(entry.stack()))
                if (effect instanceof ArmorEffect.Attributes attributes) attributes.collect(entry.path(), entry.stack(), modifiers);
        modifiers.forEach(event::addModifier);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hurt(LivingHurtEvent event) {
        event.setAmount(ArmorImpact.apply(event.getEntity(), event.getSource(), event.getAmount()));
    }

    public static void returnChildren(LivingEntity wearer, ItemStack host) {
        if (wearer.level().isClientSide() || !(host.getItem() instanceof ArmorAttachmentHost provider)) return;
        if (ArmorImpact.deferHostReturn(wearer, host, broken -> returnChildren(wearer, broken, provider))) return;
        returnChildren(wearer, host, provider);
    }

    private static void returnChildren(LivingEntity wearer, ItemStack host, ArmorAttachmentHost provider) {
        for (ArmorSlot slot : provider.getSlots(host)) {
            ItemStack child = ArmorLoadout.child(host, slot.slotId());
            if (child.isEmpty()) continue;
            if (wearer instanceof Player player) player.getInventory().placeItemBackInInventory(child);
            else wearer.spawnAtLocation(child);
        }
    }
}
