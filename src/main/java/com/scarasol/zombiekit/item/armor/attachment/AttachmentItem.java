package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.item.api.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** ZK 内置配件，安装条件、锁槽和子槽在物品注册时指定。 */
public class AttachmentItem extends Item implements ArmorAttachment, ArmorAttachmentHost {
    private final ResourceLocation slot;
    private final List<ArmorSlot> children;
    private final Set<ResourceLocation> locks;
    private final List<ArmorEffect> effects;
    private final boolean absorbsArmorWear;
    private final Supplier<Item> repairMaterial;

    public AttachmentItem(Properties properties, ArmorSlot slot, List<ArmorSlot> children, Set<ResourceLocation> locks, ArmorEffect... effects) {
        this(properties, slot, children, locks, false, effects);
    }

    public AttachmentItem(Properties properties, ArmorSlot slot, List<ArmorSlot> children, Set<ResourceLocation> locks,
                          boolean absorbsArmorWear, ArmorEffect... effects) {
        this(properties, slot, children, locks, absorbsArmorWear, null, effects);
    }

    public AttachmentItem(Properties properties, ArmorSlot slot, List<ArmorSlot> children, Set<ResourceLocation> locks,
                          boolean absorbsArmorWear, @Nullable Supplier<Item> repairMaterial, ArmorEffect... effects) {
        super(properties);
        this.slot = slot.slotId();
        this.children = List.copyOf(children);
        this.locks = Set.copyOf(locks);
        this.effects = List.of(effects);
        this.absorbsArmorWear = absorbsArmorWear;
        this.repairMaterial = repairMaterial;
    }

    public boolean fits(ResourceLocation id) { return slot.equals(id); }
    public List<ArmorSlot> getSlots(ItemStack host) { return children; }
    public Set<ResourceLocation> getLockedSlots() { return locks; }
    public List<ArmorEffect> getEffects(ItemStack stack) { return effects; }
    @Override
    public boolean absorbsArmorWear(ItemStack stack) { return absorbsArmorWear; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return (repairMaterial != null && material.is(repairMaterial.get())) || super.isValidRepairItem(stack, material);
    }
}
