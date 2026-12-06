package com.scarasol.zombiekit.block.entity;

import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.energy.DeviceEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntSupplier;

public abstract class EnergyBlockEntity extends BlockEntity {

    protected final DeviceEnergyStorage energyStorage;
    private LazyOptional<IEnergyStorage> energyCapability;

    protected EnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, IntSupplier capacity) {
        this(type, pos, state, capacity, CommonConfig.DEVICE_TRANSFER::get);
    }

    protected EnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, IntSupplier capacity, IntSupplier receiveRate) {
        super(type, pos, state);
        energyStorage = new DeviceEnergyStorage(capacity, receiveRate, this::setChanged);
        energyCapability = LazyOptional.of(() -> energyStorage);
    }

    public int getEnergy() {
        return energyStorage.getEnergyStored();
    }

    public int getMaxEnergy() {
        return energyStorage.getMaxEnergyStored();
    }

    @Override
    public void load(CompoundTag compoundTag) {
        super.load(compoundTag);
        energyStorage.load(compoundTag);
    }

    @Override
    protected void saveAdditional(CompoundTag compoundTag) {
        super.saveAdditional(compoundTag);
        energyStorage.save(compoundTag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
        if (!isRemoved() && capability == ForgeCapabilities.ENERGY)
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
}
