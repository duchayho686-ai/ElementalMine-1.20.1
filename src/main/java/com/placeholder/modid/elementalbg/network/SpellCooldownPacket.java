package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: one spell started its cooldown (remaining ticks), for the HUD rings. */
public record SpellCooldownPacket(String spellId, int ticks) {
    private static final int MAX_ID = 48;

    public static void encode(SpellCooldownPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.spellId, MAX_ID);
        buf.writeVarInt(msg.ticks);
    }

    public static SpellCooldownPacket decode(FriendlyByteBuf buf) {
        return new SpellCooldownPacket(buf.readUtf(MAX_ID), buf.readVarInt());
    }

    public static void handle(SpellCooldownPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSpellCooldown(msg));
    }
}
