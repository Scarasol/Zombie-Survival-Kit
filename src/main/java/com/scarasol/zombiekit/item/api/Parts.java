package com.scarasol.zombiekit.item.api;

import com.scarasol.zombiekit.inventory.FittingExchange;
import com.scarasol.zombiekit.item.weapon.parts.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
            Inventory inventory = player.getInventory();
            ItemStack host = player.getMainHandItem();
            if (!(host.getItem() instanceof ModifiableWeapon weapon) || !unlocked(host) || player.isSpectator()
                    || !player.isAlive() || source < -1 || source >= inventory.items.size() || source == inventory.selected) return false;
            ItemStack previous = installed(host);
            ItemStack updated = host.copy();
            if (source == -1) {
                if (previous.isEmpty()) return false;
                updated.removeTagKey(tag);
            } else {
                ItemStack input = inventory.getItem(source);
                if (!accepts(input) || !((Parts)input.getItem()).canUse(host)) return false;
                weapon.setParts(updated, tag, net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(input.getItem()).toString());
            }
            return FittingExchange.finish(player, EquipmentSlot.MAINHAND, updated, previous, source, commit);
        }
    }
}
