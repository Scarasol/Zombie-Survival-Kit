package com.scarasol.zombiekit.item.api;

import com.scarasol.zombiekit.inventory.FittingExchange;
import com.scarasol.zombiekit.item.weapon.parts.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public interface Parts {

    int getPartsLevel();

    PartsType getPartsType();

    boolean canUse(ItemStack itemStack);

    enum PartsType {
        BATTLE("battle_parts", "BattleParts"),
        CHARGING("charging_parts", "ChargingParts"),
        GRIP("grip_parts", "GripParts");

        public final String label;
        private final String tag;

        PartsType(String label, String tag) {
            this.label = label;
            this.tag = tag;
        }

        public boolean unlocked(ItemStack host) {
            return switch (this) {
                case BATTLE -> BattleParts.unlock(host);
                case CHARGING -> ChargingParts.unlock(host);
                case GRIP -> GripParts.unlock(host);
            };
        }

        public boolean accepts(ItemStack stack) {
            return stack.getItem() instanceof Parts parts && parts.getPartsType() == this;
        }

        public ItemStack installed(ItemStack host) {
            if (!(host.getItem() instanceof ModifiableWeapon weapon)) return ItemStack.EMPTY;
            Item part = weapon.getParts(host, tag);
            return part == null ? ItemStack.EMPTY : part.getDefaultInstance();
        }

        public boolean exchange(Player player, int source, boolean commit) {
            return FittingExchange.exchange(player, EquipmentSlot.MAINHAND, source, commit, host -> {
                if (!(host.getItem() instanceof ModifiableWeapon weapon) || !unlocked(host)) return null;
                return new FittingExchange.Slot(installed(host), (updated, input) -> {
                    if (input.isEmpty()) updated.removeTagKey(tag);
                    else {
                        if (!accepts(input) || !((Parts) input.getItem()).canUse(host)) return false;
                        weapon.setParts(updated, tag, ForgeRegistries.ITEMS.getKey(input.getItem()).toString());
                    }
                    return true;
                });
            });
        }
    }
}
