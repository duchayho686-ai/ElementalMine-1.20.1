package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.entity.SpellSummonEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 0.20.0: every spell cast calls its summon (see {@link SummonRole}). One summon per spell: casting the same spell
 * again renews it. At most {@link SpellSummonEntity#MAX_PER_PLAYER} small summons and one avatar per player; the
 * oldest small one leaves when a fifth comes. Lookup only at cast time (a box query around the caster).
 */
public final class Summons {
    private Summons() {
    }

    public static void onCast(ServerPlayer player, Spell spell) {
        if (SpellBench.running()) {
            return; // 0.21.0: the balance bench measures the spell itself
        }
        if (player.isSpectator()) {
            return;
        }
        SummonRole role = SummonRole.of(spell);
        List<SpellSummonEntity> mine = mine(player);
        boolean[] used = new boolean[SpellSummonEntity.MAX_PER_PLAYER];
        SpellSummonEntity oldest = null;
        int small = 0;
        int keepSlot = -1;
        for (SpellSummonEntity s : mine) {
            Spell other = s.getSpell();
            boolean sameSpell = other == spell;
            boolean avatarClash = role == SummonRole.AVATAR && s.isAvatar();
            if (sameSpell || avatarClash) {
                if (!s.isAvatar()) {
                    keepSlot = s.getSlot();
                }
                s.discard();
                continue;
            }
            if (s.isAvatar()) {
                continue;
            }
            small++;
            if (s.getSlot() >= 0 && s.getSlot() < used.length) {
                used[s.getSlot()] = true;
            }
            if (oldest == null || s.tickCount > oldest.tickCount) {
                oldest = s;
            }
        }
        int slot = SpellSummonEntity.AVATAR_SLOT;
        if (role != SummonRole.AVATAR) {
            if (keepSlot >= 0) {
                slot = keepSlot;
            } else {
                if (small >= SpellSummonEntity.MAX_PER_PLAYER && oldest != null) {
                    used[Math.max(0, Math.min(used.length - 1, oldest.getSlot()))] = false;
                    oldest.discard();
                }
                slot = 0;
                while (slot < used.length - 1 && used[slot]) {
                    slot++;
                }
            }
        }
        int resonance = ElementalProgressionCapability.get(player).map(d -> TerrainResonance.level(d, spell)).orElse(0);
        int life = Math.round(SummonRole.life(spell) * (1.0F + 0.15F * resonance));
        SpellSummonEntity summon = new SpellSummonEntity(ElementalBGRegistries.SPELL_SUMMON.get(), player.level());
        summon.setup(player, spell, SpellContext.of(player, spell).damageMultiplier(), life,
                role == SummonRole.AVATAR ? 1.6F : 0.7F);
        summon.setRole(role, slot);
        double[] off = new double[3];
        SpellSummonEntity.offset(role, slot, 0.0F, player.getYRot(), off);
        Vec3 p = player.position().add(off[0], off[1], off[2]);
        summon.setPos(p.x, p.y, p.z);
        player.level().addFreshEntity(summon);
    }

    public static List<SpellSummonEntity> mine(ServerPlayer player) {
        return player.level().getEntitiesOfClass(SpellSummonEntity.class, player.getBoundingBox().inflate(32.0D),
                s -> s.isAlive() && s.getOwnerEntity() == player);
    }

    /** Dismisses every summon of the player (command / tests). */
    public static int clear(ServerPlayer player) {
        List<SpellSummonEntity> list = mine(player);
        list.forEach(SpellSummonEntity::discard);
        return list.size();
    }
}
