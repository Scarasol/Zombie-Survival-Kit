package com.scarasol.zombiekit.energy;

import com.scarasol.zombiekit.config.CommonConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.function.IntSupplier;

public class DeviceEnergyStorage implements IEnergyStorage {

    private final IntSupplier capacity;
    private final IntSupplier receiveRate;
    private final Runnable onChanged;
    private int energy;

    public DeviceEnergyStorage(IntSupplier capacity, Runnable onChanged) {
        this(capacity, CommonConfig.DEVICE_TRANSFER::get, onChanged);
    }

    public DeviceEnergyStorage(IntSupplier capacity, IntSupplier receiveRate, Runnable onChanged) {
        this.capacity = capacity;
        this.receiveRate = receiveRate;
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = Math.min(Math.min(Math.max(0, maxReceive), receiveRate.getAsInt()), getMaxEnergyStored() - getEnergyStored());
        if (!simulate && received > 0) {
            energy = getEnergyStored() + received;
            onChanged.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return Math.max(0, Math.min(energy, getMaxEnergyStored()));
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity.getAsInt();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    public boolean consume(int amount, ItemStack battery) {
        int stored = getEnergyStored();
        int fromBattery = Math.max(0, amount - stored);
        if (fromBattery > 0) {
            IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
            if (storage == null || storage.extractEnergy(fromBattery, true) != fromBattery)
                return false;
            if (storage.extractEnergy(fromBattery, false) != fromBattery)
                return false;
        }
        energy = Math.max(0, stored - amount);
        onChanged.run();
        return true;
    }

    public int chargeBattery(ItemStack battery, int amount) {
        IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (storage == null)
            return 0;
        int transferred = storage.receiveEnergy(Math.min(amount, getEnergyStored()), false);
        if (transferred > 0) {
            energy = getEnergyStored() - transferred;
            onChanged.run();
        }
        return transferred;
    }

    public int getPercentage(ItemStack battery) {
        IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        long stored = getEnergyStored();
        long max = getMaxEnergyStored();
        if (storage != null) {
            stored += storage.getEnergyStored();
            max += storage.getMaxEnergyStored();
        }
        return (int) (stored * 100 / max);
    }

    public void load(CompoundTag compoundTag) {
        energy = Math.max(0, Math.min(compoundTag.getInt("Energy"), getMaxEnergyStored()));
    }

    public void save(CompoundTag compoundTag) {
        compoundTag.putInt("Energy", getEnergyStored());
    }
}
