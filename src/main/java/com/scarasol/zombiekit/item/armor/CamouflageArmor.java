package com.scarasol.zombiekit.item.armor;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

public abstract class CamouflageArmor extends ArmorItem {

    public CamouflageArmor(ArmorMaterial armorMaterial, Type equipmentSlot, Properties properties) {
        super(armorMaterial, equipmentSlot, properties);
    }

    public int getCamouflage(ItemStack armor) {
        return armor.hasTag() ? armor.getTag().getInt(Camouflage.COLOR_TAG) : 0;
    }

}
