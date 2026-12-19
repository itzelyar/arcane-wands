package com.arcanewands.network;

import com.arcanewands.ArcaneWands;
import net.minecraftforge.network.Channel.VersionTest;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** The mod's network channel. It has one message: "I picked this spell" (client to server). */
public final class Network {
    private static final int PROTOCOL_VERSION = 1;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ArcaneWands.id("main"))
            .clientAcceptedVersions(VersionTest.exact(PROTOCOL_VERSION))
            .serverAcceptedVersions(VersionTest.exact(PROTOCOL_VERSION))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel()
                .play()
                    .serverbound()
                        .addMain(SelectSpellPacket.class, SelectSpellPacket.STREAM_CODEC, SelectSpellPacket::handle)
            .build();

    private Network() {}

    /** Called during setup so the channel is created on both client and server. */
    public static void init() {
        ArcaneWands.LOGGER.debug("Arcane Wands network channel ready: {}", CHANNEL.getName());
    }

    public static void sendToServer(Object message) {
        CHANNEL.send(message, PacketDistributor.SERVER.noArg());
    }
}
