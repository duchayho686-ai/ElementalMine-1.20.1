package com.placeholder.modid.elementalbg.spell;

/**
 * 0.20.0: the natural character of an element, shared by server and client. It decides how the aftermath of a hit
 * looks and behaves (burning ground, puddle, thorns, residual arcs, frost...), how a summon is decorated and which
 * natural phenomenon the terrain resonance aura shows. Pure data, no Minecraft client classes.
 */
public enum ElementNature {
    /** Burning ground: flames and embers rise from a scorched patch. */
    BLAZE,
    /** Molten pool: glowing crust with bubbles and heat. */
    MAGMA,
    /** Puddle: ripples spread and droplets splash. */
    TIDE,
    /** Thorns and vines sprout, leaves and petals drift. */
    VERDANT,
    /** A lingering whirlwind. */
    GALE,
    /** Residual arcs crawl over the ground. */
    THUNDER,
    /** Cracked ground with jagged rock spikes. */
    STONE,
    /** Frost field with ice spikes and snowflakes. */
    FROST,
    /** Crystal shards jut out and refract light. */
    CRYSTAL,
    /** Pulsing sound rings and notes. */
    ECHO,
    /** Holy light pillar and rays. */
    RADIANT,
    /** Shadow pool with reaching tendrils. */
    SHADOW,
    /** A small rift that pulls inward, stars spiral into it. */
    VOID,
    /** A clock sigil ticking on the ground. */
    CHRONO,
    /** Bubbling corrosive goo. */
    CORROSIVE,
    /** Wisps circling a soft glow. */
    SPIRIT,
    /** Shifting arcane glyphs and colors. */
    ARCANE;

    public static ElementNature of(String elementId) {
        return switch (elementId) {
            case "fire", "phoenix", "dragon", "explosion" -> BLAZE;
            case "lava" -> MAGMA;
            case "water" -> TIDE;
            case "grass", "nature", "creation" -> VERDANT;
            case "wind" -> GALE;
            case "storm", "plasma", "technology" -> THUNDER;
            case "earth", "gravity" -> STONE;
            case "ice", "aurora" -> FROST;
            case "crystal", "spectrum" -> CRYSTAL;
            case "sound" -> ECHO;
            case "light", "angel", "solar" -> RADIANT;
            case "darkness", "nightmare", "reaper" -> SHADOW;
            case "void", "space" -> VOID;
            case "time" -> CHRONO;
            case "acid", "slime" -> CORROSIVE;
            case "spirit" -> SPIRIT;
            default -> ARCANE;
        };
    }
}
