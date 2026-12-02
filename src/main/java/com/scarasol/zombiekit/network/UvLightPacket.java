package com.scarasol.zombiekit.network;

import com.scarasol.zombiekit.client.ClientUvLighting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public record UvLightPacket(ResourceLocation dimension, ChunkPos chunk, boolean snapshot, Map<Integer, DataLayer> sections) {
    static void encode(UvLightPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.dimension);
        buffer.writeLong(packet.chunk.toLong());
        buffer.writeBoolean(packet.snapshot);
        buffer.writeVarInt(packet.sections.size());
        packet.sections.forEach((y, layer) -> {
            buffer.writeVarInt(y);
            buffer.writeBoolean(!layer.isEmpty());
            if (!layer.isEmpty()) {
                buffer.writeBytes(layer.getData());
            }
        });
    }

    static UvLightPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        ChunkPos chunk = new ChunkPos(buffer.readLong());
        boolean snapshot = buffer.readBoolean();
        int count = buffer.readVarInt();
        if (count < 0 || count > 256 || count > buffer.readableBytes() / 2) {
            throw new IllegalArgumentException("Invalid UV light section count: " + count);
        }
        Map<Integer, DataLayer> sections = new HashMap<>();
        for (int i = 0; i < count; i++) {
            int y = buffer.readVarInt();
            if (buffer.readBoolean()) {
                byte[] data = new byte[DataLayer.SIZE];
                buffer.readBytes(data);
                sections.put(y, new DataLayer(data));
            } else {
                sections.put(y, new DataLayer());
            }
        }
        return new UvLightPacket(dimension, chunk, snapshot, sections);
    }

    static void handle(UvLightPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context reception = context.get();
        reception.enqueueWork(() -> ClientUvLighting.apply(packet));
        reception.setPacketHandled(true);
    }
}
