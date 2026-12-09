package com.placeholder.modid.elementalbg.spell;

/**
 * The six reusable spell behaviours. Phase 2 attaches a server-side executor to each
 * archetype; spells only carry parameters.
 */
public enum SpellArchetype {
    PROJECTILE_BARRAGE(false),
    BEAM_RAY(false),
    AOE_ZONE(false),
    MOBILITY_DASH(false),
    SHIELD_COUNTER(false),
    ULTIMATE_CATASTROPHE(true);

    private final boolean requiresCharge;

    SpellArchetype(boolean requiresCharge) {
        this.requiresCharge = requiresCharge;
    }

    public boolean requiresCharge() {
        return requiresCharge;
    }
}
