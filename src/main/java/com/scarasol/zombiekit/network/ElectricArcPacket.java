package com.scarasol.zombiekit.network;

import com.scarasol.zombiekit.client.renderer.electric.ElectricArcRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record ElectricArcPacket(ResourceLocation dimension, long seed, List<Node> nodes) {

    public ElectricArcPacket {
        nodes = List.copyOf(nodes);
        if (nodes.size() < 2 || nodes.size() > 7)
            throw new IllegalArgumentException("Invalid electric arc size: " + nodes.size());
        for (Node node : nodes) {
            Vec3 position = node.position();
            if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z))
                throw new IllegalArgumentException("Invalid electric arc position");
        }
    }

    public record Node(int entityId, Vec3 position) {}

    public static void encode(ElectricArcPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.dimension());
        buffer.writeLong(packet.seed());
        buffer.writeByte(packet.nodes().size());
        for (Node node : packet.nodes()) {
            buffer.writeVarInt(node.entityId());
            buffer.writeDouble(node.position().x);
            buffer.writeDouble(node.position().y);
            buffer.writeDouble(node.position().z);
        }
    }

    public static ElectricArcPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        long seed = buffer.readLong();
        int count = buffer.readUnsignedByte();
        if (count < 2 || count > 7 || count > buffer.readableBytes() / 25)
            throw new IllegalArgumentException("Invalid electric arc size: " + count);
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int entityId = buffer.readVarInt();
            Vec3 position = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            nodes.add(new Node(entityId, position));
        }
        return new ElectricArcPacket(dimension, seed, nodes);
    }

    public static void handle(ElectricArcPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context reception = context.get();
        reception.enqueueWork(() -> ElectricArcRenderer.accept(packet));
        reception.setPacketHandled(true);
    }
}
