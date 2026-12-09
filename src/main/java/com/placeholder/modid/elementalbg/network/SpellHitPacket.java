package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: which entities one spell damaged during one server tick. Batched by
 * {@code SpellHitFeed}, so a beam or a nova hitting 15 mobs is still one small packet. The
 * client plays the "hit" stage of the VFX on each listed entity.
 */
public record SpellHitPacket(int elementIndex, int spellIndex, int[] targetIds) {
    public static final int MAX_TARGETS = 20;

    public static void encode(SpellHitPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.elementIndex);
        buf.writeByte(msg.spellIndex);
        int n = Math.min(MAX_TARGETS, msg.targetIds.length);
        buf.writeByte(n);
        for (int i = 0; i < n; i++) {
            buf.writeVarInt(msg.targetIds[i]);
        }
    }

    public static SpellHitPacket decode(FriendlyByteBuf buf) {
        int element = buf.readVarInt();
        int spell = buf.readByte();
        int n = Math.min(MAX_TARGETS, Math.max(0, buf.readByte()));
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) {
            ids[i] = buf.readVarInt();
        }
        return new SpellHitPacket(element, spell, ids);
    }

    public static void handle(SpellHitPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSpellHit(msg));
    }
}
