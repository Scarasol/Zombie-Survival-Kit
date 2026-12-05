package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorAttachmentHost;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** 读写宿主的装配树，并按整套穿戴验证拆换。 */
public class ArmorLoadout {
    private static final String CONTENTS = "ZkArmorAttachments";
    public record Path(EquipmentSlot root, List<ResourceLocation> slots) {
        public Path {
            slots = List.copyOf(slots);
            if (!root.isArmor() || slots.isEmpty() || slots.size() > 2) throw new IllegalArgumentException("Invalid armor slot path");
        }
    }
    public record Entry(Path path, ArmorSlot slot, ItemStack stack) {}

    public static List<Entry> slots(LivingEntity wearer) {
        return slots(wearer, null, ItemStack.EMPTY);
    }
    private static List<Entry> slots(LivingEntity wearer, EquipmentSlot changed, ItemStack replacement) {
        List<Entry> result = new ArrayList<>();
        for (EquipmentSlot root : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            collect(result, root, root == changed ? replacement : wearer.getItemBySlot(root), List.of());
        return result;
    }
    public static void collect(List<Entry> entries, EquipmentSlot root, ItemStack host, List<ResourceLocation> parent) {
        if (parent.size() >= 2 || !(host.getItem() instanceof ArmorAttachmentHost provider)) return;
        for (ArmorSlot slot : provider.getSlots(host)) {
            List<ResourceLocation> keys = new ArrayList<>(parent);
            keys.add(slot.slotId());
            ItemStack stack = child(host, slot.slotId());
            entries.add(new Entry(new Path(root, keys), slot, stack));
            collect(entries, root, stack, keys);
        }
    }
    public static ItemStack child(ItemStack host, ResourceLocation slot) {
        CompoundTag tag = host.getTagElement(CONTENTS);
        return tag == null || !tag.contains(slot.toString(), 10) ? ItemStack.EMPTY : ItemStack.of(tag.getCompound(slot.toString()));
    }
    public static void write(ItemStack host, List<ResourceLocation> keys, ItemStack stack) {
        ResourceLocation key = keys.get(0);
        if (keys.size() > 1) {
            ItemStack parent = child(host, key);
            if (parent.isEmpty()) return;
            write(parent, keys.subList(1, keys.size()), stack);
            stack = parent;
        }
        CompoundTag tag = host.getOrCreateTagElement(CONTENTS);
        if (stack.isEmpty()) tag.remove(key.toString());
        else tag.put(key.toString(), stack.save(new CompoundTag()));
        if (tag.isEmpty()) host.removeTagKey(CONTENTS);
    }
    public static Set<ResourceLocation> locks(List<Entry> entries) {
        Set<ResourceLocation> locks = new HashSet<>();
        for (Entry entry : entries) if (entry.stack.getItem() instanceof ArmorAttachment part) locks.addAll(part.getLockedSlots());
        return locks;
    }

    public static boolean valid(List<Entry> entries) {
        Set<ResourceLocation> locks = locks(entries);
        for (Entry entry : entries) {
            if (entry.stack.isEmpty()) continue;
            if (locks.contains(entry.slot.slotId()) || !entry.slot.accepts().test(entry.stack) || !(entry.stack.getItem() instanceof ArmorAttachment)) return false;
            if (entry.path.slots.size() == 2 && entry.stack.getTagElement(CONTENTS) != null) return false;
        }
        return true;
    }

    public static boolean canWear(LivingEntity wearer, EquipmentSlot slot, ItemStack candidate) {
        return valid(slots(wearer, slot, candidate));
    }

    public static boolean hasAttachments(LivingEntity wearer) {
        for (ItemStack armor : wearer.getArmorSlots())
            if (armor.getTagElement(CONTENTS) != null) return true;
        return false;
    }

    /** source 为背包索引，-1 表示卸下。先模拟，再一次提交库存与宿主变更。 */
    public static boolean exchange(Player player, Path path, int source, boolean commit) {
        if (player.isSpectator() || !player.isAlive()) return false;
        Inventory inventory = player.getInventory();
        if (source < -1 || source >= inventory.items.size()) return false;
        List<Entry> entries = slots(player);
        Entry target = entries.stream().filter(e -> e.path.equals(path)).findFirst().orElse(null);
        if (target == null) return false;
        ItemStack input = source < 0 ? ItemStack.EMPTY : inventory.items.get(source);
        if (source >= 0 && (input.isEmpty() || !(input.getItem() instanceof ArmorAttachment) || !target.slot.accepts().test(input))) return false;
        if (input.isEmpty() && target.stack.isEmpty()) return false;
        ItemStack host = player.getItemBySlot(path.root).copy();
        write(host, path.slots, input.copyWithCount(1));
        if (!valid(slots(player, path.root, host))) return false;
        int destination = -1;
        if (!target.stack.isEmpty()) {
            for (int i = 0; i < inventory.items.size(); i++) {
                ItemStack existing = inventory.items.get(i);
                int count = existing.getCount() - (i == source ? 1 : 0);
                if (count == 0 || (ItemStack.isSameItemSameTags(existing, target.stack) && count < existing.getMaxStackSize())) {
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
                if (existing.isEmpty()) inventory.setItem(destination, target.stack);
                else existing.grow(1);
            }
            player.setItemSlot(path.root, host);
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return true;
    }
}
