package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: full progression snapshot. Sent on login, respawn, dimension change and after actions. */
public record SyncProgressionPacket(CompoundTag tag) {

    public static void encode(SyncProgressionPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.tag);
    }

    public static SyncProgressionPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new SyncProgressionPacket(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(SyncProgressionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncProgression(msg));
    }
}
