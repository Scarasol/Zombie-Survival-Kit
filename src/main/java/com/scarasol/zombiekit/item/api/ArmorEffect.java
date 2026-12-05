package com.scarasol.zombiekit.item.api;

import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Optional;

/** 配件按需实现的效果，每次调用携带具体的来源栈。 */
public interface ArmorEffect {
    default void appendTooltip(ItemStack stack, List<Component> lines, TooltipFlag flag) {}

    interface Damage extends ArmorEffect {
        boolean matches(LivingEntity wearer, DamageSource source, ItemStack stack, double incoming);
        /** Optional share of the pre-armor block roll. */
        default int blockWeight(ItemStack stack, float incoming) { return 0; }
        default double apply(LivingEntity wearer, DamageSource source, ItemStack stack, double incoming) { return incoming; }
        /** Called once for the portions handled by this effect, including a successful block. */
        default double durabilityCost(ArmorLoadout.Entry entry, List<ArmorLoadout.Entry> wearOrder, List<Hit> hits) { return 0; }

        record Hit(DamageSource source, double before, double after, boolean blocked) {}
    }
    interface Tick extends ArmorEffect {
        void tick(LivingEntity wearer, ItemStack stack);
    }
    interface Camouflage extends ArmorEffect {
        int camouflageScore(ItemStack stack);
    }
    interface Attributes extends ArmorEffect {
        void collect(ArmorLoadout.Path path, ItemStack stack, Multimap<Attribute, AttributeModifier> modifiers);
    }
    interface Action extends ArmorEffect {
        enum State { HIDDEN, DISABLED, ENABLED }
        ResourceLocation id();
        default State state(Player wearer, ItemStack stack) { return State.ENABLED; }
        default Optional<ResourceLocation> icon(ItemStack stack) { return Optional.empty(); }
        default Optional<Component> text(ItemStack stack) { return Optional.empty(); }
        default Component unavailableText(ItemStack stack) {
            return Component.translatable("armor.zombiekit.action_unavailable", stack.getHoverName());
        }
        void execute(ServerPlayer wearer, ItemStack stack);
    }
}
