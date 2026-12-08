package com.scarasol.zombiekit.network;


import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

import static com.scarasol.zombiekit.ZombieKitMod.MODID;

public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "8";
    public static final SimpleChannel PACKET_HANDLER = NetworkRegistry.newSimpleChannel(new ResourceLocation(MODID, MODID), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
    private static int messageID = 0;

    public static <T> void addNetworkMessage() {
        PACKET_HANDLER.registerMessage(messageID++, KeyBindPacket.class, KeyBindPacket::encode, KeyBindPacket::decode, KeyBindPacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, SavedDataSyncPacket.class, SavedDataSyncPacket::encode, SavedDataSyncPacket::decode, SavedDataSyncPacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, SyncBlockPacket.class, SyncBlockPacket::encode, SyncBlockPacket::decode, SyncBlockPacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, CoverFirePacket.class, CoverFirePacket::encode, CoverFirePacket::decode, CoverFirePacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, MouseInputPacket.class, MouseInputPacket::encode, MouseInputPacket::decode, MouseInputPacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, DoubleJumpPacket.class, DoubleJumpPacket::encode, DoubleJumpPacket::decode, DoubleJumpPacket::handler);
        PACKET_HANDLER.registerMessage(messageID++, UvLightPacket.class, UvLightPacket::encode, UvLightPacket::decode,
                UvLightPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        PACKET_HANDLER.registerMessage(messageID++, ArmorAttachmentPacket.class, ArmorAttachmentPacket::encode, ArmorAttachmentPacket::decode,
                ArmorAttachmentPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        PACKET_HANDLER.registerMessage(messageID++, ArmorPaintPacket.class, ArmorPaintPacket::encode, ArmorPaintPacket::decode,
                ArmorPaintPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        PACKET_HANDLER.registerMessage(messageID++, WeaponAttachmentPacket.class, WeaponAttachmentPacket::encode, WeaponAttachmentPacket::decode,
                WeaponAttachmentPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        PACKET_HANDLER.registerMessage(messageID++, ElectricArcPacket.class, ElectricArcPacket::encode, ElectricArcPacket::decode,
                ElectricArcPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
