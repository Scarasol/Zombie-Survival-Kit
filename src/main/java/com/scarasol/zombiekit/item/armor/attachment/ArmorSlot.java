package com.scarasol.zombiekit.item.armor.attachment;

import net.minecraft.resources.ResourceLocation;
import com.scarasol.zombiekit.item.api.ArmorAttachment;
import net.minecraft.world.item.ItemStack;
import java.util.function.Predicate;

/** slotId 是安装位，partId 是身体分组。 */
public record ArmorSlot(ResourceLocation slotId, ResourceLocation partId, Predicate<ItemStack> accepts) {
    public static ResourceLocation id(String name) { return new ResourceLocation("zombiekit", name); }
    private static ArmorSlot slot(String name, String group) {
        ResourceLocation id = id(name);
        return new ArmorSlot(id, id(group), stack -> stack.getItem() instanceof ArmorAttachment part && part.fits(id));
    }
    public static final ArmorSlot MASK = slot("face_mask", "head");
    /** 面屏、夜视仪和热成像仪共用盔前安装位。 */
    public static final ArmorSlot FRONT = slot("helmet_front", "head");
    public static final ArmorSlot LAMP = slot("helmet_side", "head");
    public static final ArmorSlot VEST = slot("vest", "torso");
    public static final ArmorSlot PLATE = slot("plate", "torso");
    public static final ArmorSlot ARMS = slot("arm_guard", "upper_limbs");
    public static final ArmorSlot LEGS = slot("leg_guard", "lower_limbs");
}
