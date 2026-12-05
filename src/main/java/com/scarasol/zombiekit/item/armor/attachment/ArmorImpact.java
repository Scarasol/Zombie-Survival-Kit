package com.scarasol.zombiekit.item.armor.attachment;

import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Collects attachment callbacks and settles durability once per impact. */
public class ArmorImpact {
    private static final String FRACTIONAL_WEAR = "ZkPlateWear";
    private static final ThreadLocal<Scope> ACTIVE = new ThreadLocal<>();

    private final LivingEntity wearer;
    private final List<Effect> effects = new ArrayList<>();
    private final Set<DamageSource> resolvedSources = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<EquipmentSlot> protectedSlots = EnumSet.noneOf(EquipmentSlot.class);
    private final Map<ItemStack, BrokenHost> brokenHosts = new IdentityHashMap<>();
    private boolean finished;

    public ArmorImpact(LivingEntity wearer) {
        this.wearer = wearer;
        for (ArmorLoadout.Entry entry : ArmorLoadout.slots(wearer)) {
            if (!(entry.stack().getItem() instanceof ArmorAttachment part)) continue;
            ItemStack host = wearer.getItemBySlot(entry.path().root());
            for (ArmorEffect effect : part.getEffects(entry.stack())) {
                if (effect instanceof ArmorEffect.Damage damage) {
                    effects.add(new Effect(entry, part, damage, host, new ArrayList<>()));
                }
            }
        }
    }

    private static boolean canResolve(LivingEntity wearer) {
        return !wearer.level().isClientSide() && ArmorLoadout.hasAttachments(wearer);
    }

    public static void resolve(Entity target, DamageSource normal, DamageSource piercing,
                               float normalDamage, float piercingDamage, Runnable attack) {
        if (!(target instanceof LivingEntity wearer) || !canResolve(wearer)) {
            attack.run();
            return;
        }
        ArmorImpact impact = new ArmorImpact(wearer);
        try {
            impact.withSources(normal, piercing, () -> {
                attack.run();
                return null;
            });
        } finally {
            impact.recordLethalRemainder(normal, normalDamage);
            impact.recordLethalRemainder(piercing, piercingDamage);
            impact.finish();
        }
    }

    public static void resolveSingle(LivingEntity wearer, DamageSource source, Runnable attack) {
        if (matchingImpact(wearer, source) != null || !canResolve(wearer)) {
            attack.run();
            return;
        }
        ArmorImpact impact = new ArmorImpact(wearer);
        try {
            impact.withSources(source, null, () -> {
                attack.run();
                return null;
            });
        } finally {
            impact.finish();
        }
    }

    public <T> T withSources(DamageSource first, DamageSource second, Supplier<T> attack) {
        Scope previous = ACTIVE.get();
        ACTIVE.set(new Scope(this, first, second));
        try {
            return attack.get();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    private static ArmorImpact matchingImpact(LivingEntity wearer, DamageSource source) {
        Scope scope = ACTIVE.get();
        return source != null && scope != null && scope.impact.wearer == wearer
                && (source == scope.first || source == scope.second) ? scope.impact : null;
    }

    public static boolean tryBlock(LivingEntity wearer, DamageSource source, float amount) {
        if (!canResolve(wearer) || !validDamage(amount)) return false;
        ArmorImpact impact = new ArmorImpact(wearer);
        List<Block> blocks = new ArrayList<>();
        for (Effect effect : impact.effects) {
            if (!effect.damage.matches(wearer, source, effect.entry.stack(), amount)) continue;
            int weight = Math.min(100, effect.damage.blockWeight(effect.entry.stack(), amount));
            if (weight > 0) blocks.add(new Block(effect, weight));
        }
        int total = blocks.stream().mapToInt(Block::weight).sum();
        if (total == 0) return false;
        int roll = wearer.getRandom().nextInt(Math.max(100, total));
        for (Block candidate : blocks) {
            roll -= candidate.weight;
            if (roll < 0) {
                impact.record(candidate.effect, new ArmorEffect.Damage.Hit(source, amount, 0, true));
                impact.finish();
                return true;
            }
        }
        return false;
    }

    public static float apply(LivingEntity wearer, DamageSource source, float amount) {
        if (!validDamage(amount)) return amount;
        ArmorImpact impact = matchingImpact(wearer, source);
        if (impact != null) return impact.apply(source, amount);
        if (!canResolve(wearer)) return amount;
        impact = new ArmorImpact(wearer);
        float remaining = impact.apply(source, amount);
        impact.finish();
        return remaining;
    }

    private float apply(DamageSource source, float amount) {
        resolvedSources.add(source);
        double remaining = amount;
        for (Effect effect : effects) {
            if (!effect.damage.matches(wearer, source, effect.entry.stack(), remaining)) continue;
            double after = effect.damage.apply(wearer, source, effect.entry.stack(), remaining);
            if (!Double.isFinite(after)) after = remaining;
            after = Math.max(0, Math.min(Float.MAX_VALUE, after));
            record(effect, new ArmorEffect.Damage.Hit(source, remaining, after, false));
            remaining = after;
        }
        return (float) remaining;
    }

    private void record(Effect effect, ArmorEffect.Damage.Hit hit) {
        effect.hits.add(hit);
        if (effect.part.absorbsArmorWear(effect.entry.stack())) protectedSlots.add(effect.entry.path().root());
    }

    public static boolean absorbsArmorWear(LivingEntity wearer, EquipmentSlot slot, DamageSource source) {
        ArmorImpact impact = matchingImpact(wearer, source);
        return impact != null && impact.protectedSlots.contains(slot);
    }

    public void recordLethalRemainder(DamageSource source, float amount) {
        // A split hit can lose its second vanilla damage call when the first one kills.
        if (source != null && wearer.isDeadOrDying() && effects.stream().anyMatch(effect -> !effect.hits.isEmpty())
                && !resolvedSources.contains(source) && validDamage(amount)) apply(source, amount);
    }

    private static boolean validDamage(float amount) {
        return amount > 0 && Float.isFinite(amount);
    }

    public void finish() {
        if (finished) return;
        finished = true;
        try {
            List<Effect> applied = effects.stream().filter(effect -> !effect.hits.isEmpty()).toList();
            List<ArmorLoadout.Entry> wearOrder = new ArrayList<>(applied.stream().map(Effect::entry).distinct().toList());
            if (wearOrder.size() > 1) Collections.shuffle(wearOrder, new Random(wearer.getRandom().nextLong()));
            wearOrder = List.copyOf(wearOrder);
            Map<ArmorLoadout.Path, Wear> costs = new LinkedHashMap<>();
            for (Effect effect : applied) {
                double cost = effect.damage.durabilityCost(effect.entry, wearOrder, List.copyOf(effect.hits));
                if (!(cost > 0) || !Double.isFinite(cost)) continue;
                costs.merge(effect.entry.path(), new Wear(effect, cost),
                        (first, next) -> new Wear(first.effect, first.cost + next.cost));
            }
            costs.values().stream().sorted(Comparator.comparingInt(wear -> -wear.effect.entry.path().slots().size()))
                    .forEach(this::applyWear);
        } finally {
            for (BrokenHost host : brokenHosts.values()) host.returnAttachments.accept(host.stack);
        }
    }

    private void applyWear(Wear wear) {
        if (wearer instanceof Player player && player.getAbilities().instabuild) return;
        Effect effect = wear.effect;
        ArmorLoadout.Path path = effect.entry.path();
        BrokenHost broken = brokenHosts.get(effect.host);
        ItemStack host = broken == null ? effect.host : broken.stack;
        ItemStack equipped = wearer.getItemBySlot(path.root());
        if (broken == null && equipped != host && (!wearer.isDeadOrDying() || !equipped.isEmpty() || host.isEmpty())) return;
        ItemStack stack = host;
        for (ResourceLocation slot : path.slots()) stack = ArmorLoadout.child(stack, slot);
        if (!stack.isDamageableItem() || !ItemStack.isSameItem(stack, effect.entry.stack())) return;

        double pending = wear.cost + (stack.hasTag() ? stack.getTag().getDouble(FRACTIONAL_WEAR) : 0);
        double whole = Math.floor(pending + 1e-9);
        double remainder = pending - whole;
        if (remainder > 1e-9) stack.getOrCreateTag().putDouble(FRACTIONAL_WEAR, remainder);
        else stack.removeTagKey(FRACTIONAL_WEAR);
        if (whole > 0) stack.hurtAndBreak((int) Math.min(whole, stack.getMaxDamage()), wearer, entity -> {});
        ArmorLoadout.write(host, path.slots(), stack);
    }

    public static boolean deferHostReturn(LivingEntity wearer, ItemStack host, Consumer<ItemStack> returnAttachments) {
        Scope scope = ACTIVE.get();
        if (scope == null || scope.impact.wearer != wearer) return false;
        ArmorImpact impact = scope.impact;
        if (impact.finished || impact.brokenHosts.containsKey(host)
                || impact.effects.stream().noneMatch(effect -> effect.host == host && !effect.hits.isEmpty())) return false;
        impact.brokenHosts.put(host, new BrokenHost(host.copy(), returnAttachments));
        return true;
    }

    private record Scope(ArmorImpact impact, DamageSource first, DamageSource second) {}
    private record BrokenHost(ItemStack stack, Consumer<ItemStack> returnAttachments) {}
    private record Block(Effect effect, int weight) {}
    private record Wear(Effect effect, double cost) {}
    private record Effect(ArmorLoadout.Entry entry, ArmorAttachment part, ArmorEffect.Damage damage,
                          ItemStack host, List<ArmorEffect.Damage.Hit> hits) {}
}
