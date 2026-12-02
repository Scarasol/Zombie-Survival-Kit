package com.scarasol.zombiekit.item;

import com.scarasol.zombiekit.config.CommonConfig;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class Battery extends Item {

    public Battery(Properties properties) {
        super(properties);
    }

    public static int getEnergy(ItemStack itemStack) {
        CompoundTag tag = itemStack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(tag.getInt("Energy"), CommonConfig.BATTERY_CAPACITY.get()));
    }

    public static void setEnergy(ItemStack itemStack, int energy) {
        itemStack.getOrCreateTag().putInt("Energy", Math.max(0, Math.min(energy, CommonConfig.BATTERY_CAPACITY.get())));
    }

    public static ICapabilityProvider createProvider(ItemStack itemStack, boolean canExtract) {
        return createProvider(() -> getEnergy(itemStack), energy -> setEnergy(itemStack, energy), canExtract);
    }

    public static ICapabilityProvider createProvider(IntSupplier energyGetter, IntConsumer energySetter, boolean canExtract) {
        LazyOptional<IEnergyStorage> storage = LazyOptional.of(() -> new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                int received = Math.min(Math.min(Math.max(0, maxReceive), CommonConfig.BATTERY_TRANSFER.get()), getMaxEnergyStored() - getEnergyStored());
                if (!simulate && received > 0)
                    energySetter.accept(getEnergyStored() + received);
                return received;
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {
                if (!canExtract)
                    return 0;
                int extracted = Math.min(Math.min(Math.max(0, maxExtract), CommonConfig.BATTERY_TRANSFER.get()), getEnergyStored());
                if (!simulate && extracted > 0)
                    energySetter.accept(getEnergyStored() - extracted);
                return extracted;
            }

            @Override
            public int getEnergyStored() {
                return energyGetter.getAsInt();
            }

            @Override
            public int getMaxEnergyStored() {
                return CommonConfig.BATTERY_CAPACITY.get();
            }

            @Override
            public boolean canExtract() {
                return canExtract;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        });
        return new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
                return capability == ForgeCapabilities.ENERGY ? storage.cast() : LazyOptional.empty();
            }
        };
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return createProvider(stack, true);
    }

    public static Component energyText(ItemStack itemStack) {
        int energy = getEnergy(itemStack);
        int capacity = CommonConfig.BATTERY_CAPACITY.get();
        return Component.translatable("zombiekit.energy.item", energy, capacity, (int) ((long) energy * 100 / capacity));
    }

    public static int energyBar(ItemStack itemStack) {
        return (int) Math.round(13.0 * getEnergy(itemStack) / CommonConfig.BATTERY_CAPACITY.get());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return energyBar(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x35C96F;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
        super.appendHoverText(itemStack, level, list, flag);
        list.add(energyText(itemStack));
    }
}
