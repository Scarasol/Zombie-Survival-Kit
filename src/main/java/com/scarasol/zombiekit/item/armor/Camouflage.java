package com.scarasol.zombiekit.item.armor;

import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;
import java.util.function.Supplier;

/** 迷彩序号对应防具 NBT，每种颜色使用自己的染料。 */
public enum Camouflage {
    STANDARD(ZombieKitItems.STANDARD_DYE),
    DESERT(ZombieKitItems.DESERT_CAMOUFLAGE_DYE),
    FOREST(ZombieKitItems.FOREST_CAMOUFLAGE_DYE),
    SNOW(ZombieKitItems.SNOW_CAMOUFLAGE_DYE),
    UNIVERSAL(ZombieKitItems.UNIVERSAL_CAMOUFLAGE_DYE),
    BLACK(ZombieKitItems.BLACK_DYE);

    public static final String COLOR_TAG = "ZkCamouflage";
    public final String id = name().toLowerCase(Locale.ROOT);
    private final Supplier<Item> dye;
    Camouflage(Supplier<Item> dye) { this.dye = dye; }
    public Item dye() { return dye.get(); }
    public Component label() { return Component.translatable("armor.zombiekit.camo." + id); }
    public static Camouflage of(ItemStack stack) {
        int index = stack.getItem() instanceof TacticalArmor armor ? armor.getCamouflage(stack) : 0;
        return index >= 0 && index < PALETTE.length ? PALETTE[index] : STANDARD;
    }
    public void apply(ItemStack stack) {
        stack.getOrCreateTag().putInt(COLOR_TAG, ordinal());
    }

    private static final Camouflage[] PALETTE = values();
    public int count(Player player) { return player.getInventory().countItem(dye()); }

    public boolean spray(Player player, EquipmentSlot slot) {
        ItemStack host = player.getItemBySlot(slot);
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || !(host.getItem() instanceof TacticalArmor armor) || armor.getEquipmentSlot() != slot || of(host) == this) return false;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!inventory.getItem(i).is(dye())) continue;
            inventory.removeItem(i, 1);
            apply(host);
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
            return true;
        }
        return false;
    }
}
