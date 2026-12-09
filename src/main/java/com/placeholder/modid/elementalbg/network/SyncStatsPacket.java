package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: 8-byte mana update, only sent when the values changed. */
public record SyncStatsPacket(float mana, float maxMana) {

    public static void encode(SyncStatsPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.mana);
        buf.writeFloat(msg.maxMana);
    }

    public static SyncStatsPacket decode(FriendlyByteBuf buf) {
        return new SyncStatsPacket(buf.readFloat(), buf.readFloat());
    }

    public static void handle(SyncStatsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncStats(msg));
    }
}
