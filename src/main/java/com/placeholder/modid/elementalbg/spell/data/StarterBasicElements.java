package com.placeholder.modid.elementalbg.spell.data;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import com.placeholder.modid.elementalbg.spell.SpellMechanic;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SpellShape;

import java.util.Objects;

/**
 * Starter (Fire, Water, Grass) and Basic (Wind, Storm, Earth, Sound) elements: 35 spells.
 * Damage values already include the tier multiplier (Starter 1.0, Basic 1.1, Fusion 1.25, Rare 1.4,
 * Superior 1.6). Index 4 is the ultimate, index 5 the Ultra Ultimate (both charge with a magic circle).
 * <p>
 * 0.10.0 (batch 1): every kit rewritten around the element's own combat mechanics; armor spells are
 * gone (replaced by attack / crowd-control / area spells). Values here are raw: {@link Spell} applies
 * the global size, range, duration and force passes.
 */
public final class StarterBasicElements {

    private StarterBasicElements() {
    }

    private static Element element(String id) {
        return Objects.requireNonNull(ElementRegistry.get(id), "Unknown element " + id);
    }

    public static void register() {
        registerFire();
        registerWater();
        registerGrass();
        registerWind();
        registerStorm();
        registerEarth();
        registerSound();
    }

    private static void registerFire() {
        Element e = element("fire");
        // I. exploding fireball: crater + burn DoT
        SpellRegistry.register(Spell.builder(e, 0, "fireball", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(3.9F)
                .range(40.0F).radius(2.2F).speed(1.8F).knockback(0.6F).statusTicks(60).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // II. flamethrower that keeps targets burning
        SpellRegistry.register(Spell.builder(e, 1, "flame_lance", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.LASER).mana(22.0F).cooldown(120).damage(1.3F)
                .range(22.0F).radius(0.9F).knockback(0.2F).duration(40).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // III. blazing dash
        SpellRegistry.register(Spell.builder(e, 2, "blaze_rush", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(4.0F).range(12.0F).radius(1.8F).speed(1.8F).knockback(0.6F).duration(8).statusTicks(60)
                .build());
        // IV. meteor rain (replaces Ember Ward)
        SpellRegistry.register(Spell.builder(e, 3, "meteor_rain", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.METEOR_SHOWER).mana(30.0F).cooldown(200).damage(5.1F)
                .range(30.0F).radius(5.0F).duration(70).knockback(0.8F).statusTicks(80).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "inferno_nova", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NOVA).mana(60.0F).cooldown(900).charge(30)
                .damage(24.0F).range(32.0F).radius(7.5F).knockback(1.6F).statusTicks(100).maxTargets(20).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // VI. Ultra: a giant meteor from the sky, crater and burning ground
        SpellRegistry.register(Spell.builder(e, 5, "cataclysm_meteor", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.GIANT_METEOR).mana(90.0F).cooldown(1500).charge(40)
                .damage(17.3F).range(40.0F).radius(8.0F).knockback(2.0F).duration(110).statusTicks(100).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerWater() {
        Element e = element("water");
        // I. bubble prison: the target floats helpless inside a bubble
        SpellRegistry.register(Spell.builder(e, 0, "bubble_prison", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(14.0F).cooldown(60).damage(9.4F)
                .range(36.0F).radius(1.2F).speed(1.4F).knockback(0.2F).statusTicks(46)
                .mechanic(SpellMechanic.BUBBLE_PRISON)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "torrent", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(24.0F).cooldown(120).damage(2.6F)
                .range(24.0F).radius(1.6F).knockback(0.6F).duration(40)
                .build());
        // III. wave surf: steerable ride that drags enemies along
        SpellRegistry.register(Spell.builder(e, 2, "wave_surf", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.SURF).mana(8.0F).stamina(25.0F).cooldown(90)
                .damage(5.0F).range(20.0F).radius(2.0F).speed(0.95F).knockback(0.6F).duration(36)
                .build());
        // IV. whirlpool pull (replaces Aqua Dome)
        SpellRegistry.register(Spell.builder(e, 3, "whirlpool", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.WHIRLPOOL).mana(26.0F).cooldown(220).damage(2.1F)
                .range(24.0F).radius(4.5F).duration(90).knockback(0.4F).statusTicks(40)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "maelstrom", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TIDAL_WAVE).mana(60.0F).cooldown(900).charge(30)
                .damage(32.4F).range(28.0F).radius(8.0F).knockback(1.4F).duration(64).statusTicks(60).maxTargets(20)
                .build());
        // VI. Ultra: giant maelstrom, geyser eruption at the end
        SpellRegistry.register(Spell.builder(e, 5, "great_maelstrom", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.MAELSTROM).mana(90.0F).cooldown(1500).charge(40)
                .damage(6.0F).range(34.0F).radius(8.0F).knockback(1.6F).duration(120).statusTicks(80).maxTargets(20)
                .build());
    }

    private static void registerGrass() {
        Element e = element("grass");
        SpellRegistry.register(Spell.builder(e, 0, "thorn_volley", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(3.0F)
                .range(36.0F).radius(2.0F).speed(1.7F).knockback(0.3F).count(7)
                .build());
        // II. roots burst from the ground and bind
        SpellRegistry.register(Spell.builder(e, 1, "root_bind", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.ROOT_BIND).mana(20.0F).cooldown(140).damage(9.0F)
                .range(24.0F).radius(3.2F).duration(80).statusTicks(50)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "vine_leap", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.LEAP).mana(6.0F).stamina(30.0F).cooldown(70)
                .damage(5.0F).range(10.0F).radius(3.2F).speed(2.2F).knockback(0.6F).duration(30).statusTicks(40)
                .mechanic(SpellMechanic.ROOT_BIND)
                .build());
        // IV. poison spores (replaces Healing Bloom)
        SpellRegistry.register(Spell.builder(e, 3, "poison_spores", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SPORE_CLOUD).mana(22.0F).cooldown(200).damage(3.0F)
                .range(24.0F).radius(3.6F).duration(120).statusTicks(60)
                .build());
        // V. thorn forest
        SpellRegistry.register(Spell.builder(e, 4, "thorn_forest", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.THORN_FOREST).mana(60.0F).cooldown(900).charge(30)
                .damage(3.9F).range(30.0F).radius(8.0F).knockback(0.6F).duration(140).statusTicks(80).maxTargets(20)
                .heal(1.0F)
                .build());
        // VI. Ultra: world tree
        SpellRegistry.register(Spell.builder(e, 5, "world_tree", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.WORLD_TREE).mana(90.0F).cooldown(1500).charge(40)
                .damage(3.3F).range(34.0F).radius(8.0F).knockback(1.4F).duration(140).statusTicks(80).maxTargets(20)
                .heal(2.0F)
                .build());
    }

    private static void registerWind() {
        Element e = element("wind");
        SpellRegistry.register(Spell.builder(e, 0, "gale_blades", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(3.0F)
                .range(36.0F).radius(2.0F).speed(1.7F).knockback(0.8F).count(6)
                .build());
        // II. launch combo: thrown up, then slammed down
        SpellRegistry.register(Spell.builder(e, 1, "updraft", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.UPDRAFT).mana(20.0F).cooldown(110).damage(9.0F)
                .range(24.0F).radius(3.0F).knockback(0.5F)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "tailwind", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.FLIGHT).mana(8.0F).stamina(40.0F).cooldown(100)
                .damage(0.0F).speed(2.0F).duration(70)
                .build());
        // IV. travelling cyclone (replaces Gust Barrier)
        SpellRegistry.register(Spell.builder(e, 3, "cyclone", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CYCLONE).mana(24.0F).cooldown(160).damage(5.4F)
                .range(20.0F).radius(2.4F).duration(70).knockback(0.8F)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "tornado", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TORNADO).mana(60.0F).cooldown(900).charge(30)
                .damage(4.4F).range(28.0F).radius(8.0F).knockback(1.4F).duration(100).statusTicks(60).maxTargets(20)
                .build());
        // VI. Ultra: superstorm with three orbiting tornadoes
        SpellRegistry.register(Spell.builder(e, 5, "superstorm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SUPERSTORM).mana(90.0F).cooldown(1500).charge(40)
                .damage(6.5F).range(36.0F).radius(8.0F).knockback(1.6F).duration(140).statusTicks(60).maxTargets(20)
                .build());
    }

    private static void registerStorm() {
        Element e = element("storm");
        // I. chain lightning: always arcs to up to 5 more enemies
        SpellRegistry.register(Spell.builder(e, 0, "chain_lightning", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(4.5F)
                .range(48.0F).radius(0.0F).speed(2.6F).knockback(0.3F).pierce(2)
                .mechanic(SpellMechanic.CHAIN_LIGHTNING)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "thunder_beam", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.LASER).mana(22.0F).cooldown(120).damage(1.4F)
                .range(28.0F).radius(0.8F).knockback(0.2F).duration(40)
                .build());
        // III. lightning teleport: blink that strikes along the path
        SpellRegistry.register(Spell.builder(e, 2, "lightning_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(60)
                .damage(4.0F).range(16.0F).radius(2.5F).knockback(0.5F).duration(4)
                .build());
        // IV. heaven's thunder (replaces Static Field)
        SpellRegistry.register(Spell.builder(e, 3, "heavens_thunder", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.THUNDER_STRIKE).mana(22.0F).cooldown(140).damage(2.8F)
                .range(36.0F).radius(3.4F).knockback(0.6F).statusTicks(30).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "thunderstorm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.THUNDERSTORM).mana(60.0F).cooldown(900).charge(30)
                .damage(2.4F).range(28.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(80).maxTargets(20)
                .build());
        // VI. Ultra: thunder god
        SpellRegistry.register(Spell.builder(e, 5, "thunder_god", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.THUNDER_GOD).mana(90.0F).cooldown(1500).charge(40)
                .damage(1.8F).range(36.0F).radius(8.0F).knockback(1.6F).duration(120).statusTicks(60).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerEarth() {
        Element e = element("earth");
        SpellRegistry.register(Spell.builder(e, 0, "boulder_toss", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(10.9F)
                .range(40.0F).radius(2.4F).speed(1.6F).knockback(0.8F).terrain(true)
                .mechanic(SpellMechanic.STAGGER_UP)
                .build());
        // II. stone spikes erupting in a line
        SpellRegistry.register(Spell.builder(e, 1, "stone_spikes", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SPIKE_LINE).mana(22.0F).cooldown(110).damage(19.7F)
                .range(22.0F).radius(2.4F).knockback(1.0F).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "seismic_leap", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.LEAP).mana(6.0F).stamina(30.0F).cooldown(70)
                .damage(5.0F).range(10.0F).radius(3.2F).speed(2.2F).knockback(0.8F).duration(30).terrain(true)
                .build());
        // IV. earth wall: bursts out of the ground (launch + stun), blocks projectiles
        SpellRegistry.register(Spell.builder(e, 3, "stone_wall", SpellArchetype.SHIELD_COUNTER)
                .shape(SpellShape.WALL).mana(22.0F).cooldown(200).damage(5.0F)
                .radius(3.5F).duration(160).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "tectonic_quake", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.QUAKE).mana(60.0F).cooldown(900).charge(30)
                .damage(18.0F).range(32.0F).radius(9.0F).knockback(1.4F).duration(40).statusTicks(100).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: tectonic rift
        SpellRegistry.register(Spell.builder(e, 5, "tectonic_rift", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TECTONIC_RIFT).mana(90.0F).cooldown(1500).charge(40)
                .damage(17.2F).range(30.0F).radius(6.0F).knockback(1.0F).duration(70).statusTicks(80).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerSound() {
        Element e = element("sound");
        // I. sound wave: flies through walls and every enemy
        SpellRegistry.register(Spell.builder(e, 0, "sonic_wave", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(14.0F).cooldown(45).damage(9.4F)
                .range(40.0F).radius(1.8F).speed(1.6F).knockback(0.8F).count(1)
                .phasing(true)
                .build());
        // II. resonance: stunning shockwave
        SpellRegistry.register(Spell.builder(e, 1, "resonance_blast", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SHOCKWAVE).mana(22.0F).cooldown(120).damage(19.4F)
                .radius(5.0F).knockback(1.0F)
                .mechanic(SpellMechanic.RESONANCE_STUN)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "echo_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(3.6F).range(12.0F).radius(1.8F).speed(1.8F).knockback(0.6F).duration(8)
                .build());
        // IV. sonic boom cone through walls (replaces Sound Barrier)
        SpellRegistry.register(Spell.builder(e, 3, "sonic_boom", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CONE_BLAST).mana(24.0F).cooldown(140).damage(12.0F)
                .range(18.0F).radius(3.0F).knockback(1.4F).statusTicks(80)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "deafening_symphony", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.QUAKE).mana(60.0F).cooldown(900).charge(30)
                .damage(20.7F).range(28.0F).radius(9.0F).knockback(1.2F).duration(40).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.RESONANCE_STUN)
                .build());
        // VI. Ultra: sonic cataclysm
        SpellRegistry.register(Spell.builder(e, 5, "sonic_cataclysm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SONIC_CATACLYSM).mana(90.0F).cooldown(1500).charge(40)
                .damage(7.0F).range(28.0F).radius(8.0F).knockback(1.4F).duration(100).statusTicks(80).maxTargets(20)
                .build());
    }
}
