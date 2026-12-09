package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementStatus;

import java.util.Set;

/**
 * Data-driven fallback: every element slot that has no hand-made spell gets one generated from
 * the element's tier and signature status. Hand-made spells (phase 3) are registered first and
 * are never overwritten, so the 170 slots are always castable.
 */
public final class GeneratedSpellKits {
    private static final Set<String> BLINKERS = Set.of("space", "void", "illusion", "light", "time", "spectrum", "technology");
    private static final Set<String> LEAPERS = Set.of("earth", "gravity", "explosion", "lava", "slime", "crystal");
    private static final Set<String> FLYERS = Set.of("phoenix", "angel", "dragon", "wind", "solar", "aurora");
    private static final Set<String> WALL_BUILDERS = Set.of("earth", "crystal", "ice", "creation", "lava", "slime", "nature", "grass");
    private static final Set<String> DECOYS = Set.of("illusion", "nightmare", "darkness", "reaper", "chaos");
    private static final Set<String> VORTEX = Set.of("gravity", "space", "void", "darkness", "water", "wind");
    private static final Set<String> TEMPEST = Set.of("storm", "sound", "aurora", "time", "ice", "nature", "technology", "acid");

    private GeneratedSpellKits() {
    }

    public static void fillMissing() {
        for (Element element : ElementRegistry.all()) {
            for (int i = 0; i < ElementalProgression.SPELLS_PER_ELEMENT; i++) {
                if (SpellRegistry.get(element, i) != null) {
                    continue;
                }
                if (i == ElementalProgression.ULTRA_INDEX) {
                    // 0.10.0: elements not reworked yet get an Ultra built from their own ultimate
                    Spell ultimate = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
                    SpellRegistry.register(Spell.ultraFrom(ultimate != null ? ultimate : generate(element, 4)));
                } else {
                    SpellRegistry.register(generate(element, i));
                }
            }
        }
    }

    private static float power(Element element) {
        return switch (element.getTier()) {
            case STARTER -> 1.0F;
            case BASIC -> 1.1F;
            case COMMON_FUSION -> 1.25F;
            case RARE -> 1.4F;
            case SUPERIOR -> 1.6F;
        };
    }

    static Spell generate(Element element, int index) {
        float p = power(element);
        String id = element.getId();
        ElementStatus status = element.getStatus();
        return switch (index) {
            case 0 -> {
                SpellShape shape = switch (status) {
                    case PIERCE, ERASE, RADIANCE -> SpellShape.PIERCING_BOLT;
                    case SHOCK, DEAFEN, CONFUSE -> SpellShape.BARRAGE;
                    case FEAR, LIFESTEAL, HEAL -> SpellShape.HOMING_SWARM;
                    default -> SpellShape.ORB;
                };
                Spell.Builder b = Spell.generic(element, index, SpellArchetype.PROJECTILE_BARRAGE).shape(shape)
                        .mana(12).cooldown(30).damage(5.0F * p).range(40).speed(1.8F).radius(1.5F).knockback(0.4F);
                if (shape == SpellShape.BARRAGE) {
                    b.count(6).damage(2.5F * p).radius(2.0F);
                } else if (shape == SpellShape.HOMING_SWARM) {
                    b.count(4).damage(3.0F * p).speed(1.2F);
                } else if (shape == SpellShape.PIERCING_BOLT) {
                    b.pierce(4).speed(2.6F).radius(0.0F);
                }
                yield b.build();
            }
            case 1 -> {
                if (status == ElementStatus.SHOCK || status == ElementStatus.RADIANCE || status == ElementStatus.BURN
                        || status == ElementStatus.ERASE || status == ElementStatus.CORRODE) {
                    yield Spell.generic(element, index, SpellArchetype.BEAM_RAY)
                            .shape(p >= 1.4F ? SpellShape.WIDE_BEAM : SpellShape.LASER)
                            .mana(22).cooldown(120).damage(2.0F * p).range(28).radius(p >= 1.4F ? 1.4F : 0.8F)
                            .duration(40).knockback(0.15F).build();
                }
                SpellShape shape = switch (status) {
                    case ROOT, STICKY, FREEZE, SLOW -> SpellShape.TRAP;
                    case BLAST, STAGGER, CRUSH -> SpellShape.ERUPTION;
                    default -> SpellShape.SHOCKWAVE;
                };
                yield Spell.generic(element, index, SpellArchetype.AOE_ZONE).shape(shape)
                        .mana(20).cooldown(100).damage(6.0F * p).range(20).radius(4.5F).duration(shape == SpellShape.TRAP ? 200 : 30)
                        .knockback(shape == SpellShape.ERUPTION ? 1.0F : 0.6F).statusTicks(60)
                        .terrain(shape == SpellShape.ERUPTION && LEAPERS.contains(id)).build();
            }
            case 2 -> {
                SpellShape shape = BLINKERS.contains(id) ? SpellShape.BLINK
                        : LEAPERS.contains(id) ? SpellShape.LEAP
                        : FLYERS.contains(id) ? SpellShape.FLIGHT
                        : SpellShape.DASH;
                yield Spell.generic(element, index, SpellArchetype.MOBILITY_DASH).shape(shape)
                        .mana(6).stamina(shape == SpellShape.FLIGHT ? 40 : 25).cooldown(50)
                        .damage(3.0F * p).range(shape == SpellShape.BLINK ? 14 : 10).speed(2.2F).radius(2.0F)
                        .duration(shape == SpellShape.FLIGHT ? 60 : 8).knockback(0.5F).build();
            }
            case 3 -> {
                SpellShape shape = status == ElementStatus.HEAL ? SpellShape.HEAL_FIELD
                        : WALL_BUILDERS.contains(id) ? SpellShape.WALL
                        : DECOYS.contains(id) ? SpellShape.DECOY
                        : SpellShape.SPHERE_SHIELD;
                yield Spell.generic(element, index, SpellArchetype.SHIELD_COUNTER).shape(shape)
                        .mana(25).cooldown(220).damage(2.0F * p).radius(shape == SpellShape.WALL ? 3.0F : 4.0F)
                        .duration(shape == SpellShape.WALL ? 160 : 100).heal(shape == SpellShape.HEAL_FIELD ? 2.0F * p : 0.0F)
                        .count(Math.round(12 * p)) // shield absorb pool / decoy hp scale
                        .terrain(shape == SpellShape.WALL).build();
            }
            default -> {
                // index 4 (ultimate); index 5 is derived from it in fillMissing
                SpellShape shape = VORTEX.contains(id) ? SpellShape.VORTEX
                        : TEMPEST.contains(id) ? SpellShape.TEMPEST
                        : SpellShape.NOVA;
                yield Spell.generic(element, index, SpellArchetype.ULTIMATE_CATASTROPHE).shape(shape)
                        .mana(60).cooldown(900).charge(30).damage((shape == SpellShape.NOVA ? 22.0F : 4.0F) * p)
                        .range(32).radius(shape == SpellShape.NOVA ? 7.0F : 9.0F)
                        .duration(shape == SpellShape.NOVA ? 20 : 120).knockback(1.4F).statusTicks(100)
                        .maxTargets(20).terrain(shape == SpellShape.NOVA).build();
            }
        };
    }
}
