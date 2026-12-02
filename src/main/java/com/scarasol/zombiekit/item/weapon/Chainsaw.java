package com.scarasol.zombiekit.item.weapon;

import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.item.Battery;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class Chainsaw extends Item {
    public Chainsaw(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack itemstack, Level world, List<Component> list, TooltipFlag flag) {
        super.appendHoverText(itemstack, world, list, flag);
        list.add(Component.translatable("item.zombiekit.chainsaw.description_1"));
        list.add(Component.translatable("item.zombiekit.chainsaw.description_2"));
        list.add(Battery.energyText(getBattery(itemstack)));
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return Battery.createProvider(() -> Battery.getEnergy(getBattery(stack)), energy -> setEnergy(stack, energy), false);
    }

    private ItemStack getBattery(ItemStack itemStack) {
        CompoundTag tag = itemStack.getTag();
        if (tag != null && tag.contains("Battery")) {
            ItemStack battery = ItemStack.of(tag.getCompound("Battery"));
            if (battery.is(ZombieKitItems.BATTERY.get()))
                return battery;
        }
        return new ItemStack(ZombieKitItems.BATTERY.get());
    }

    private void setBattery(ItemStack itemStack, ItemStack battery) {
        itemStack.getOrCreateTag().put("Battery", battery.save(new CompoundTag()));
    }

    private void setEnergy(ItemStack itemStack, int energy) {
        ItemStack battery = getBattery(itemStack);
        Battery.setEnergy(battery, energy);
        setBattery(itemStack, battery);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Battery.energyBar(getBattery(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x35C96F;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (!world.isClientSide()) {
            if (!itemStack.getOrCreateTag().getBoolean("Enabled")){
                if (player.isShiftKeyDown()){
                    InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    ItemStack itemOther = player.getItemInHand(otherHand);
                    if (itemOther.is(ZombieKitItems.BATTERY.get())){
                        ItemStack oldBattery = getBattery(itemStack);
                        setBattery(itemStack, itemOther.copy());
                        player.setItemInHand(otherHand, oldBattery);
                        player.getCooldowns().addCooldown(itemStack.getItem(), 140);
                        return new InteractionResultHolder(InteractionResult.PASS, itemStack);
                    }
                }else if (Battery.getEnergy(getBattery(itemStack)) < CommonConfig.CHAINSAW_POWER.get()){
                    world.playSound(null, player.getX(), player.getY(), player.getZ(), ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("zombiekit:chainsaw_start_failed")), SoundSource.PLAYERS, 1, 1);
                    return new InteractionResultHolder(InteractionResult.PASS, itemStack);
                }else {
                    itemStack.getOrCreateTag().putBoolean("Enabled", true);
                    itemStack.getOrCreateTag().putInt("CustomModelData", 1);
                }
            }else if (player.isShiftKeyDown()){
                itemStack.getOrCreateTag().putBoolean("Enabled", false);
                itemStack.getOrCreateTag().putInt("CustomModelData", 0);
            }else {
                player.startUsingItem(hand);
            }
        }
        return new InteractionResultHolder(InteractionResult.SUCCESS, itemStack);
    }

    @Override
    public void inventoryTick(ItemStack itemstack, Level world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(itemstack, world, entity, slot, selected);
        if (entity instanceof LivingEntity livingEntity){
            ItemStack offHandItem = livingEntity.getOffhandItem();
            if ((selected || offHandItem == itemstack) && itemstack.getOrCreateTag().getBoolean("Enabled")){
                if (world.getGameTime() % 10 == 0){
                    if (livingEntity.isUsingItem() && livingEntity.getUseItem().is(ZombieKitItems.CHAINSAW.get())){
                        world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("zombiekit:chainsaw_attack")), SoundSource.PLAYERS, 0.6f, 1);
                    }else {
                        world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("zombiekit:chainsaw_idle")), SoundSource.PLAYERS, 0.3f, 1);
                    }
                }
                if (!world.isClientSide() && livingEntity instanceof Player player && !player.getAbilities().instabuild){
                    int energy = Battery.getEnergy(getBattery(itemstack));
                    int cost = CommonConfig.CHAINSAW_POWER.get();
                    if (energy >= cost)
                        setEnergy(itemstack, energy - cost);
                    else {
                        itemstack.getOrCreateTag().putBoolean("Enabled", false);
                        itemstack.getOrCreateTag().putInt("CustomModelData", 0);
                        if (livingEntity.getUseItem() == itemstack)
                            livingEntity.stopUsingItem();
                    }
                }
            }
            if (!world.isClientSide && !itemstack.getOrCreateTag().getBoolean("Enabled") && itemstack.getOrCreateTag().getInt("CustomModelData") != 0)
                itemstack.getOrCreateTag().putInt("CustomModelData", 0);
        }
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack itemStack, int duration) {
        if (!itemStack.getOrCreateTag().getBoolean("Enabled"))
            return;
        double x = livingEntity.getX();
        double y = livingEntity.getY();
        double z = livingEntity.getZ();
        Vec3 vec = livingEntity.getViewVector(1);
        Vec3 _center;
        if (vec.y < 0){
            _center = new Vec3(x + vec.x * 1.5, y + vec.y * 0.5, z + vec.z * 1.5);
        }else {
            _center = new Vec3(x + vec.x * 1.5, y + vec.y + 1, z + vec.z * 1.5);
        }
        List<Entity> _entfound = level.getEntitiesOfClass(Entity.class, new AABB(_center, _center).inflate(0.9d), e -> true).stream().sorted(Comparator.comparingDouble(_entcnd -> _entcnd.distanceToSqr(_center))).collect(Collectors.toList());
        for (Entity entityiterator : _entfound) {
            if (!livingEntity.equals(entityiterator)){
                entityiterator.invulnerableTime = 0;
                entityiterator.getPersistentData().putBoolean("CancelKnockback", true);
                entityiterator.hurt(livingEntity.level().damageSources().mobAttack(livingEntity), CommonConfig.CHAINSAW_DAMAGE.get().floatValue());
            }
        }
    }

    @Override
    public UseAnim getUseAnimation(ItemStack itemstack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack itemstack) {
        return 72000;
    }
}
