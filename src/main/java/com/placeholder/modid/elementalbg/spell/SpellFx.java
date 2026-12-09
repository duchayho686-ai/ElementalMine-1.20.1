package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Server helper: one {@link SpellFxPacket} per spell event, sent only to nearby players.
 */
public final class SpellFx {

    private SpellFx() {
    }

    public static void send(ServerLevel level, Spell spell, int fxType, Vec3 pos, float yaw, float pitch,
                            int casterId, int param) {
        ElementalBGNetwork.sendSpellFx(level, new SpellFxPacket(spell.getElement().getNetworkIndex(), spell.getIndex(),
                fxType, pos.x, pos.y, pos.z, yaw, pitch, casterId, param));
    }

    public static void send(ServerLevel level, Spell spell, int fxType, Vec3 pos, float yaw, float pitch) {
        send(level, spell, fxType, pos, yaw, pitch, -1, 0);
    }

    public static void send(SpellContext ctx, int fxType, Vec3 pos) {
        send(ctx.level(), ctx.spell(), fxType, pos, ctx.caster().getYRot(), ctx.caster().getXRot(), ctx.caster().getId(), 0);
    }
}
