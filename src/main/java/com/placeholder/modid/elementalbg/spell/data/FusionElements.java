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
 * Common Fusion elements (Lava, Ice, Nature, Plasma, Crystal, Spirit): 36 spells (0.11.0 batch 2:
 * every kit hand written, index 5 is the Ultra Ultimate).
 * Damage values already include the tier multiplier (Starter 1.0, Basic 1.1, Fusion 1.25, Rare 1.4,
 * Superior 1.6). Index 4 is always the ultimate (charge + magic circle).
 */
public final class FusionElements {

    private FusionElements() {
    }

    private static Element element(String id) {
        return Objects.requireNonNull(ElementRegistry.get(id), "Unknown element " + id);
    }

    public static void register() {
        registerLava();
        registerIce();
        registerNature();
        registerPlasma();
        registerCrystal();
        registerSpirit();
    }

    private static void registerLava() {
        Element e = element("lava");
        // I. magma bomb: crater + burn
        SpellRegistry.register(Spell.builder(e, 0, "magma_orb", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(12.0F).cooldown(30).damage(4.1F)
                .range(40.0F).radius(2.2F).speed(1.7F).knockback(0.6F).statusTicks(60).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // II. magma pool: heavy slow + burn
        SpellRegistry.register(Spell.builder(e, 1, "magma_pool", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.LAVA_POOL).mana(24.0F).cooldown(180).damage(3.4F)
                .range(26.0F).radius(4.2F).duration(120).statusTicks(60)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "molten_rush", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(4.5F).range(12.0F).radius(1.8F).speed(1.8F).knockback(0.6F).duration(8).statusTicks(60)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // IV. volcanic geysers erupting one after another along the look (replaces Obsidian Wall)
        SpellRegistry.register(Spell.builder(e, 3, "magma_geysers", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.MAGMA_GEYSERS).mana(26.0F).cooldown(150).damage(4.6F)
                .range(20.0F).radius(2.2F).knockback(1.0F).statusTicks(60).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "volcanic_cataclysm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.VOLCANO).mana(60.0F).cooldown(900).charge(30)
                .damage(3.9F).range(32.0F).radius(8.0F).knockback(1.0F).duration(100).statusTicks(100).maxTargets(20).terrain(true)
                .mechanic(SpellMechanic.SCORCH)
                .build());
        // VI. Ultra: lava flood with volcanic bombs, eruption at the end
        SpellRegistry.register(Spell.builder(e, 5, "lava_apocalypse", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.LAVA_FLOOD).mana(90.0F).cooldown(1500).charge(40)
                .damage(3.5F).range(32.0F).radius(8.0F).knockback(1.6F).duration(110).statusTicks(100).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerIce() {
        Element e = element("ice");
        SpellRegistry.register(Spell.builder(e, 0, "frost_shards", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.BARRAGE).mana(16.0F).cooldown(50).damage(3.4F)
                .range(36.0F).radius(2.0F).speed(1.7F).knockback(0.3F).count(6).statusTicks(40)
                .build());
        // II. glacial prison: the target is frozen solid in a block of ice
        SpellRegistry.register(Spell.builder(e, 1, "glacial_prison", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(16.0F).cooldown(90).damage(9.0F)
                .range(36.0F).radius(1.4F).speed(1.6F).knockback(0.1F).statusTicks(50)
                .mechanic(SpellMechanic.FREEZE)
                .build());
        // III. ice slide: steerable glide that lays an ice road
        SpellRegistry.register(Spell.builder(e, 2, "ice_slide", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.ICE_SLIDE).mana(8.0F).stamina(25.0F).cooldown(90)
                .damage(4.5F).range(22.0F).radius(2.0F).speed(1.05F).knockback(0.5F).duration(40).statusTicks(40)
                .terrain(true)
                .build());
        // IV. blizzard (replaces Ice Wall)
        SpellRegistry.register(Spell.builder(e, 3, "blizzard", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.BLIZZARD).mana(26.0F).cooldown(200).damage(3.0F)
                .range(26.0F).radius(5.0F).duration(120).statusTicks(40)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "absolute_zero", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(1.8F).range(28.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(80).maxTargets(20)
                .build());
        // VI. Ultra: ice age, everything inside freezes solid then shatters
        SpellRegistry.register(Spell.builder(e, 5, "ice_age", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.ICE_AGE).mana(90.0F).cooldown(1500).charge(40)
                .damage(8.0F).range(32.0F).radius(9.0F).knockback(1.4F).statusTicks(80).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerNature() {
        Element e = element("nature");
        SpellRegistry.register(Spell.builder(e, 0, "seed_swarm", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(10.2F)
                .range(40.0F).radius(1.5F).speed(1.2F).knockback(0.2F).count(5)
                .build());
        // II. charged vines: hook, drag and shock
        SpellRegistry.register(Spell.builder(e, 1, "charged_vines", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.CHARGED_VINES).mana(22.0F).cooldown(150).damage(6.2F)
                .range(24.0F).radius(5.0F).duration(80).statusTicks(40).maxTargets(6)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "wild_leap", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.LEAP).mana(6.0F).stamina(30.0F).cooldown(70)
                .damage(5.5F).range(10.0F).radius(3.2F).speed(2.2F).knockback(0.6F).duration(30).statusTicks(40)
                .mechanic(SpellMechanic.ROOT_BIND)
                .build());
        // IV. life aura around the caster: heals allies, thorns for enemies (replaces Lifebloom Grove)
        SpellRegistry.register(Spell.builder(e, 3, "life_aura", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.HEAL_AURA).mana(28.0F).cooldown(300).damage(2.5F)
                .radius(6.0F).duration(160).heal(2.5F)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "gaias_wrath", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(2.8F).range(28.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.ROOT_BIND)
                .build());
        // VI. Ultra: storm-vine web
        SpellRegistry.register(Spell.builder(e, 5, "storm_vine_web", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.VINE_WEB).mana(90.0F).cooldown(1500).charge(40)
                .damage(5.0F).range(32.0F).radius(9.0F).knockback(1.0F).duration(110).statusTicks(60).maxTargets(20)
                .heal(2.0F)
                .build());
    }

    private static void registerPlasma() {
        Element e = element("plasma");
        // I. plasma lance: very fast laser bolt that pierces everything
        SpellRegistry.register(Spell.builder(e, 0, "plasma_lance", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(8.0F)
                .range(56.0F).radius(0.0F).speed(4.2F).knockback(0.4F).pierce(8)
                .build());
        SpellRegistry.register(Spell.builder(e, 1, "plasma_ray", SpellArchetype.BEAM_RAY)
                .shape(SpellShape.WIDE_BEAM).mana(28.0F).cooldown(140).damage(1.4F)
                .range(26.0F).radius(1.6F).knockback(0.3F).duration(40)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "ion_dash", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.DASH).mana(6.0F).stamina(25.0F).cooldown(50)
                .damage(4.5F).range(12.0F).radius(1.8F).speed(1.8F).knockback(0.6F).duration(8)
                .build());
        // IV. thermal burst: a plasma sun heats up, then detonates (replaces Charged Shell)
        SpellRegistry.register(Spell.builder(e, 3, "thermal_burst", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.THERMAL_BURST).mana(26.0F).cooldown(160).damage(5.3F)
                .range(30.0F).radius(4.5F).knockback(1.6F).statusTicks(60).terrain(true)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "plasma_supernova", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SUPERNOVA).mana(60.0F).cooldown(900).charge(30)
                .damage(27.5F).range(32.0F).radius(8.0F).knockback(1.8F).duration(50).statusTicks(100).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: plasma annihilator, a huge beam sweeping the whole front
        SpellRegistry.register(Spell.builder(e, 5, "plasma_annihilator", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.PLASMA_SWEEP).mana(90.0F).cooldown(1500).charge(40)
                .damage(9.0F).range(36.0F).radius(2.0F).knockback(0.6F).statusTicks(60).maxTargets(20)
                .build());
    }

    private static void registerCrystal() {
        Element e = element("crystal");
        // I. crystal shard that splits into 3 more on hit
        SpellRegistry.register(Spell.builder(e, 0, "crystal_shard", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.PIERCING_BOLT).mana(14.0F).cooldown(40).damage(5.9F)
                .range(48.0F).radius(0.0F).speed(2.6F).knockback(0.3F).pierce(2)
                .mechanic(SpellMechanic.SHARD_SPLIT)
                .build());
        // II. crystal cage
        SpellRegistry.register(Spell.builder(e, 1, "crystal_cage", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.ORB).mana(16.0F).cooldown(100).damage(9.0F)
                .range(36.0F).radius(1.4F).speed(1.5F).knockback(0.1F).statusTicks(60)
                .mechanic(SpellMechanic.CRYSTAL_CAGE)
                .build());
        SpellRegistry.register(Spell.builder(e, 2, "shard_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.BLINK).mana(8.0F).stamina(25.0F).cooldown(60)
                .damage(3.5F).range(16.0F).radius(2.5F).knockback(0.5F).duration(4)
                .build());
        // IV. prism mirror: turns projectiles back, fires refracted beams (replaces Crystal Wall)
        SpellRegistry.register(Spell.builder(e, 3, "prism_mirror", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.PRISM_MIRROR).mana(24.0F).cooldown(220).damage(3.1F)
                .range(8.0F).radius(3.5F).duration(160)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "crystal_cataclysm", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.NOVA).mana(60.0F).cooldown(900).charge(30)
                .damage(27.5F).range(32.0F).radius(7.0F).knockback(1.4F).statusTicks(100).maxTargets(20).terrain(true)
                .build());
        // VI. Ultra: crystal cathedral
        SpellRegistry.register(Spell.builder(e, 5, "crystal_cathedral", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.CRYSTAL_CATHEDRAL).mana(90.0F).cooldown(1500).charge(40)
                .damage(7.0F).range(32.0F).radius(8.0F).knockback(1.4F).statusTicks(80).maxTargets(20)
                .terrain(true)
                .build());
    }

    private static void registerSpirit() {
        Element e = element("spirit");
        // I. homing wisps
        SpellRegistry.register(Spell.builder(e, 0, "wisp_swarm", SpellArchetype.PROJECTILE_BARRAGE)
                .shape(SpellShape.HOMING_SWARM).mana(18.0F).cooldown(60).damage(10.8F)
                .range(44.0F).radius(1.5F).speed(1.3F).knockback(0.2F).count(5)
                .build());
        // II. spirit wave that steals health and mana
        SpellRegistry.register(Spell.builder(e, 1, "spirit_wave", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SHOCKWAVE).mana(20.0F).cooldown(90).damage(18.0F)
                .radius(5.0F).knockback(1.0F)
                .mechanic(SpellMechanic.LIFESTEAL)
                .build());
        // III. phase dash: invisible, straight through walls
        SpellRegistry.register(Spell.builder(e, 2, "phantom_step", SpellArchetype.MOBILITY_DASH)
                .shape(SpellShape.PHASE).mana(8.0F).stamina(25.0F).cooldown(70)
                .damage(4.0F).range(14.0F).radius(1.6F).knockback(0.3F).duration(4)
                .build());
        // IV. soul chains: drain health and mana (replaces Spirit Sanctuary)
        SpellRegistry.register(Spell.builder(e, 3, "soul_chain", SpellArchetype.AOE_ZONE)
                .shape(SpellShape.SOUL_CHAIN).mana(24.0F).cooldown(200).damage(3.0F)
                .radius(10.0F).duration(80)
                .build());
        SpellRegistry.register(Spell.builder(e, 4, "soul_tempest", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.TEMPEST).mana(60.0F).cooldown(900).charge(30)
                .damage(2.8F).range(28.0F).radius(9.0F).knockback(0.6F).duration(120).statusTicks(80).maxTargets(20)
                .mechanic(SpellMechanic.LIFESTEAL)
                .build());
        // VI. Ultra: spirit legion diving onto every enemy around the caster
        SpellRegistry.register(Spell.builder(e, 5, "spirit_legion", SpellArchetype.ULTIMATE_CATASTROPHE)
                .shape(SpellShape.SOUL_LEGION).mana(90.0F).cooldown(1500).charge(40)
                .damage(4.0F).range(14.0F).radius(9.0F).knockback(1.2F).duration(100).maxTargets(20)
                .mechanic(SpellMechanic.LIFESTEAL)
                .build());
    }
}
