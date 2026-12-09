package com.placeholder.modid.elementalbg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 0.25.0 server to client: the element of the gate realm island the player is on (-1 when leaving). */
public record RealmEnvPacket(int element) {

    public static void encode(RealmEnvPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.element + 1);
    }

    public static RealmEnvPacket decode(FriendlyByteBuf buf) {
        return new RealmEnvPacket(buf.readVarInt() - 1);
    }

    public static void handle(RealmEnvPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.placeholder.modid.elementalbg.client.fx.GateRealmClient.set(msg.element()));
    }
}
