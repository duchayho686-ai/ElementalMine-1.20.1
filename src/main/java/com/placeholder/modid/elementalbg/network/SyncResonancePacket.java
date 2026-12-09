package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 0.20.0 server to client: terrain resonance levels of the player's own elements, sent only when they change
 * (at most once a second). Only non-zero entries travel: count, then (element index, level) pairs.
 */
public record SyncResonancePacket(byte[] levels) {
    private static final int SIZE = 64;

    public static void encode(SyncResonancePacket msg, FriendlyByteBuf buf) {
        int n = 0;
        for (byte b : msg.levels) {
            if (b != 0) {
                n++;
            }
        }
        buf.writeByte(n);
        for (int i = 0; i < msg.levels.length && i < SIZE; i++) {
            if (msg.levels[i] != 0) {
                buf.writeByte(i);
                buf.writeByte(msg.levels[i]);
            }
        }
    }

    public static SyncResonancePacket decode(FriendlyByteBuf buf) {
        byte[] levels = new byte[SIZE];
        int n = Math.min(SIZE, buf.readUnsignedByte());
        for (int k = 0; k < n; k++) {
            int i = buf.readUnsignedByte();
            byte v = buf.readByte();
            if (i < SIZE) {
                levels[i] = (byte) Math.max(0, Math.min(2, v));
            }
        }
        return new SyncResonancePacket(levels);
    }

    public static void handle(SyncResonancePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleResonance(msg));
    }
}
