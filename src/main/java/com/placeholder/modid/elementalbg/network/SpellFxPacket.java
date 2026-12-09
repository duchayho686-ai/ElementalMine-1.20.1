package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: the single VFX trigger of a spell event. Contains only ids, position, look
 * direction, the caster's entity id (so the client can glue charge / dash effects to the caster)
 * and one small parameter (charge duration in ticks for {@link #FX_CHARGE}). Every visual is
 * generated client side.
 */
public record SpellFxPacket(int elementIndex, int spellIndex, int fxType,
                            double x, double y, double z, float yaw, float pitch, int casterId, int param) {
    /** Release / muzzle: the spell leaves the caster's hands. */
    public static final int FX_CAST = 0;
    /** The spell lands (explosion, eruption, beam end, blink burst...). */
    public static final int FX_IMPACT = 1;
    /** Wind-up of any spell (short for basics, long for ultimates); {@code param} = ticks. */
    public static final int FX_CHARGE = 2;
    /** Release of an ultimate. */
    public static final int FX_ULTIMATE_RELEASE = 3;
    /** Element trait arc (storm chain lightning...): from entity {@code casterId} to entity {@code param}. */
    public static final int FX_CHAIN = 4;
    /** A lightning bolt from the sky onto (x, y, z) (thunderstorm ultimate). */
    public static final int FX_STRIKE = 5;
    /** 0.14.0: a held movement skill starts: trail glued to {@code casterId}; {@code param} = lifted block id. */
    public static final int FX_CHANNEL = 6;
    /** 0.14.0: the held movement skill of {@code casterId} ended. */
    public static final int FX_CHANNEL_END = 7;
    /** 0.17.0: an element reaction on entity {@code casterId}; {@code param} = reaction id | mark essence << 8. */
    public static final int FX_REACTION = 8;
    /** 0.20.0: a summon (entity {@code casterId}) shoots entity {@code param}. */
    public static final int FX_SUMMON_BOLT = 9;
    /** 0.20.0: a summon (entity {@code casterId}) sends a control pulse of radius {@code param}/4 around (x, y, z). */
    public static final int FX_SUMMON_PULSE = 10;
    /** 0.20.0: a summon (entity {@code casterId}) heals / buffs entity {@code param}. */
    public static final int FX_SUMMON_SUPPORT = 11;
    /** 0.20.0: aftermath of a hit at (x, y, z): {@code param} = life ticks | radius*8 << 12. */
    public static final int FX_AFTERMATH = 12;
    /** 0.20.0: terrain resonance of entity {@code casterId} turned on; {@code param} = level. */
    public static final int FX_RESONANCE = 13;
    /** 0.22.0: combat mode turned on: power-up and element aura scene around entity {@code casterId}. */
    public static final int FX_AURA_SCENE = 14;
    /** 0.22.0: combat-mode melee slash of entity {@code casterId}; {@code param} = swing number (direction). */
    public static final int FX_SLASH = 15;
    /** 0.22.0: grass fire at (x, y, z): {@code param} = life ticks | radius << 12. */
    public static final int FX_GRASS_FIRE = 16;
    /** Kept for older call sites: ultimates use the generic charge event. */
    public static final int FX_ULTIMATE_CHARGE = FX_CHARGE;

    public static void encode(SpellFxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.elementIndex);
        buf.writeByte(msg.spellIndex);
        buf.writeByte(msg.fxType);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.yaw);
        buf.writeFloat(msg.pitch);
        buf.writeVarInt(msg.casterId + 1);
        buf.writeVarInt(Math.max(0, msg.param));
    }

    public static SpellFxPacket decode(FriendlyByteBuf buf) {
        return new SpellFxPacket(buf.readVarInt(), buf.readByte(), buf.readByte(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(),
                buf.readVarInt() - 1, buf.readVarInt());
    }

    public static void handle(SpellFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSpellFx(msg));
    }
}
