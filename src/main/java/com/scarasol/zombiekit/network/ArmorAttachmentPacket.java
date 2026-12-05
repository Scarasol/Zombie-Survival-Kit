package com.scarasol.zombiekit.network;

import com.scarasol.zombiekit.item.api.ArmorAttachment;
import com.scarasol.zombiekit.item.api.ArmorEffect;
import com.scarasol.zombiekit.item.armor.attachment.ArmorLoadout;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** 仅传操作目标，实际消耗和写回均使用服务端库存。 */
public record ArmorAttachmentPacket(ArmorLoadout.Path path, int source, int hostVersion, int sourceVersion, ResourceLocation action) {
    public static ArmorAttachmentPacket create(Player player, ArmorLoadout.Path path, int source, ResourceLocation action) {
        return new ArmorAttachmentPacket(path, source, version(player.getItemBySlot(path.root())),
                source >= 0 ? version(player.getInventory().getItem(source)) : 0, action);
    }
    static int version(ItemStack stack) {
        return Objects.hash(ForgeRegistries.ITEMS.getKey(stack.getItem()), stack.getCount(), stack.getTag());
    }
    public static void encode(ArmorAttachmentPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.path.root());
        buf.writeCollection(packet.path.slots(), FriendlyByteBuf::writeResourceLocation);
        buf.writeInt(packet.source);
        buf.writeInt(packet.hostVersion);
        buf.writeInt(packet.sourceVersion);
        buf.writeNullable(packet.action, FriendlyByteBuf::writeResourceLocation);
    }
    public static ArmorAttachmentPacket decode(FriendlyByteBuf buf) {
        EquipmentSlot root = buf.readEnum(EquipmentSlot.class);
        int size = buf.readVarInt();
        if (size < 1 || size > 2 || !root.isArmor()) throw new IllegalArgumentException("Invalid armor path");
        List<ResourceLocation> keys = size == 1 ? List.of(buf.readResourceLocation()) : List.of(buf.readResourceLocation(), buf.readResourceLocation());
        return new ArmorAttachmentPacket(new ArmorLoadout.Path(root, keys), buf.readInt(), buf.readInt(), buf.readInt(), buf.readNullable(FriendlyByteBuf::readResourceLocation));
    }
    public static void handle(ArmorAttachmentPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> packet.apply(context.get().getSender()));
        context.get().setPacketHandled(true);
    }
    private void apply(ServerPlayer player) {
        if (player == null || player.isSpectator() || !player.isAlive() || player.containerMenu != player.inventoryMenu) return;
        ItemStack host = player.getItemBySlot(path.root());
        if (version(host) != hostVersion || source < -1 || source >= player.getInventory().items.size()) return;
        if (action == null) {
            if (source >= 0 && version(player.getInventory().getItem(source)) != sourceVersion) return;
            ArmorLoadout.exchange(player, path, source, true);
            return;
        }
        for (ArmorLoadout.Entry entry : ArmorLoadout.slots(player)) {
            if (!entry.path().equals(path) || !(entry.stack().getItem() instanceof ArmorAttachment attachment)) continue;
            for (ArmorEffect effect : attachment.getEffects(entry.stack())) {
                if (effect instanceof ArmorEffect.Action active && active.id().equals(action) && active.state(player, entry.stack()) == ArmorEffect.Action.State.ENABLED) {
                    active.execute(player, entry.stack());
                    ArmorLoadout.write(host, path.slots(), entry.stack());
                    player.inventoryMenu.broadcastChanges();
                    return;
                }
            }
        }
    }
}
