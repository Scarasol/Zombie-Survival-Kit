package com.scarasol.zombiekit.inventory;

import com.scarasol.zombiekit.init.ZombieKitMenus;
import com.scarasol.zombiekit.init.ZombieKitBlocks;
import com.scarasol.zombiekit.block.entity.ShortwaveRadioBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;

public class ShortwaveRadioMenu extends AbstractContainerMenu {

    public final static HashMap<String, Object> guistate = new HashMap<>();
    public final Level level;
    public final Player player;
    public int x, y, z;
    private final ContainerData data;


    public ShortwaveRadioMenu(int id, Inventory inv, FriendlyByteBuf extraData) {
        this(id, inv, extraData, null);
    }

    public ShortwaveRadioMenu(int id, Inventory inv, FriendlyByteBuf extraData, ShortwaveRadioBlockEntity blockEntity) {
        super(ZombieKitMenus.SHORTWAVE_RADIO_GUI.get(), id);
        this.player = inv.player;
        this.level = inv.player.level();
        if (extraData != null) {
            BlockPos pos = extraData.readBlockPos();
            this.x = pos.getX();
            this.y = pos.getY();
            this.z = pos.getZ();
        }
        this.data = blockEntity == null ? new SimpleContainerData(4) : new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> blockEntity.getEnergy() & 65535;
                    case 1 -> blockEntity.getEnergy() >>> 16;
                    case 2 -> blockEntity.getMaxEnergy() & 65535;
                    case 3 -> blockEntity.getMaxEnergy() >>> 16;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 4;
            }
        };
        addDataSlots(data);
    }

    public int getEnergy() {
        return (data.get(0) & 65535) | ((data.get(1) & 65535) << 16);
    }

    public int getMaxEnergy() {
        return (data.get(2) & 65535) | ((data.get(3) & 65535) << 16);
    }

    @Override
    public ItemStack quickMoveStack(Player p_38941_, int p_38942_) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p_38874_) {
        return AbstractContainerMenu.stillValid(ContainerLevelAccess.create(level, new BlockPos(x, y, z)), p_38874_, ZombieKitBlocks.SHORTWAVE_RADIO.get());
    }
}
