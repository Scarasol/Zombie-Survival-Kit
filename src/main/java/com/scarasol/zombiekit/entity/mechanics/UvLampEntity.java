package com.scarasol.zombiekit.entity.mechanics;

import com.scarasol.zombiekit.api.ThermalRegion;
import com.scarasol.zombiekit.api.ThermalRegionProvider;
import net.minecraft.resources.ResourceLocation;

import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.zombiekit.api.UvLampLevel;
import com.scarasol.zombiekit.energy.DeviceEnergyStorage;
import com.scarasol.zombiekit.init.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PlayMessages;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;

public class UvLampEntity extends Mechanics implements GeoEntity, ThermalRegionProvider {
    public static final ResourceLocation LAMP = ThermalRegion.id("lamp");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public Iterable<ThermalRegion> getThermalRegions() {
        float heat = isLightswitch() && isAlive() ? 1.0f : 0;
        return java.util.List.of(new ThermalRegion(LAMP, heat));
    }

    public static final EntityDataAccessor<Boolean> hasBattery = SynchedEntityData.defineId(UvLampEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Integer> power =SynchedEntityData.defineId(UvLampEntity.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Boolean> lightswitch =SynchedEntityData.defineId(UvLampEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int RANGE = 6;
    public static final int REPEL_RANGE = RANGE + 7;
    private int time;
    private boolean enabled;
    private ItemStack battery = ItemStack.EMPTY;
    private final DeviceEnergyStorage energyStorage = new DeviceEnergyStorage(com.scarasol.zombiekit.config.CommonConfig.LAMP_CAPACITY::get, this::updatePower);
    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);

    public UvLampEntity(EntityType<? extends Mechanics> type, Level world) {
        super(type, world);
    }

    public UvLampEntity(PlayMessages.SpawnEntity packet, Level world) {
        this(ZombieKitEntities.UV_LAMP.get(), world);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(hasBattery, false);
        this.entityData.define(power, 0);
        this.entityData.define(lightswitch, false);

    }

    public boolean isHasBattery() {
        return entityData.get(hasBattery);
    }

    public void setHasBattery(boolean hasBattery) {
        entityData.set(UvLampEntity.hasBattery, hasBattery);
    }

    public int getPower() {
        return entityData.get(power);
    }

    public void setPower(int power) {
        entityData.set(UvLampEntity.power, power);
    }

    public boolean isLightswitch() {
        return entityData.get(lightswitch);
    }

    public void setLightswitch(boolean lightswitch) {
        entityData.set(UvLampEntity.lightswitch, lightswitch);
    }

    public void popBattery(){
        if (level().isClientSide || battery.isEmpty())
            return;
        ItemStack itemStack = battery;
        battery = ItemStack.EMPTY;
        ItemEntity itemEntity = new ItemEntity(level(), getX(), getY(), getZ(), itemStack);
        itemEntity.setPickUpDelay(10);
        level().addFreshEntity(itemEntity);
        setHasBattery(false);
        updatePower();
    }

    private void updatePower() {
        if (!level().isClientSide)
            setPower(energyStorage.getPercentage(battery));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
        if (isAlive() && capability == ForgeCapabilities.ENERGY)
            return energyCapability.cast();
        return super.getCapability(capability, facing);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        energyCapability = LazyOptional.of(() -> energyStorage);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        Level level = this.level();
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        if (!isHasBattery() && player.getOffhandItem().getItem() == ZombieKitItems.WRENCH.get() && player.getMainHandItem().getItem() == ZombieKitItems.BATTERY.get()){
            battery = player.getMainHandItem().copy();
            battery.setCount(1);
            setHasBattery(true);
            updatePower();
            if (!player.isCreative()){
                player.getMainHandItem().shrink(1);
            }
            return InteractionResult.SUCCESS;
        }else if (isHasBattery() && player.getOffhandItem().getItem() == ZombieKitItems.WRENCH.get()){
            popBattery();
            return InteractionResult.SUCCESS;
        }else if (player.getMainHandItem().getItem() == ZombieKitItems.WRENCH.get()){
            if (isHasBattery())
                popBattery();
            ItemStack itemStack = new ItemStack(ZombieKitItems.UV_LAMP.get(), 1);
            itemStack.setDamageValue(20 - Mth.floor(getHealth()));
            ItemEntity itemEntity = new ItemEntity(level, getX(), getY(), getZ(), itemStack);
            itemEntity.setPickUpDelay(10);
            level.addFreshEntity(itemEntity);
            if (level instanceof UvLampLevel uvLampLevel)
                uvLampLevel.getUvLampManager().remove(this);
            this.discard();
            return InteractionResult.SUCCESS;
        }else {
            enabled = !enabled;
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof UvLampLevel uvLampLevel) {
            uvLampLevel.getUvLampManager().remove(this);
        }
        if (isHasBattery()){
            popBattery();
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        super.readAdditionalSaveData(compoundTag);
        energyStorage.load(compoundTag);
        battery = ItemStack.of(compoundTag.getCompound("Battery"));
        setHasBattery(!battery.isEmpty());
        enabled = compoundTag.getBoolean("Enabled");
        setLightswitch(false);
        updatePower();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compoundTag) {
        super.addAdditionalSaveData(compoundTag);
        energyStorage.save(compoundTag);
        if (!battery.isEmpty())
            compoundTag.put("Battery", battery.save(new CompoundTag()));
        compoundTag.putBoolean("Enabled", enabled);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.onGround())
            setNoAi(true);
        if (level() instanceof UvLampLevel uvLampLevel) {
            if (!level().isClientSide) {
                boolean working = isAlive() && enabled && energyStorage.consume(com.scarasol.zombiekit.config.CommonConfig.LAMP_POWER.get(), battery);
                if (isLightswitch() != working) {
                    setLightswitch(working);
                    level().playSound(null, getOnPos(), ZombieKitSounds.turn_on.get(), SoundSource.NEUTRAL, 1, 1);
                }
                if (working) {
                    time = (time + 1) % 5;
                    if (time == 0)
                        searchUndead();
                }
            }
            uvLampLevel.getUvLampManager().update(this);
        }

    }

    public void searchUndead(){
        Vec3 _center = new Vec3(getX(), getY(), getZ());
            List<Mob> entFound = new ArrayList<>(level().getEntitiesOfClass(Mob.class, new AABB(_center, _center).inflate(REPEL_RANGE, 4, REPEL_RANGE), e -> true));
        for (Mob entityIterator : entFound) {
            if (entityIterator.getMobType() == MobType.UNDEAD || CommonConfig.findIndex(ForgeRegistries.ENTITY_TYPES.getKey(entityIterator.getType()).toString(), CommonConfig.INFECTION_SOURCE_MOB.get()) != -1){
                if (entityIterator.getType().is(ZombieKitTags.UV_RESISTANCE) || !entityIterator.hasLineOfSight(this))
                    continue;
                if (com.scarasol.zombiekit.config.CommonConfig.HIGH_PERFORMANCE_MODE.get()){
                    entityIterator.addEffect(new MobEffectInstance(SonaMobEffects.IGNITION.get(), 20, 2, false, false));
                }
                entityIterator.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 1, false, false));
                entityIterator.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 1, false, false));
                entityIterator.addEffect(new MobEffectInstance(SonaMobEffects.FRAGILITY.get(), 20, 2, false, false));
                if (entityIterator.getTarget() == null || !entityIterator.getTarget().isAlive() || entityIterator.getType().is(ZombieKitTags.UV_NONRESISTANCE)){
                    entityIterator.setTarget(null);
                    BlockPos blockPos = entityIterator.getOnPos();
                    BlockPos uvPos = getOnPos();
                    BlockPos newPos = blockPos.offset(blockPos.getX() - uvPos.getX(), blockPos.getY() - uvPos.getY(), blockPos.getZ() - uvPos.getZ());
                    entityIterator.getNavigation().stop();
                    entityIterator.getNavigation().moveTo(newPos.getX(), newPos.getY(), newPos.getZ(), 1);
                }
            }
        }
    }


    public static AttributeSupplier.Builder createAttributes() {
        AttributeSupplier.Builder builder = Mob.createMobAttributes();
        builder = builder.add(Attributes.MOVEMENT_SPEED, 0);
        builder = builder.add(Attributes.MAX_HEALTH, 20);
        builder = builder.add(Attributes.ARMOR, 10);
        builder = builder.add(Attributes.ATTACK_DAMAGE, 0);
        builder = builder.add(Attributes.FOLLOW_RANGE, 16);
        builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1);
        return builder;
    }



}
