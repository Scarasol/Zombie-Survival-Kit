package com.scarasol.zombiekit.network;

import com.scarasol.zombiekit.item.armor.Camouflage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** 确认喷涂时校验试色的那件防具，再使用服务端背包的染料。 */
public record ArmorPaintPacket(EquipmentSlot slot, Camouflage color, int hostVersion) {
    public ArmorPaintPacket(Player player, EquipmentSlot slot, Camouflage color) {
        this(slot, color, ArmorAttachmentPacket.version(player.getItemBySlot(slot)));
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(slot);
        buf.writeEnum(color);
        buf.writeInt(hostVersion);
    }
    public static ArmorPaintPacket decode(FriendlyByteBuf buf) {
        return new ArmorPaintPacket(buf.readEnum(EquipmentSlot.class), buf.readEnum(Camouflage.class), buf.readInt());
    }
    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && slot.isArmor() && hostVersion == ArmorAttachmentPacket.version(player.getItemBySlot(slot)))
                color.spray(player, slot);
        });
        ctx.setPacketHandled(true);
    }
}
