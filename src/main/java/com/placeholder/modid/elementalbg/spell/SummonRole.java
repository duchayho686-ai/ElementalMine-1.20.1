package com.placeholder.modid.elementalbg.spell;

/**
 * 0.20.0: what the spirit summoned by a spell does. Every spell summons one; the role follows the spell's job.
 */
public enum SummonRole {
    /** Shots and beams: a spirit that shoots the nearest enemy. */
    ATTACK,
    /** Zones: a totem that pulses around itself, slowing and afflicting enemies with the element's status. */
    CONTROL,
    /** Movement and guard spells: a guardian that heals, refills mana and gives the element's blessing. */
    SUPPORT,
    /** Ultimate and Ultra Ultimate: a large avatar that does all three. */
    AVATAR;

    private static final SummonRole[] VALUES = values();

    public static SummonRole of(Spell spell) {
        if (spell.isUltimate() || spell.getArchetype() == SpellArchetype.ULTIMATE_CATASTROPHE) {
            return AVATAR;
        }
        return switch (spell.getArchetype()) {
            case PROJECTILE_BARRAGE, BEAM_RAY -> ATTACK;
            case AOE_ZONE -> CONTROL;
            default -> SUPPORT;
        };
    }

    public static SummonRole byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : ATTACK;
    }

    /** Base life in ticks (before terrain resonance). */
    public static int life(Spell spell) {
        return switch (of(spell)) {
            case ATTACK, CONTROL -> 360;
            case SUPPORT -> 480;
            case AVATAR -> spell.isUltra() ? 1300 : 900; // 0.21.0: 65 s / 45 s (was 50 / 35)
        };
    }
}
