package com.scarasol.zombiekit.energy;

import com.scarasol.zombiekit.config.CommonConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

public class GeneratorEnergyStorage implements IEnergyStorage {

    private final LongSupplier gameTime;
    private final BooleanSupplier outputAllowed;
    private final Runnable onChanged;
    private int energy;
    private int output;
    private int previousOutput;
    private long outputTick = Long.MIN_VALUE;
    private boolean sending;

    public GeneratorEnergyStorage(LongSupplier gameTime, BooleanSupplier outputAllowed, Runnable onChanged) {
        this.gameTime = gameTime;
        this.outputAllowed = outputAllowed;
        this.onChanged = onChanged;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (sending || !outputAllowed.getAsBoolean())
            return 0;
        int extracted = Math.min(Math.max(0, maxExtract), getAvailableOutput());
        if (!simulate && extracted > 0)
            recordOutput(extracted);
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return Math.max(0, Math.min(energy, getMaxEnergyStored()));
    }

    @Override
    public int getMaxEnergyStored() {
        return CommonConfig.GENERATOR_CAPACITY.get();
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return false;
    }

    public boolean generate(int amount) {
        int stored = getEnergyStored();
        if (amount <= 0 || amount > getMaxEnergyStored() - stored)
            return false;
        energy = stored + amount;
        onChanged.run();
        return true;
    }

    public int sendEnergy(IEnergyStorage receiver, int amount) {
        if (sending || !outputAllowed.getAsBoolean())
            return 0;
        int offered = Math.min(amount, getAvailableOutput());
        if (offered <= 0)
            return 0;
        sending = true;
        try {
            int accepted = Math.max(0, Math.min(offered, receiver.receiveEnergy(offered, false)));
            if (accepted > 0)
                recordOutput(accepted);
            return accepted;
        } finally {
            sending = false;
        }
    }

    public int getLastOutput() {
        long time = gameTime.getAsLong();
        if (outputTick == time)
            return previousOutput;
        return outputTick == time - 1 ? output : 0;
    }

    public void load(CompoundTag compoundTag) {
        energy = Math.max(0, Math.min(compoundTag.getInt("Energy"), getMaxEnergyStored()));
    }

    public void save(CompoundTag compoundTag) {
        compoundTag.putInt("Energy", getEnergyStored());
    }

    private int getAvailableOutput() {
        int transferred = outputTick == gameTime.getAsLong() ? output : 0;
        return Math.min(getEnergyStored(), Math.max(0, CommonConfig.GENERATOR_OUTPUT.get() - transferred));
    }

    private void recordOutput(int amount) {
        long time = gameTime.getAsLong();
        if (outputTick != time) {
            previousOutput = outputTick == time - 1 ? output : 0;
            outputTick = time;
            output = 0;
        }
        output += amount;
        energy = getEnergyStored() - amount;
        onChanged.run();
    }
}
