package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.spell.SpellArchetype;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Archetype to executor table. Other modules may replace an executor with {@link #override}.
 */
public final class SpellArchetypes {
    private static final Map<SpellArchetype, ArchetypeExecutor> EXECUTORS = new EnumMap<>(SpellArchetype.class);

    static {
        EXECUTORS.put(SpellArchetype.PROJECTILE_BARRAGE, new ProjectileBarrageArchetype());
        EXECUTORS.put(SpellArchetype.BEAM_RAY, new BeamRayArchetype());
        EXECUTORS.put(SpellArchetype.AOE_ZONE, new AoeZoneArchetype());
        EXECUTORS.put(SpellArchetype.MOBILITY_DASH, new MobilityDashArchetype());
        EXECUTORS.put(SpellArchetype.SHIELD_COUNTER, new ShieldCounterArchetype());
        EXECUTORS.put(SpellArchetype.ULTIMATE_CATASTROPHE, new UltimateCatastropheArchetype());
    }

    private SpellArchetypes() {
    }

    public static ArchetypeExecutor get(SpellArchetype archetype) {
        return EXECUTORS.get(archetype);
    }

    public static synchronized void override(SpellArchetype archetype, ArchetypeExecutor executor) {
        EXECUTORS.put(archetype, Objects.requireNonNull(executor));
    }
}
