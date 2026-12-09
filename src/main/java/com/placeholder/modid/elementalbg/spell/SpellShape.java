package com.placeholder.modid.elementalbg.spell;

/**
 * Concrete variant of an archetype. Each shape belongs to exactly one {@link SpellArchetype};
 * the archetype executor switches on it.
 */
public enum SpellShape {
    // PROJECTILE_BARRAGE
    ORB(SpellArchetype.PROJECTILE_BARRAGE),
    PIERCING_BOLT(SpellArchetype.PROJECTILE_BARRAGE),
    BARRAGE(SpellArchetype.PROJECTILE_BARRAGE),
    HOMING_SWARM(SpellArchetype.PROJECTILE_BARRAGE),
    // BEAM_RAY
    LASER(SpellArchetype.BEAM_RAY),
    WIDE_BEAM(SpellArchetype.BEAM_RAY),
    // AOE_ZONE
    SHOCKWAVE(SpellArchetype.AOE_ZONE),
    ERUPTION(SpellArchetype.AOE_ZONE),
    METEOR_SHOWER(SpellArchetype.AOE_ZONE),
    TRAP(SpellArchetype.AOE_ZONE),
    // MOBILITY_DASH
    DASH(SpellArchetype.MOBILITY_DASH),
    BLINK(SpellArchetype.MOBILITY_DASH),
    LEAP(SpellArchetype.MOBILITY_DASH),
    FLIGHT(SpellArchetype.MOBILITY_DASH),
    // SHIELD_COUNTER
    SPHERE_SHIELD(SpellArchetype.SHIELD_COUNTER),
    WALL(SpellArchetype.SHIELD_COUNTER),
    HEAL_FIELD(SpellArchetype.SHIELD_COUNTER),
    DECOY(SpellArchetype.SHIELD_COUNTER),
    // ULTIMATE_CATASTROPHE
    NOVA(SpellArchetype.ULTIMATE_CATASTROPHE),
    TEMPEST(SpellArchetype.ULTIMATE_CATASTROPHE),
    VORTEX(SpellArchetype.ULTIMATE_CATASTROPHE),
    // phase 3: signature ultimates
    TIME_STOP(SpellArchetype.ULTIMATE_CATASTROPHE),
    BLACK_HOLE(SpellArchetype.ULTIMATE_CATASTROPHE),
    GRAVITY_CRUSH(SpellArchetype.ULTIMATE_CATASTROPHE),
    BEAST_CHARGE(SpellArchetype.ULTIMATE_CATASTROPHE),
    ILLUSION_CLONES(SpellArchetype.ULTIMATE_CATASTROPHE),
    REAPER_SCYTHE(SpellArchetype.ULTIMATE_CATASTROPHE),
    HOLY_RAIN(SpellArchetype.ULTIMATE_CATASTROPHE),
    // 0.9.0: element signature ultimates (appended: ordinals travel over the network)
    /** Wind: a tornado that travels forward, sucking enemies in and lifting them. */
    TORNADO(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Water / slime: a giant wave rolling forward from the caster, sweeping enemies along. */
    TIDAL_WAVE(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Storm: a thundercloud that strikes the enemies under it with lightning from the sky. */
    THUNDERSTORM(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Solar: a sun forms above the target, scorches the ground, then falls and explodes. */
    SUN_FALL(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Lava: a volcano rises and rains lava bombs around it. */
    VOLCANO(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Earth / sound: three growing shock pulses (earth throws up, sound blasts outward). */
    QUAKE(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Plasma: a star collapses (pulling everything in) then explodes. */
    SUPERNOVA(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Technology: target lock, then a huge laser from orbit that keeps burning. */
    ORBITAL_STRIKE(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Ultimate version of METEOR_SHOWER (space): galaxy in the sky, meteors rain on the area. */
    METEOR_STORM(SpellArchetype.ULTIMATE_CATASTROPHE),

    // ---------------------------------------------------------------- 0.10.0 batch 1 (appended)
    /** Water: whirlpool at the aim point pulling enemies in, geyser at the end. */
    WHIRLPOOL(SpellArchetype.AOE_ZONE),
    /** Grass: roots burst out of the ground and bind everyone inside. */
    ROOT_BIND(SpellArchetype.AOE_ZONE),
    /** Grass: lingering cloud of poison spores. */
    SPORE_CLOUD(SpellArchetype.AOE_ZONE),
    /** Wind: updraft throws enemies high, then slams them down (air combo). */
    UPDRAFT(SpellArchetype.AOE_ZONE),
    /** Wind: a small tornado that travels forward. */
    CYCLONE(SpellArchetype.AOE_ZONE),
    /** Storm: three bolts from the sky on the aim point. */
    THUNDER_STRIKE(SpellArchetype.AOE_ZONE),
    /** Earth: a line of stone spikes erupting from the caster toward the aim. */
    SPIKE_LINE(SpellArchetype.AOE_ZONE),
    /** Sound: cone blast in front of the caster that goes through walls. */
    CONE_BLAST(SpellArchetype.AOE_ZONE),
    /** Water: bubble locking one target (spawned by the bubble prison hit, never cast directly). */
    BUBBLE_PRISON(SpellArchetype.AOE_ZONE),
    /** Water: the caster rides a steerable wave that drags enemies along. */
    SURF(SpellArchetype.MOBILITY_DASH),
    /** Grass ultimate: a forest of thorns grows over the area. */
    THORN_FOREST(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Grass ultra: a giant tree bursts out, vines drag enemies to its trunk, allies are healed. */
    WORLD_TREE(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Fire ultra: a giant meteor falls from the sky, crater and burning ground. */
    GIANT_METEOR(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Water ultra: a huge maelstrom with a geyser eruption at the end. */
    MAELSTROM(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Wind ultra: hurricane with three orbiting tornadoes. */
    SUPERSTORM(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Storm ultra: endless strikes from the sky and a final judgment bolt. */
    THUNDER_GOD(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Earth ultra: the ground splits open in a long rift lined with rock pillars. */
    TECTONIC_RIFT(SpellArchetype.ULTIMATE_CATASTROPHE),
    /** Sound ultra: four stunning sound pulses through walls and a final shattering blast. */
    SONIC_CATACLYSM(SpellArchetype.ULTIMATE_CATASTROPHE),

    // ---------------------------------------------------------------- 0.11.0 batch 2 (appended)
    LAVA_POOL(SpellArchetype.AOE_ZONE),
    MAGMA_GEYSERS(SpellArchetype.AOE_ZONE),
    BLIZZARD(SpellArchetype.AOE_ZONE),
    CHARGED_VINES(SpellArchetype.AOE_ZONE),
    HEAL_AURA(SpellArchetype.AOE_ZONE),
    THERMAL_BURST(SpellArchetype.AOE_ZONE),
    PRISM_MIRROR(SpellArchetype.AOE_ZONE),
    SOUL_CHAIN(SpellArchetype.AOE_ZONE),
    ICE_PRISON(SpellArchetype.AOE_ZONE),
    CRYSTAL_CAGE(SpellArchetype.AOE_ZONE),
    ICE_SLIDE(SpellArchetype.MOBILITY_DASH),
    PHASE(SpellArchetype.MOBILITY_DASH),
    LAVA_FLOOD(SpellArchetype.ULTIMATE_CATASTROPHE),
    ICE_AGE(SpellArchetype.ULTIMATE_CATASTROPHE),
    VINE_WEB(SpellArchetype.ULTIMATE_CATASTROPHE),
    PLASMA_SWEEP(SpellArchetype.ULTIMATE_CATASTROPHE),
    CRYSTAL_CATHEDRAL(SpellArchetype.ULTIMATE_CATASTROPHE),
    SOUL_LEGION(SpellArchetype.ULTIMATE_CATASTROPHE),
    // 0.12.0 batch 3 (Gravity, Light, Darkness, Nightmare, Time, Phoenix, Dragon); appended, ids are sent over the network
    GRAVITY_WELL(SpellArchetype.AOE_ZONE),
    GRAVITY_PRESS(SpellArchetype.AOE_ZONE),
    FLASH_BURST(SpellArchetype.AOE_ZONE),
    DARK_FOG(SpellArchetype.AOE_ZONE),
    SHADOW_PIT(SpellArchetype.AOE_ZONE),
    PHANTOM_AMBUSH(SpellArchetype.AOE_ZONE),
    SLOW_FIELD(SpellArchetype.AOE_ZONE),
    HEALING_FLAME(SpellArchetype.AOE_ZONE),
    DRAGON_ROAR(SpellArchetype.AOE_ZONE),
    CLAW_POUNCE(SpellArchetype.MOBILITY_DASH),
    SHADOW_BEHIND(SpellArchetype.MOBILITY_DASH),
    REWIND(SpellArchetype.MOBILITY_DASH),
    GRAVITY_METEOR(SpellArchetype.ULTIMATE_CATASTROPHE),
    SKY_LANCES(SpellArchetype.ULTIMATE_CATASTROPHE),
    ABYSS(SpellArchetype.ULTIMATE_CATASTROPHE),
    NIGHTMARE_REALM(SpellArchetype.ULTIMATE_CATASTROPHE),
    TIME_COLLAPSE(SpellArchetype.ULTIMATE_CATASTROPHE),
    PHOENIX_REBIRTH(SpellArchetype.ULTIMATE_CATASTROPHE),
    DRAGON_FORM(SpellArchetype.ULTIMATE_CATASTROPHE),
    // 0.13.0 batch 4 (14 superior elements); appended, ids are sent over the network
    NULL_FIELD(SpellArchetype.AOE_ZONE),
    VOID_RIFT(SpellArchetype.AOE_ZONE),
    RAINBOW_FAN(SpellArchetype.AOE_ZONE),
    SPACE_SLASH(SpellArchetype.AOE_ZONE),
    DEATH_MARK(SpellArchetype.AOE_ZONE),
    SCYTHE_SPIN(SpellArchetype.AOE_ZONE),
    CHAOS_FIELD(SpellArchetype.AOE_ZONE),
    AURORA_RIBBON(SpellArchetype.AOE_ZONE),
    TIMED_BOMB(SpellArchetype.AOE_ZONE),
    MINEFIELD(SpellArchetype.AOE_ZONE),
    GOO_POOL(SpellArchetype.AOE_ZONE),
    PURIFY(SpellArchetype.AOE_ZONE),
    BOUNCE_DOME(SpellArchetype.AOE_ZONE),
    MISSILE_SALVO(SpellArchetype.AOE_ZONE),
    TURRET(SpellArchetype.AOE_ZONE),
    CORONA(SpellArchetype.AOE_ZONE),
    VOID_GATE(SpellArchetype.MOBILITY_DASH),
    SWAP_PLACES(SpellArchetype.MOBILITY_DASH),
    VOID_ERASURE(SpellArchetype.ULTIMATE_CATASTROPHE),
    SPECTRUM_CASCADE(SpellArchetype.ULTIMATE_CATASTROPHE),
    SINGULARITY(SpellArchetype.ULTIMATE_CATASTROPHE),
    GRIM_REAPER(SpellArchetype.ULTIMATE_CATASTROPHE),
    CHAOS_RAIN(SpellArchetype.ULTIMATE_CATASTROPHE),
    AURORA_CURTAIN(SpellArchetype.ULTIMATE_CATASTROPHE),
    NUKE(SpellArchetype.ULTIMATE_CATASTROPHE),
    MIRROR_MAZE(SpellArchetype.ULTIMATE_CATASTROPHE),
    ACID_DELUGE(SpellArchetype.ULTIMATE_CATASTROPHE),
    HEAVEN_PILLAR(SpellArchetype.ULTIMATE_CATASTROPHE),
    GIANT_SLIME(SpellArchetype.ULTIMATE_CATASTROPHE),
    ORBITAL_ARRAY(SpellArchetype.ULTIMATE_CATASTROPHE),
    FORTRESS(SpellArchetype.ULTIMATE_CATASTROPHE),
    ARTIFICIAL_SUN(SpellArchetype.ULTIMATE_CATASTROPHE),
    // ---- 0.14.0 (append only)
    /** Gravity: rides a lifted block through the air while the key is held. */
    BLOCK_RIDE(SpellArchetype.MOBILITY_DASH);

    private static final SpellShape[] VALUES = values();
    private final SpellArchetype archetype;

    SpellShape(SpellArchetype archetype) {
        this.archetype = archetype;
    }

    public SpellArchetype getArchetype() {
        return archetype;
    }

    public static SpellShape byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : ORB;
    }

    public static SpellShape defaultFor(SpellArchetype archetype) {
        return switch (archetype) {
            case PROJECTILE_BARRAGE -> ORB;
            case BEAM_RAY -> LASER;
            case AOE_ZONE -> SHOCKWAVE;
            case MOBILITY_DASH -> DASH;
            case SHIELD_COUNTER -> SPHERE_SHIELD;
            case ULTIMATE_CATASTROPHE -> NOVA;
        };
    }
}
