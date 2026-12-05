package com.scarasol.zombiekit.network;

import com.scarasol.zombiekit.item.api.Parts.PartsType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** 以快捷栏位置和物品快照核对玩家在武器页选中的宿主与候选。 */
public record WeaponAttachmentPacket(PartsType slot, int hand, int source, int hostVersion, int sourceVersion) {
    public static WeaponAttachmentPacket create(Player player, PartsType slot, int source) {
        return new WeaponAttachmentPacket(slot, player.getInventory().selected, source,
                ArmorAttachmentPacket.version(player.getMainHandItem()),
                source < 0 ? 0 : ArmorAttachmentPacket.version(player.getInventory().getItem(source)));
    }

    public static void encode(WeaponAttachmentPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.slot).writeInt(packet.hand).writeInt(packet.source)
                .writeInt(packet.hostVersion).writeInt(packet.sourceVersion);
    }

    public static WeaponAttachmentPacket decode(FriendlyByteBuf buf) {
        return new WeaponAttachmentPacket(buf.readEnum(PartsType.class), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    public static void handle(WeaponAttachmentPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || player.containerMenu != player.inventoryMenu) return;
            Inventory inventory = player.getInventory();
            if (inventory.selected != packet.hand || ArmorAttachmentPacket.version(player.getMainHandItem()) != packet.hostVersion
                    || packet.source < -1 || packet.source >= inventory.items.size()) return;
            if (packet.source >= 0 && ArmorAttachmentPacket.version(inventory.getItem(packet.source)) != packet.sourceVersion) return;
            packet.slot.exchange(player, packet.source, true);
        });
        context.get().setPacketHandled(true);
    }
}
