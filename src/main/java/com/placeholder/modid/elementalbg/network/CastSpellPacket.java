package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.spell.SpellCaster;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: cast the spell in deck slot 0..5. Everything else is decided by the server.
 * 0.14.0: {@link #RELEASE} set means the key of a held movement skill was let go.
 */
public record CastSpellPacket(int slot) {
    public static final int RELEASE = 0x40;

    public static CastSpellPacket release(int slot) {
        return new CastSpellPacket(slot | RELEASE);
    }


    public static void encode(CastSpellPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.slot);
    }

    public static CastSpellPacket decode(FriendlyByteBuf buf) {
        return new CastSpellPacket(buf.readByte());
    }

    public static void handle(CastSpellPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            if ((msg.slot & RELEASE) != 0) {
                com.placeholder.modid.elementalbg.spell.MobilityChannel.requestRelease(player);
            } else {
                SpellCaster.tryCastSlot(player, msg.slot);
            }
        }
    }
}
