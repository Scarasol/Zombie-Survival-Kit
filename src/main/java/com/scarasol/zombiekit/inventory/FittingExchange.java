package com.scarasol.zombiekit.inventory;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;
import java.util.function.Function;

/** 拆换一件配件，先确认背包能接收旧件，再一并提交。 */
public final class FittingExchange {
    /** tryReplace may modify the host copy; the inventory stack is read-only. */
    public record Slot(ItemStack installed, BiPredicate<ItemStack, ItemStack> tryReplace) {}

    public static boolean exchange(Player player, EquipmentSlot root, int source, boolean commit,
                                   Function<ItemStack, Slot> resolve) {
        if (player.isSpectator() || !player.isAlive()) return false;
        Inventory inventory = player.getInventory();
        if (source < -1 || source >= inventory.items.size()
                || (root == EquipmentSlot.MAINHAND && source == inventory.selected)) return false;
        ItemStack input = source < 0 ? ItemStack.EMPTY : inventory.items.get(source);
        if (source >= 0 && input.isEmpty()) return false;

        ItemStack host = player.getItemBySlot(root);
        Slot slot = resolve.apply(host);
        if (slot == null || (input.isEmpty() && slot.installed().isEmpty())) return false;
        ItemStack updated = host.copy();
        if (!slot.tryReplace().test(updated, input)) return false;
        return finish(player, inventory, root, updated, slot.installed(), source, commit);
    }

    private static boolean finish(Player player, Inventory inventory, EquipmentSlot root, ItemStack host,
                                  ItemStack previous, int source, boolean commit) {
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
