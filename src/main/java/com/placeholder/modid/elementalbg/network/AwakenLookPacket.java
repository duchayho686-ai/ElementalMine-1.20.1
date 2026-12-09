package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 0.24.0 server to client: the awakening look of one player (element index * 4 + tier, -1 for none). Sent only when
 * it changes, on relog and when another player starts tracking this one.
 */
public record AwakenLookPacket(int entityId, int look) {

    public static void encode(AwakenLookPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.look + 1);
    }

    public static AwakenLookPacket decode(FriendlyByteBuf buf) {
        return new AwakenLookPacket(buf.readVarInt(), buf.readVarInt() - 1);
    }

    public static void handle(AwakenLookPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleAwakenLook(msg));
    }
}
