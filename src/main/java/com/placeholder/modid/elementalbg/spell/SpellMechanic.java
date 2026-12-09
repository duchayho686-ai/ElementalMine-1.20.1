package com.placeholder.modid.elementalbg.spell;

/**
 * 0.10.0: extra on-hit behaviour of a single spell, on top of its element trait and status
 * (see {@link SpellMechanics}). Applied server side only, once per landed hit.
 */
public enum SpellMechanic {
    NONE,
    /** Water: the target is locked inside a floating bubble. */
    BUBBLE_PRISON,
    /** Storm: lightning always jumps to up to 5 more enemies. */
    CHAIN_LIGHTNING,
    /** Grass: roots the target in place. */
    ROOT_BIND,
    /** Wind: launches the target high (first hit of an air combo). */
    LAUNCH,
    /** Earth: knock-up + stun. */
    STAGGER_UP,
    /** Sound: resonance stun. */
    RESONANCE_STUN,
    /** Fire: strong burn DoT. */
    SCORCH,
    /** 0.11.0 Ice: the target is encased in ice (cannot move, attack or cast). */
    FREEZE,
    /** 0.11.0 Crystal: the target is locked in a crystal cage that shatters into shards. */
    CRYSTAL_CAGE,
    /** 0.11.0 Crystal: the shard splits and hits up to 3 more enemies. */
    SHARD_SPLIT,
    /** 0.11.0 Spirit: heals the caster for part of the damage and steals mana from players. */
    LIFESTEAL,
    /** 0.12.0 Gravity: drags enemies around the hit point into it. */
    GRAVITY_PULL,
    /** 0.12.0 Light: blinds the target's screen with white light. */
    DAZZLE,
    /** 0.12.0 Darkness: a shadow hook yanks the target to the caster. */
    SHADOW_HOOK,
    /** 0.12.0 Nightmare: the target loses control (mobs wander, players' controls invert). */
    DISORIENT,
    /** 0.12.0 Time: heavy slow on movement and attacks. */
    CHRONO_SLOW,
    /** 0.13.0 Void: part of the damage is true damage (ignores resistance, protection and absorption). */
    TRUE_DAMAGE,
    /** 0.13.0 Reaper: bonus damage by missing health and healing is sealed. */
    EXECUTE,
    /** 0.13.0 Chaos: a random effect (burn, freeze, stun, launch, poison, weakness, levitation). */
    CHAOS_RANDOM,
    /** 0.13.0 Acid: armor is corroded (armor points down, armor durability eaten). */
    CORRODE,
    /** 0.13.0 Slime: sticky, very heavy slow. */
    STICKY
}
