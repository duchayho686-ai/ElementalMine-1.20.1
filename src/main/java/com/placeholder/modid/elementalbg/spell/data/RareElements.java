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
 * Rare elements (Gravity, Light, Darkness, Nightmare, Time, Phoenix, Dragon): 42 hand-written spells
 * (0.12.0, batch 3). Damage values already include the tier multiplier (Starter 1.0, Basic 1.1,
 * Fusion 1.25, Rare 1.4, Superior 1.6). Index 4 is the ultimate, index 5 the Ultra Ultimate.
 * No shield / armour spells: every slot attacks, moves or controls.
 */
public final class RareElements {

    private RareElements() {
    }

    private static Element element(String id) {
        return Objects.requireNonNull(ElementRegistry.get(id), "Unknown element " + id);
    }

    public static void register() {
        registerGravity();
        registerLight();
        registerDarkness();
        registerNightmare();
        registerTime();
        registerPhoenix();
        registerDragon();
    }

    private static void registerGravity() {
        Element e = element("gravity");
        // I. graviton orb: drags everything near the hit point into it
        SpellRegistry.register(Spell.builder(e, 0, "graviton_orb", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(13.3F)
                .range(44.0F).radius(2.5F).speed(1.8F).knockback(0.1F).statusTicks(40)
                .mechanic(SpellMechanic.GRAVITY_PULL)
                .build());
        // II. gravity well: a singularity gathers enemies, then implodes and flings them up
        SpellRegistry.register(Spell.builder(e, 1, "gravity_well", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.GRAVITY_WELL).mana(24.0F).cooldown(160).damage(5.0F)
                .range(28.0F).radius(5.5F).duration(80).statusTicks(40)
                .build());
        // III. 0.14.0 gravity ride: lifts a block out of the ground and rides it through the air while held
        SpellRegistry.register(Spell.builder(e, 2, "gravity_ride", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLOCK_RIDE).mana(6.0F).stamina(30.0F).cooldown(70)
                .damage(7.0F).range(10.0F).radius(4.0F).speed(2.4F).knockback(0.8F).duration(30).terrain(true)
                .build());
        // IV. gravity press: pins everything inside to the cracking ground (replaces Repulsion Field)
        SpellRegistry.register(Spell.builder(e, 3, "gravity_press", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.GRAVITY_PRESS).mana(26.0F).cooldown(180).damage(6.0F)
                .range(26.0F).radius(5.0F).duration(80).statusTicks(40).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "gravity_crush", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.GRAVITY_CRUSH).mana(65.0F).cooldown(1000).charge(30)
                .damage(10.5F).range(32.0F).radius(9.0F).duration(70).statusTicks(60).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: lifts every enemy into the sky, then a meteor slams them back down
        SpellRegistry.register(Spell.builder(e, 5, "gravity_meteor", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.GRAVITY_METEOR).mana(90.0F).cooldown(1500).charge(40)
                .damage(12.8F).range(36.0F).radius(9.0F).knockback(1.8F).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerLight() {
        Element e = element("light");
        // I. light spear: the fastest projectile in the mod, dazzles
        SpellRegistry.register(Spell.builder(e, 0, "light_spear", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(14.0F)
                .range(64.0F).radius(0.0F).speed(4.5F).knockback(0.3F).pierce(5).statusTicks(50)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "radiant_beam", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.LASER).mana(22.0F).cooldown(120).damage(2.5F)
                .range(36.0F).radius(1.0F).knockback(0.15F).duration(50).statusTicks(30)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        // III. light jump: a very long blink
        SpellRegistry.register(Spell.builder(e, 2, "flash_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(26.0F).radius(3.0F).knockback(0.6F).duration(4)
                .build());
        // IV. flash burst: white-out blinding flash (replaces Halo Shield)
        SpellRegistry.register(Spell.builder(e, 3, "flash_burst", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.FLASH_BURST).mana(22.0F).cooldown(160).damage(20.9F)
                .range(26.0F).radius(6.5F).knockback(0.6F).statusTicks(70)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "judgement_rain", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.HOLY_RAIN).mana(65.0F).cooldown(1000).charge(30)
                .damage(9.0F).range(32.0F).radius(9.0F).duration(110).statusTicks(60).maxTargets(20).heal(2.8F)
                .build());
        // VI. Ultra: lances of light from the sky on every enemy, then a blinding flash
        SpellRegistry.register(Spell.builder(e, 5, "sky_lances", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SKY_LANCES).mana(90.0F).cooldown(1500).charge(40)
                .damage(4.4F).range(36.0F).radius(10.0F).knockback(1.2F).duration(100).statusTicks(60).maxTargets(20)
                .build());
    }

    private static void registerDarkness() {
        Element e = element("darkness");
        // I. shadow orb: a shadow hook yanks the target to the caster
        SpellRegistry.register(Spell.builder(e, 0, "shadow_orb", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(40).damage(23.9F)
                .range(40.0F).radius(1.5F).speed(1.8F).knockback(0.0F).statusTicks(60)
                .mechanic(SpellMechanic.SHADOW_HOOK)
                .build());
        // II. dark fog: blinds everyone inside and hides the caster
        SpellRegistry.register(Spell.builder(e, 1, "dark_fog", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.DARK_FOG).mana(24.0F).cooldown(200).damage(8.5F)
                .range(26.0F).radius(7.0F).duration(140).statusTicks(40)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "shadow_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(22.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. shadow pit: the ground opens and swallows enemies (replaces Shadow Double)
        SpellRegistry.register(Spell.builder(e, 3, "shadow_pit", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SHADOW_PIT).mana(26.0F).cooldown(180).damage(5.0F)
                .range(26.0F).radius(5.0F).duration(80).statusTicks(40).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "eclipse", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.VORTEX).mana(60.0F).cooldown(900).charge(30)
                .damage(3.3F).range(32.0F).radius(9.0F).knockback(1.4F).duration(110).statusTicks(60).maxTargets(20)
                .build());
        // VI. Ultra: a dome of night with shadow hands, collapsing at the end
        SpellRegistry.register(Spell.builder(e, 5, "abyss", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ABYSS).mana(90.0F).cooldown(1500).charge(40)
                .damage(7.0F).range(32.0F).radius(11.0F).knockback(1.5F).duration(110).statusTicks(60).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerNightmare() {
        Element e = element("nightmare");
        // I. dread swarm: homing nightmares that scramble the target's control
        SpellRegistry.register(Spell.builder(e, 0, "dread_swarm", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(12.1F)
                .range(44.0F).radius(1.5F).speed(1.2F).knockback(0.2F).count(5).statusTicks(60)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "terror_wave", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SHOCKWAVE).mana(20.0F).cooldown(90).damage(16.2F)
                .radius(7.0F).knockback(1.2F).statusTicks(60)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        // III. nightmare stalk: appears behind the enemy under the crosshair and strikes
        SpellRegistry.register(Spell.builder(e, 2, "nightmare_stalk", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.SHADOW_BEHIND).mana(10.0F).stamina(25.0F).cooldown(80)
                .damage(6.0F).range(26.0F).radius(3.0F).duration(4).statusTicks(70)
                .build());
        // IV. phantom ambush: marks enemies, phantoms strike them five times (replaces Phantasm)
        SpellRegistry.register(Spell.builder(e, 3, "phantom_ambush", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.PHANTOM_AMBUSH).mana(26.0F).cooldown(180).damage(6.9F)
                .range(28.0F).radius(6.0F).statusTicks(60)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "endless_nightmare", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(2.6F).range(32.0F).radius(10.0F).knockback(0.6F).duration(130).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        // VI. Ultra: the area turns into a nightmare around the (invisible) caster
        SpellRegistry.register(Spell.builder(e, 5, "nightmare_realm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NIGHTMARE_REALM).mana(90.0F).cooldown(1500).charge(40)
                .damage(7.0F).radius(12.0F).knockback(1.4F).duration(120).statusTicks(80).maxTargets(20)
                .build());
    }

    private static void registerTime() {
        Element e = element("time");
        SpellRegistry.register(Spell.builder(e, 0, "chrono_bolt", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(13.8F)
                .range(52.0F).radius(0.0F).speed(2.8F).knockback(0.3F).pierce(4).statusTicks(60)
                .mechanic(SpellMechanic.CHRONO_SLOW)
                .build());
        // II. slow field: enemies and their projectiles move in slow motion
        SpellRegistry.register(Spell.builder(e, 1, "slow_field", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SLOW_FIELD).mana(24.0F).cooldown(200).damage(8.5F)
                .range(26.0F).radius(7.0F).duration(140)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "time_skip", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(22.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. rewind: back to where the caster was ~3 s ago with the health they had (replaces Rewind Field)
        SpellRegistry.register(Spell.builder(e, 3, "rewind", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.REWIND).mana(20.0F).cooldown(300)
                .damage(6.0F).radius(4.0F).duration(10)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "time_stop", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TIME_STOP).mana(70.0F).cooldown(1200).charge(30)
                .damage(55.8F).radius(11.0F).duration(110).statusTicks(40).maxTargets(20)
                .build());
        // VI. Ultra: time stops in a huge circle, then every hit lands at once
        SpellRegistry.register(Spell.builder(e, 5, "time_collapse", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TIME_COLLAPSE).mana(95.0F).cooldown(1600).charge(40)
                .damage(14.4F).radius(13.0F).knockback(1.6F).maxTargets(20)
                .build());
    }

    private static void registerPhoenix() {
        Element e = element("phoenix");
        SpellRegistry.register(Spell.builder(e, 0, "phoenix_feathers", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(2.1F)
                .range(40.0F).radius(2.0F).speed(1.8F).knockback(0.2F).count(7).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // II. healing flame around the caster: heals allies, burns enemies
        SpellRegistry.register(Spell.builder(e, 1, "healing_flame", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.HEALING_FLAME).mana(26.0F).cooldown(220).damage(4.0F)
                .radius(6.0F).knockback(0.8F).duration(120).heal(1.5F).statusTicks(60)
                .build());
        // III. phoenix glide: long steerable flight
        SpellRegistry.register(Spell.builder(e, 2, "phoenix_glide", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.FLIGHT).mana(8.0F).stamina(40.0F).cooldown(80)
                .damage(0.0F).speed(2.4F).duration(100)
                .build());
        // IV. fire wings: a wide sweep of burning wings (replaces Rebirth Flame)
        SpellRegistry.register(Spell.builder(e, 3, "fire_wings", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CONE_BLAST).mana(22.0F).cooldown(120).damage(6.2F)
                .range(10.0F).radius(8.0F).knockback(1.2F).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // V. phoenix descent also leaves a rebirth flame on the caster (15 s)
        SpellRegistry.register(Spell.builder(e, 4, "phoenix_descent", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.BEAST_CHARGE).mana(65.0F).cooldown(1000).charge(25)
                .damage(22.4F).range(48.0F).radius(3.2F).speed(1.4F).knockback(1.2F).statusTicks(80).maxTargets(20).heal(1.0F)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // VI. Ultra: rebirth for 30 s (revive at half health once), heal and three waves of fire
        SpellRegistry.register(Spell.builder(e, 5, "phoenix_rebirth", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.PHOENIX_REBIRTH).mana(90.0F).cooldown(1500).charge(30)
                .damage(8.0F).radius(10.0F).knockback(1.4F).heal(1.5F).statusTicks(80).maxTargets(20)
                .build());
    }

    private static void registerDragon() {
        Element e = element("dragon");
        SpellRegistry.register(Spell.builder(e, 0, "dragon_fireball", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(5.0F)
                .range(44.0F).radius(3.0F).speed(1.8F).knockback(0.6F).statusTicks(60).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "dragon_breath", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(28.0F).cooldown(140).damage(2.1F)
                .range(28.0F).radius(1.8F).knockback(0.25F).duration(50).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // III. claw pounce: leaps onto the enemy under the crosshair, three claw slashes
        SpellRegistry.register(Spell.builder(e, 2, "claw_pounce", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.CLAW_POUNCE).mana(8.0F).stamina(25.0F).cooldown(60)
                .damage(5.5F).range(18.0F).radius(2.8F).speed(1.8F).knockback(0.6F).duration(20)
                .build());
        // IV. dragon roar: stuns, weakens and blows enemies away (replaces Dragon Scales)
        SpellRegistry.register(Spell.builder(e, 3, "dragon_roar", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.DRAGON_ROAR).mana(22.0F).cooldown(160).damage(19.4F)
                .radius(8.0F).knockback(1.6F).statusTicks(50)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "dragon_rampage", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.BEAST_CHARGE).mana(65.0F).cooldown(1000).charge(25)
                .damage(40.3F).range(48.0F).radius(3.8F).speed(1.4F).knockback(1.2F).statusTicks(80).maxTargets(20)
                .build());
        // VI. Ultra: the caster becomes a dragon for 6 s, charging, trampling and breathing fire
        SpellRegistry.register(Spell.builder(e, 5, "dragon_form", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.DRAGON_FORM).mana(90.0F).cooldown(1500).charge(30)
                .damage(2.4F).radius(3.5F).speed(0.9F).knockback(1.2F).duration(120).statusTicks(60).maxTargets(20)
                .build());
    }
}
