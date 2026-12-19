package com.arcanewands.network;

import com.arcanewands.magic.SpellBook;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Sent when the player Ctrl+scrolls with the staff: "select spell number X". */
public record SelectSpellPacket(int spellIndex) {
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectSpellPacket> STREAM_CODEC =
            StreamCodec.ofMember(SelectSpellPacket::encode, SelectSpellPacket::decode);

    public static void encode(SelectSpellPacket message, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(message.spellIndex);
    }

    public static SelectSpellPacket decode(RegistryFriendlyByteBuf buf) {
        return new SelectSpellPacket(buf.readVarInt());
    }

    public static void handle(SelectSpellPacket message, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                SpellBook.select(player, message.spellIndex); // only works for spells the player knows
            }
        });
        context.setPacketHandled(true);
    }
}
