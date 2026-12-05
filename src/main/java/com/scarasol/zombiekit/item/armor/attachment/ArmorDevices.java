package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.item.api.ArmorEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.util.Optional;

/** 内置光学设备的行为。 */
public class ArmorDevices {
    public static ArmorEffect.Action optic() {
        return toggle("toggle_vision");
    }
    public static ArmorEffect.Action light() {
        return toggle("toggle_light");
    }
    private static ArmorEffect.Action toggle(String id) {
        return new ArmorEffect.Action() {
            public ResourceLocation id() { return ArmorSlot.id(id); }
            public void execute(ServerPlayer wearer, ItemStack stack) {
                stack.getOrCreateTag().putBoolean("Enabled", !enabled(stack));
            }
            public Optional<Component> text(ItemStack stack) {
                return Optional.of(Component.translatable(enabled(stack) ? "armor.zombiekit.turn_off" : "armor.zombiekit.turn_on", stack.getHoverName()));
            }
        };
    }
    public static boolean enabled(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean("Enabled");
    }

    public static boolean usingOptic(LivingEntity wearer, net.minecraft.world.item.Item device) {
        ItemStack head = wearer.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        ItemStack optic = ArmorLoadout.child(head, ArmorSlot.FRONT.slotId());
        return optic.is(device) && enabled(optic);
    }
}
