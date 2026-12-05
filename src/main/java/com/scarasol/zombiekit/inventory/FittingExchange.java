package com.scarasol.zombiekit.inventory;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 拆换一件配件，先确认背包能接收旧件，再一并提交。 */
public final class FittingExchange {
    public static boolean finish(Player player, EquipmentSlot root, ItemStack host, ItemStack previous,
                                 int source, boolean commit) {
        Inventory inventory = player.getInventory();
        int destination = -1;
        if (!previous.isEmpty()) {
            for (int i = 0; i < inventory.items.size(); i++) {
                ItemStack existing = inventory.items.get(i);
                int count = existing.getCount() - (i == source ? 1 : 0);
                if (count == 0 || (ItemStack.isSameItemSameTags(existing, previous) && count < existing.getMaxStackSize())) {
                    destination = i;
                    break;
                }
            }
            if (destination < 0) return false;
        }
        if (commit) {
            if (source >= 0) inventory.removeItem(source, 1);
            if (destination >= 0) {
                ItemStack existing = inventory.items.get(destination);
                if (existing.isEmpty()) inventory.setItem(destination, previous);
                else existing.grow(1);
            }
            player.setItemSlot(root, host);
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return true;
    }
}
