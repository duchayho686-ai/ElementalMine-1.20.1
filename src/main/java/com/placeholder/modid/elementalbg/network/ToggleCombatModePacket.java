package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.capability.ProgressionActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: combat mode on/off (keys 1-5 cast spells while it is on). */
public record ToggleCombatModePacket(boolean enabled) {

    public static void encode(ToggleCombatModePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.enabled);
    }

    public static ToggleCombatModePacket decode(FriendlyByteBuf buf) {
        return new ToggleCombatModePacket(buf.readBoolean());
    }

    public static void handle(ToggleCombatModePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            ProgressionActions.setCombatMode(player, msg.enabled);
        }
    }
}
