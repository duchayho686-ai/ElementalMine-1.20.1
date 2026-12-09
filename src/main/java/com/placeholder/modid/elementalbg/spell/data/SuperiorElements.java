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
 * Superior elements (Void, Spectrum, Space, Reaper, Chaos, Aurora, Explosion, Illusion, Acid, Angel,
 * Slime, Technology, Creation, Solar): 84 hand-written spells (0.13.0, batch 4). Damage values already
 * include the tier multiplier (Starter 1.0, Basic 1.1, Fusion 1.25, Rare 1.4, Superior 1.6). Index 4 is the
 * ultimate, index 5 the Ultra Ultimate. No shield / armour spells: every slot attacks, moves or controls.
 */
public final class SuperiorElements {

    private SuperiorElements() {
    }

    private static Element element(String id) {
        return Objects.requireNonNull(ElementRegistry.get(id), "Unknown element " + id);
    }

    public static void register() {
        registerVoid();
        registerSpectrum();
        registerSpace();
        registerReaper();
        registerChaos();
        registerAurora();
        registerExplosion();
        registerIllusion();
        registerAcid();
        registerAngel();
        registerSlime();
        registerTechnology();
        registerCreation();
        registerSolar();
    }

    private static void registerVoid() {
        Element e = element("void");
        // I. void lance: pierces everything, part of the damage ignores all defences
        SpellRegistry.register(Spell.builder(e, 0, "void_lance", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(7.0F)
                .range(56.0F).radius(0.0F).speed(3.0F).knockback(0.3F).pierce(6)
                .mechanic(SpellMechanic.TRUE_DAMAGE)
                .build());
        // II. null field: enemy projectiles vanish around the caster, enemies inside take true damage
        SpellRegistry.register(Spell.builder(e, 1, "null_field", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.NULL_FIELD).mana(26.0F).cooldown(220).damage(2.0F)
                .radius(4.0F).duration(100)
                .mechanic(SpellMechanic.TRUE_DAMAGE)
                .build());
        // III. void gate: blink, leaving two linked portals behind (replaces Void Step)
        SpellRegistry.register(Spell.builder(e, 2, "void_gate", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.VOID_GATE).mana(10.0F).stamina(25.0F).cooldown(80)
                .damage(4.0F).range(20.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. void rift: a tear along the look swallows projectiles and drags enemies in (replaces Rift Ward)
        SpellRegistry.register(Spell.builder(e, 3, "void_rift", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.VOID_RIFT).mana(26.0F).cooldown(180).damage(1.4F)
                .range(18.0F).radius(2.5F).duration(70)
                .mechanic(SpellMechanic.TRUE_DAMAGE)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "oblivion", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.BLACK_HOLE).mana(70.0F).cooldown(1100).charge(35)
                .damage(2.6F).range(30.0F).radius(8.0F).knockback(1.6F).duration(120).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.TRUE_DAMAGE)
                .build());
        // VI. Ultra: a sphere of nothing erases everything inside (true damage, crater)
        SpellRegistry.register(Spell.builder(e, 5, "void_erasure", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.VOID_ERASURE).mana(95.0F).cooldown(1500).charge(40)
                .damage(18.0F).range(34.0F).radius(8.0F).knockback(1.0F).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerSpectrum() {
        Element e = element("spectrum");
        SpellRegistry.register(Spell.builder(e, 0, "prism_barrage", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(1.9F)
                .range(40.0F).radius(2.0F).speed(1.8F).knockback(0.2F).count(7).statusTicks(30)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        // II. rainbow fan: seven lasers sweep a fan in front of the caster (replaces Rainbow Beam)
        SpellRegistry.register(Spell.builder(e, 1, "rainbow_fan", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.RAINBOW_FAN).mana(28.0F).cooldown(160).damage(2.6F)
                .range(20.0F).radius(3.0F).statusTicks(30)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "refraction_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(22.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. amplifying prism: turns projectiles back and splits light into extra beams (replaces Mirror Ward)
        SpellRegistry.register(Spell.builder(e, 3, "amplifying_prism", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.PRISM_MIRROR).mana(24.0F).cooldown(200).damage(1.9F)
                .range(8.0F).radius(3.8F).duration(160)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "spectrum_storm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(2.4F).range(30.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        // VI. Ultra: seven colour beams fall one after another, then converge in a white blast
        SpellRegistry.register(Spell.builder(e, 5, "spectrum_cascade", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SPECTRUM_CASCADE).mana(92.0F).cooldown(1500).charge(40)
                .damage(12.6F).range(36.0F).radius(9.0F).knockback(1.2F).statusTicks(60).maxTargets(20).terrain(true)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
    }

    private static void registerSpace() {
        Element e = element("space");
        SpellRegistry.register(Spell.builder(e, 0, "star_orb", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(10.0F)
                .range(48.0F).radius(2.0F).speed(1.9F).knockback(0.4F).statusTicks(30)
                .mechanic(SpellMechanic.GRAVITY_PULL)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "cosmic_ray", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(28.0F).cooldown(140).damage(2.7F)
                .range(30.0F).radius(1.8F).knockback(0.25F).duration(50)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "warp", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(30.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. space slash: a huge cut rips space open; the tear keeps sucking enemies in (replaces Gravity Barrier)
        SpellRegistry.register(Spell.builder(e, 3, "space_slash", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SPACE_SLASH).mana(26.0F).cooldown(170).damage(4.5F)
                .radius(6.0F).knockback(0.4F).terrain(true)
                .build());
        // V. starfall: the old meteor storm, renamed
        SpellRegistry.register(Spell.builder(e, 4, "starfall", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.METEOR_STORM).mana(70.0F).cooldown(1100).charge(35)
                .damage(38.9F).range(32.0F).radius(9.0F).knockback(1.0F).duration(110).statusTicks(60).maxTargets(20)
                .terrain(true)
                .build());
        // VI. Ultra: black hole: pulls in every creature, item and projectile, then explodes
        SpellRegistry.register(Spell.builder(e, 5, "black_hole", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SINGULARITY).mana(95.0F).cooldown(1500).charge(40)
                .damage(9.0F).range(34.0F).radius(8.0F).knockback(2.0F).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerReaper() {
        Element e = element("reaper");
        // I. soul scythe: the more health the target lost, the harder it hits; blocks healing
        SpellRegistry.register(Spell.builder(e, 0, "soul_scythe", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(10.0F)
                .range(48.0F).radius(0.0F).speed(2.6F).knockback(0.3F).pierce(4).statusTicks(60)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
        // II. death mark: sigils on every enemy in the area, reaped all at once a moment later
        SpellRegistry.register(Spell.builder(e, 1, "death_mark", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.DEATH_MARK).mana(24.0F).cooldown(170).damage(12.6F)
                .range(24.0F).radius(4.0F).statusTicks(60)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
        // III. wraith walk: passes through walls and enemies, executing the weak on the way
        SpellRegistry.register(Spell.builder(e, 2, "wraith_walk", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.PHASE).mana(8.0F).stamina(25.0F).cooldown(60)
                .damage(5.0F).range(16.0F).radius(1.8F).knockback(0.3F).duration(6).statusTicks(60)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
        // IV. scythe spin: two scythes whirl around the caster (replaces Soul Shroud)
        SpellRegistry.register(Spell.builder(e, 3, "scythe_spin", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SCYTHE_SPIN).mana(24.0F).cooldown(150).damage(13.3F)
                .radius(3.2F).knockback(0.2F).statusTicks(60)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "grim_harvest", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.REAPER_SCYTHE).mana(65.0F).cooldown(1000).charge(25)
                .damage(36.0F).radius(8.0F).knockback(1.0F).statusTicks(60).maxTargets(20).heal(0.5F)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
        // VI. Ultra: Death rises behind the caster, swings three times, then reaps the weak
        SpellRegistry.register(Spell.builder(e, 5, "grim_reaper", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.GRIM_REAPER).mana(95.0F).cooldown(1500).charge(40)
                .damage(11.0F).radius(7.0F).knockback(1.0F).statusTicks(80).maxTargets(20).heal(0.5F)
                .mechanic(SpellMechanic.EXECUTE)
                .build());
    }

    private static void registerChaos() {
        Element e = element("chaos");
        SpellRegistry.register(Spell.builder(e, 0, "chaos_orbs", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(13.5F)
                .range(44.0F).radius(1.5F).speed(1.3F).knockback(0.2F).count(5).statusTicks(40)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "entropy_beam", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.LASER).mana(22.0F).cooldown(120).damage(3.4F)
                .range(34.0F).radius(1.0F).knockback(0.15F).duration(50).statusTicks(40)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
        // III. chaos blink: a flash jump; whoever stands at the arrival point gets a random effect
        SpellRegistry.register(Spell.builder(e, 2, "chaos_blink", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(40)
                .damage(4.0F).range(24.0F).radius(3.5F).knockback(0.6F).duration(4).statusTicks(40)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
        // IV. chaos field: unstable ground, random bursts and random effects (replaces Unstable Ward)
        SpellRegistry.register(Spell.builder(e, 3, "chaos_field", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CHAOS_FIELD).mana(26.0F).cooldown(180).damage(2.0F)
                .range(26.0F).radius(5.0F).knockback(0.6F).duration(80).statusTicks(40)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "pandemonium", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(3.9F).range(30.0F).radius(9.0F).knockback(0.8F).duration(120).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
        // VI. Ultra: a rain of chaos bolts of every colour, tearing the ground
        SpellRegistry.register(Spell.builder(e, 5, "chaos_rain", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.CHAOS_RAIN).mana(92.0F).cooldown(1500).charge(40)
                .damage(11.7F).range(36.0F).radius(9.0F).knockback(0.8F).duration(90).statusTicks(60).maxTargets(20)
                .terrain(true)
                .mechanic(SpellMechanic.CHAOS_RANDOM)
                .build());
    }

    private static void registerAurora() {
        Element e = element("aurora");
        SpellRegistry.register(Spell.builder(e, 0, "aurora_bolts", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(1.6F)
                .range(40.0F).radius(2.0F).speed(1.8F).knockback(0.2F).count(7).statusTicks(40)
                .mechanic(SpellMechanic.CHRONO_SLOW)
                .build());
        // II. aurora ribbons: waving bands of light hit many times, heal and hasten allies (replaces Borealis Ray)
        SpellRegistry.register(Spell.builder(e, 1, "aurora_ribbons", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.AURORA_RIBBON).mana(26.0F).cooldown(170).damage(1.9F)
                .range(26.0F).radius(4.5F).duration(60).heal(1.5F)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "aurora_glide", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.FLIGHT).mana(8.0F).stamina(40.0F).cooldown(90)
                .damage(0.0F).speed(2.2F).duration(90)
                .build());
        // IV. aurora veil: healing and speed aura that follows the caster (replaces the old field)
        SpellRegistry.register(Spell.builder(e, 3, "aurora_veil", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.HEAL_AURA).mana(28.0F).cooldown(280).damage(1.7F)
                .radius(6.0F).duration(160).heal(2.8F)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "polar_tempest", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(2.3F).range(30.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.CHRONO_SLOW)
                .build());
        // VI. Ultra: a sky-high aurora curtain; enemies freeze and burn, allies regenerate and run
        SpellRegistry.register(Spell.builder(e, 5, "aurora_curtain", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.AURORA_CURTAIN).mana(90.0F).cooldown(1500).charge(40)
                .damage(2.2F).range(34.0F).radius(9.0F).knockback(1.2F).duration(100).statusTicks(60).maxTargets(20)
                .heal(2.5F)
                .build());
    }

    private static void registerExplosion() {
        Element e = element("explosion");
        SpellRegistry.register(Spell.builder(e, 0, "grenade", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(10.5F)
                .range(44.0F).radius(3.0F).speed(1.8F).knockback(0.6F).terrain(true)
                .build());
        // II. time bomb: planted on the ground, counts down, then a big blast with a crater (replaces Blast Mine)
        SpellRegistry.register(Spell.builder(e, 1, "time_bomb", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.TIMED_BOMB).mana(24.0F).cooldown(150).damage(27.4F)
                .range(24.0F).radius(4.5F).knockback(1.4F).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "rocket_jump", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.LEAP).mana(6.0F).stamina(30.0F).cooldown(60)
                .damage(7.5F).range(12.0F).radius(3.5F).speed(2.8F).knockback(0.8F).duration(30).terrain(true)
                .build());
        // IV. minefield: six proximity mines around the aim point (replaces Blast Shell)
        SpellRegistry.register(Spell.builder(e, 3, "minefield", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.MINEFIELD).mana(26.0F).cooldown(220).damage(21.4F)
                .range(22.0F).radius(5.0F).knockback(1.2F).duration(200).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "megaton", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NOVA).mana(60.0F).cooldown(900).charge(30)
                .damage(46.4F).range(32.0F).radius(8.0F).knockback(1.4F).statusTicks(100).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: nuclear blast: siren, flash, mushroom cloud and fallout
        SpellRegistry.register(Spell.builder(e, 5, "nuke", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NUKE).mana(100.0F).cooldown(1600).charge(45)
                .damage(14.0F).range(36.0F).radius(10.0F).knockback(2.2F).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerIllusion() {
        Element e = element("illusion");
        SpellRegistry.register(Spell.builder(e, 0, "mirage_bolts", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(13.5F)
                .range(44.0F).radius(1.5F).speed(1.3F).knockback(0.2F).count(5).statusTicks(40)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "hallucination", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SHOCKWAVE).mana(20.0F).cooldown(90).damage(17.1F)
                .radius(5.0F).knockback(1.0F).statusTicks(50)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        // III. swap: trade places with the enemy under the crosshair (replaces Mirage Step)
        SpellRegistry.register(Spell.builder(e, 2, "swap", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.SWAP_PLACES).mana(10.0F).stamina(25.0F).cooldown(80)
                .damage(5.0F).range(30.0F).radius(3.0F).knockback(0.4F).duration(4).statusTicks(50)
                .build());
        SpellRegistry.register(Spell.builder(e, 3, "mirror_image", SpellArchetype.SHIELD_COUNTER)
                .shape(SpellShape.DECOY).mana(24.0F).cooldown(240).damage(5.0F)
                .radius(4.0F).knockback(0.8F).duration(120)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "illusion_army", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ILLUSION_CLONES).mana(60.0F).cooldown(1000).charge(20)
                .damage(28.8F).radius(4.0F).knockback(1.0F).duration(120).count(5).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
        // VI. Ultra: a ring of mirrors traps enemies while mirror doubles strike from every side
        SpellRegistry.register(Spell.builder(e, 5, "mirror_maze", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.MIRROR_MAZE).mana(90.0F).cooldown(1500).charge(35)
                .damage(20.6F).radius(7.0F).knockback(1.0F).duration(110).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.DISORIENT)
                .build());
    }

    private static void registerAcid() {
        Element e = element("acid");
        SpellRegistry.register(Spell.builder(e, 0, "acid_spit", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(9.5F)
                .range(44.0F).radius(2.0F).speed(1.8F).knockback(0.3F).statusTicks(60)
                .mechanic(SpellMechanic.CORRODE)
                .build());
        // II. corrosive pool: a bubbling acid puddle eats armor and flesh (replaces the old trap)
        SpellRegistry.register(Spell.builder(e, 1, "corrosive_pool", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.GOO_POOL).mana(22.0F).cooldown(160).damage(2.2F)
                .range(24.0F).radius(4.0F).duration(100).statusTicks(60)
                .mechanic(SpellMechanic.CORRODE)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "acid_slide", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(5.0F).range(14.0F).radius(1.8F).speed(2.2F).knockback(0.5F).duration(8).statusTicks(60)
                .mechanic(SpellMechanic.CORRODE)
                .build());
        // IV. acid spray: a wide cone of acid (replaces Toxic Shell)
        SpellRegistry.register(Spell.builder(e, 3, "acid_spray", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CONE_BLAST).mana(22.0F).cooldown(120).damage(9.0F)
                .range(14.0F).radius(6.0F).knockback(0.6F).statusTicks(60)
                .mechanic(SpellMechanic.CORRODE)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "acid_downpour", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(3.7F).range(30.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.CORRODE)
                .build());
        // VI. Ultra: acid clouds pour down, armor melts, the ground is eaten away
        SpellRegistry.register(Spell.builder(e, 5, "acid_deluge", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ACID_DELUGE).mana(90.0F).cooldown(1500).charge(40)
                .damage(3.4F).range(34.0F).radius(9.0F).knockback(1.0F).duration(100).statusTicks(80).maxTargets(20)
                .terrain(true)
                .mechanic(SpellMechanic.CORRODE)
                .build());
    }

    private static void registerAngel() {
        Element e = element("angel");
        // I. holy feathers: feathers that seek their own targets (replaces Holy Arrows)
        SpellRegistry.register(Spell.builder(e, 0, "holy_feathers", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(55).damage(13.5F)
                .range(48.0F).radius(1.5F).speed(1.4F).knockback(0.2F).count(6)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "divine_beam", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.LASER).mana(22.0F).cooldown(120).damage(2.3F)
                .range(36.0F).radius(1.0F).knockback(0.15F).duration(50).statusTicks(40)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        // III. angel wings: long free flight
        SpellRegistry.register(Spell.builder(e, 2, "angel_wings", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.FLIGHT).mana(10.0F).stamina(40.0F).cooldown(120)
                .damage(0.0F).speed(2.4F).duration(160)
                .build());
        // IV. purify: cleanses every harmful effect from the caster and allies, heals, smites (replaces Sanctuary)
        SpellRegistry.register(Spell.builder(e, 3, "purify", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.PURIFY).mana(26.0F).cooldown(260).damage(6.0F)
                .radius(5.0F).knockback(0.8F).heal(4.0F)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "heavens_rain", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.HOLY_RAIN).mana(65.0F).cooldown(1000).charge(30)
                .damage(9.6F).range(30.0F).radius(8.0F).duration(100).statusTicks(60).maxTargets(20).heal(3.2F)
                .build());
        // VI. Ultra: a pillar of heavenly judgement slams down and keeps burning
        SpellRegistry.register(Spell.builder(e, 5, "heavenly_judgement", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.HEAVEN_PILLAR).mana(92.0F).cooldown(1500).charge(40)
                .damage(9.0F).range(36.0F).radius(8.0F).knockback(1.2F).statusTicks(60).maxTargets(20).heal(2.0F)
                .terrain(true)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
    }

    private static void registerSlime() {
        Element e = element("slime");
        SpellRegistry.register(Spell.builder(e, 0, "slime_glob", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(9.5F)
                .range(44.0F).radius(2.0F).speed(1.8F).knockback(0.4F).statusTicks(40)
                .mechanic(SpellMechanic.STICKY)
                .build());
        // II. sticky puddle: glues feet to the ground (replaces Slime Pit)
        SpellRegistry.register(Spell.builder(e, 1, "slime_puddle", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.GOO_POOL).mana(22.0F).cooldown(160).damage(2.1F)
                .range(24.0F).radius(4.2F).duration(100).statusTicks(40)
                .mechanic(SpellMechanic.STICKY)
                .build());
        // III. bounce: a very high, very fast springy jump
        SpellRegistry.register(Spell.builder(e, 2, "bounce", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.LEAP).mana(6.0F).stamina(30.0F).cooldown(55)
                .damage(7.0F).range(12.0F).radius(3.5F).speed(3.2F).knockback(1.0F).duration(30).statusTicks(40)
                .mechanic(SpellMechanic.STICKY)
                .build());
        // IV. bounce dome: projectiles bounce back at the shooter, enemies are flung off (replaces Slime Wall)
        SpellRegistry.register(Spell.builder(e, 3, "bounce_dome", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.BOUNCE_DOME).mana(26.0F).cooldown(240).damage(7.6F)
                .radius(3.0F).knockback(1.2F).duration(100).statusTicks(40)
                .mechanic(SpellMechanic.STICKY)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "slime_deluge", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TIDAL_WAVE).mana(60.0F).cooldown(900).charge(30)
                .damage(35.6F).range(32.0F).radius(8.0F).knockback(1.4F).duration(64).statusTicks(60).maxTargets(20)
                .terrain(true)
                .mechanic(SpellMechanic.STICKY)
                .build());
        // VI. Ultra: a giant slime crashes down and splits into slimes that hop outward
        SpellRegistry.register(Spell.builder(e, 5, "giant_slime", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.GIANT_SLIME).mana(90.0F).cooldown(1500).charge(40)
                .damage(25.1F).range(34.0F).radius(8.0F).knockback(1.4F).statusTicks(60).maxTargets(20)
                .mechanic(SpellMechanic.STICKY)
                .build());
    }

    private static void registerTechnology() {
        Element e = element("technology");
        // I. homing missiles (replaces Laser Bullets)
        SpellRegistry.register(Spell.builder(e, 0, "homing_missiles", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(55).damage(8.4F)
                .range(48.0F).radius(2.0F).speed(1.5F).knockback(0.4F).count(5)
                .build());
        // II. laser cannon
        SpellRegistry.register(Spell.builder(e, 1, "plasma_cannon", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(28.0F).cooldown(140).damage(1.4F)
                .range(32.0F).radius(1.8F).knockback(0.3F).duration(50)
                .build());
        // III. jet boost: jet-pack flight (replaces the dash)
        SpellRegistry.register(Spell.builder(e, 2, "jet_boost", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.FLIGHT).mana(8.0F).stamina(40.0F).cooldown(90)
                .damage(0.0F).speed(2.8F).duration(80)
                .build());
        // IV. missile salvo: locks on, then missiles fall from the sky (replaces Energy Shield)
        SpellRegistry.register(Spell.builder(e, 3, "missile_salvo", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.MISSILE_SALVO).mana(26.0F).cooldown(190).damage(2.6F)
                .range(30.0F).radius(5.0F).knockback(0.8F).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "orbital_strike", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ORBITAL_STRIKE).mana(60.0F).cooldown(900).charge(30)
                .damage(19.8F).range(40.0F).radius(6.0F).knockback(1.4F).duration(56).statusTicks(100).maxTargets(20)
                .terrain(true)
                .build());
        // VI. Ultra: five orbital lasers lock onto enemies and track them, then converge
        SpellRegistry.register(Spell.builder(e, 5, "orbital_array", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ORBITAL_ARRAY).mana(95.0F).cooldown(1500).charge(40)
                .damage(3.2F).range(40.0F).radius(8.0F).knockback(1.4F).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerCreation() {
        Element e = element("creation");
        SpellRegistry.register(Spell.builder(e, 0, "creation_orbs", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(13.5F)
                .range(44.0F).radius(1.5F).speed(1.2F).knockback(0.2F).count(5)
                .build());
        // II. turret: builds a turret that fires at the nearest enemy (replaces Genesis Pillars)
        SpellRegistry.register(Spell.builder(e, 1, "turret", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.TURRET).mana(26.0F).cooldown(260).damage(11.4F)
                .range(10.0F).radius(8.0F).knockback(0.3F).duration(140)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "creation_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(50)
                .damage(3.5F).range(22.0F).radius(3.0F).knockback(0.5F).duration(4)
                .build());
        // IV. rampart: a stone rampart rises in front (and erupts under enemies)
        SpellRegistry.register(Spell.builder(e, 3, "rampart", SpellArchetype.SHIELD_COUNTER)
                .shape(SpellShape.WALL).mana(22.0F).cooldown(200).damage(6.0F)
                .radius(4.0F).knockback(0.8F).duration(160).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "genesis_tower", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NOVA).mana(60.0F).cooldown(900).charge(30)
                .damage(46.4F).range(32.0F).radius(7.0F).knockback(1.4F).statusTicks(100).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: a battle fortress: ring of walls with four turrets around the caster
        SpellRegistry.register(Spell.builder(e, 5, "battle_fortress", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.FORTRESS).mana(90.0F).cooldown(1500).charge(40)
                .damage(5.0F).radius(6.0F).knockback(0.5F).duration(120).statusTicks(60).maxTargets(20).terrain(true)
                .build());
    }

    private static void registerSolar() {
        Element e = element("solar");
        SpellRegistry.register(Spell.builder(e, 0, "sunfire_orb", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(5.5F)
                .range(44.0F).radius(2.0F).speed(1.9F).knockback(0.4F).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "solar_beam", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(28.0F).cooldown(140).damage(1.7F)
                .range(30.0F).radius(1.8F).knockback(0.25F).duration(50).statusTicks(40)
                .mechanic(SpellMechanic.DAZZLE)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "sun_dash", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(5.0F).range(14.0F).radius(1.8F).speed(2.2F).knockback(0.5F).duration(8).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // IV. corona: blinding flash, then a blazing ring burns whoever comes close (replaces Corona Shield)
        SpellRegistry.register(Spell.builder(e, 3, "corona", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CORONA).mana(26.0F).cooldown(220).damage(4.0F)
                .radius(3.5F).knockback(0.5F).duration(120).statusTicks(40)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "supernova", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SUN_FALL).mana(60.0F).cooldown(900).charge(30)
                .damage(26.6F).range(32.0F).radius(9.0F).knockback(1.6F).duration(60).statusTicks(100).maxTargets(20)
                .terrain(true)
                .build());
        // VI. Ultra: an artificial sun hovers and burns, then collapses into a blast
        SpellRegistry.register(Spell.builder(e, 5, "artificial_sun", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ARTIFICIAL_SUN).mana(95.0F).cooldown(1500).charge(40)
                .damage(6.0F).range(36.0F).radius(8.0F).knockback(1.6F).statusTicks(60).maxTargets(20).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
    }
}
