package com.scarasol.zombiekit.item.api;

import com.scarasol.zombiekit.item.armor.attachment.ArmorSlot;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/** 防具或配件提供的直接子槽，按界面展示顺序排列。 */
public interface ArmorAttachmentHost {
    List<ArmorSlot> getSlots(ItemStack host);
}
