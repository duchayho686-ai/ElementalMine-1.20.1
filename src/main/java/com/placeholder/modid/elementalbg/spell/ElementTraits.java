package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.registry.GravityLiftEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Physical signature of every element (0.7.0), applied server-side on each landed spell hit, on
 * top of the element's status effect. Every behaviour is bounded: chains hit at most 3 extra
 * targets and never chain again, area pulls reuse the capped target queries, bosses are never
 * displaced.
 * <pre>
 * fire, phoenix  IGNITE     set ablaze, flames jump to 2 neighbours
 * solar          SOLAR      ignite + glowing
 * water          TIDE       strong push, extinguish, slow
 * grass, nature,
 * creation       ENTANGLE   rooted and pinned to the ground
 * wind           GUST       thrown up and away
 * storm, plasma,
 * technology     CHAIN      lightning arcs to 3 more enemies (45%)
 * earth          QUAKE      knocked up and stunned
 * sound          RESONANCE  blasted away, nausea
 * lava           MAGMA      ignite + knock up
 * ice, crystal,
 * aurora         SHATTER    freeze; hitting a frozen target shatters it for bonus damage
 * spirit         SPIRIT     caster heals, target pushed
 * gravity        LEVITATE   lifted into the air, hangs, then slammed down
 * space          ZERO_G     pulled to the impact and lifted
 * void           PULL       sucked toward the impact point
 * light, angel   RADIANCE   glowing + caster heals
 * darkness       DREAD      dragged toward the caster, blinded
 * nightmare      TERROR     flung away from the caster, weakened
 * time           STASIS     momentum erased, heavily slowed
 * dragon,
 * explosion      BLAST      launched up and away
 * reaper         REAP       withered, caster heals
 * illusion       PHASE      displaced to a random nearby spot, confused
 * acid           MELT       poison II + weakness
 * slime          BOUNCE     bounced high, sticky slow
 * spectrum       PRISM      random of ignite / shatter / chain
 * chaos          CHAOS      random of six traits
 * </pre>
 */
public final class ElementTraits {

    public enum Trait {
        IGNITE, SOLAR, TIDE, ENTANGLE, GUST, CHAIN, QUAKE, RESONANCE, MAGMA, SHATTER, SPIRIT, LEVITATE, ZERO_G,
        PULL, RADIANCE, DREAD, TERROR, STASIS, BLAST, REAP, PHASE, MELT, BOUNCE, PRISM, CHAOS, NONE
    }

    private static final Map<String, Trait> BY_ELEMENT = new HashMap<>();
    private static final Trait[] PRISM_POOL = {Trait.IGNITE, Trait.SHATTER, Trait.CHAIN};
    private static final Trait[] CHAOS_POOL = {Trait.IGNITE, Trait.SHATTER, Trait.CHAIN, Trait.GUST, Trait.LEVITATE,
            Trait.PHASE};
    private static final int CHAIN_TARGETS = 3;
    private static final double CHAIN_RANGE = 6.0D;
    /** Guard: chained hits never chain again (server thread only). */
    private static boolean chaining;

    static {
        put(Trait.IGNITE, "fire", "phoenix");
        put(Trait.SOLAR, "solar");
        put(Trait.TIDE, "water");
        put(Trait.ENTANGLE, "grass", "nature", "creation");
        put(Trait.GUST, "wind");
        put(Trait.CHAIN, "storm", "plasma", "technology");
        put(Trait.QUAKE, "earth");
        put(Trait.RESONANCE, "sound");
        put(Trait.MAGMA, "lava");
        put(Trait.SHATTER, "ice", "crystal", "aurora");
        put(Trait.SPIRIT, "spirit");
        put(Trait.LEVITATE, "gravity");
        put(Trait.ZERO_G, "space");
        put(Trait.PULL, "void");
        put(Trait.RADIANCE, "light", "angel");
        put(Trait.DREAD, "darkness");
        put(Trait.TERROR, "nightmare");
        put(Trait.STASIS, "time");
        put(Trait.BLAST, "dragon", "explosion");
        put(Trait.REAP, "reaper");
        put(Trait.PHASE, "illusion");
        put(Trait.MELT, "acid");
        put(Trait.BOUNCE, "slime");
        put(Trait.PRISM, "spectrum");
        put(Trait.CHAOS, "chaos");
    }

    private ElementTraits() {
    }

    private static void put(Trait trait, String... ids) {
        for (String id : ids) {
            BY_ELEMENT.put(id, trait);
        }
    }

    public static Trait of(String elementId) {
        return BY_ELEMENT.getOrDefault(elementId, Trait.NONE);
    }

    /**
     * @param from where the hit came from (projectile, beam, zone center or the caster)
     * @param dealt damage actually requested for this hit
     */
    static void apply(SpellContext ctx, LivingEntity target, Vec3 from, float dealt) {
        Trait trait = of(ctx.spell().getElement().getId());
        RandomSource random = target.getRandom();
        if (trait == Trait.PRISM) {
            trait = PRISM_POOL[random.nextInt(PRISM_POOL.length)];
        } else if (trait == Trait.CHAOS) {
            trait = CHAOS_POOL[random.nextInt(CHAOS_POOL.length)];
        }
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
        float power = ctx.spell().isUltimate() ? 1.4F : 1.0F;
        ServerPlayer caster = ctx.caster();
        switch (trait) {
            case IGNITE -> {
                target.setSecondsOnFire(5);
                if (!chaining) {
                    for (LivingEntity near : SpellTargeting.inSphere(ctx, target.position(), 2.5D, 3)) {
                        if (near != target) {
                            near.setSecondsOnFire(3);
                        }
                    }
                }
            }
            case SOLAR -> {
                target.setSecondsOnFire(6);
                effect(target, caster, MobEffects.GLOWING, 60, 0);
            }
            case TIDE -> {
                target.clearFire();
                if (!boss) {
                    away(target, from, 1.25F * power, 0.25D);
                }
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 50, 1);
            }
            case ENTANGLE -> {
                effect(target, caster, ElementalBGRegistries.ROOTED.get(), 30, 0);
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.2D, Math.min(v.y, -0.3D), v.z * 0.2D);
                target.hurtMarked = true;
            }
            case GUST -> {
                if (!boss) {
                    away(target, from, 1.1F * power, 0.75D * power);
                }
            }
            case CHAIN -> {
                if (!chaining && ctx.spell().getMechanic() != SpellMechanic.CHAIN_LIGHTNING) {
                    chain(ctx, target, dealt);
                }
            }
            case QUAKE -> {
                if (!boss) {
                    SpellDamage.impulse(target, 0.0D, 0.6D * power, 0.0D);
                }
                effect(target, caster, ElementalBGRegistries.STUNNED.get(), 12, 0);
            }
            case RESONANCE -> {
                if (!boss) {
                    away(target, from, 1.3F * power, 0.2D);
                }
                effect(target, caster, MobEffects.CONFUSION, 80, 0);
            }
            case MAGMA -> {
                target.setSecondsOnFire(5);
                if (!boss) {
                    SpellDamage.impulse(target, 0.0D, 0.4D * power, 0.0D);
                }
            }
            case SHATTER -> {
                MobEffect frozen = ElementalBGRegistries.FROZEN.get();
                if (target.hasEffect(frozen) && !chaining) {
                    target.removeEffect(frozen);
                    bonus(ctx, target, dealt * 0.5F);
                } else {
                    effect(target, caster, frozen, 50, 0);
                }
            }
            case SPIRIT -> {
                caster.heal(dealt * 0.15F);
                if (!boss) {
                    away(target, from, 0.7F, 0.15D);
                }
            }
            case LEVITATE -> lift(target, caster, ctx.spell().isUltimate() ? 2 : 0, boss);
            case ZERO_G -> {
                if (!boss) {
                    toward(target, from, 0.7F, 0.1D);
                }
                lift(target, caster, 1, boss);
            }
            case PULL -> {
                if (!boss) {
                    toward(target, from, 1.0F * power, 0.15D);
                }
            }
            case RADIANCE -> {
                effect(target, caster, MobEffects.GLOWING, 80, 0);
                caster.heal(dealt * 0.1F);
            }
            case DREAD -> {
                effect(target, caster, MobEffects.BLINDNESS, 50, 0);
                if (!boss) {
                    toward(target, caster.position(), 0.8F * power, 0.1D);
                }
            }
            case TERROR -> {
                if (!boss) {
                    away(target, caster.position(), 1.3F * power, 0.3D);
                }
                effect(target, caster, MobEffects.WEAKNESS, 80, 1);
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            }
            case STASIS -> {
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 40, 4);
            }
            case BLAST -> {
                if (!boss) {
                    away(target, from, 1.4F * power, 0.65D * power);
                }
            }
            case REAP -> {
                effect(target, caster, MobEffects.WITHER, 60, 1);
                caster.heal(dealt * 0.1F);
            }
            case PHASE -> {
                if (!boss) {
                    double a = random.nextDouble() * Math.PI * 2.0D;
                    double d = 3.0D + random.nextDouble() * 2.0D;
                    target.randomTeleport(target.getX() + Math.cos(a) * d, target.getY(), target.getZ() + Math.sin(a) * d,
                            false);
                }
                effect(target, caster, MobEffects.CONFUSION, 80, 0);
            }
            case MELT -> {
                effect(target, caster, MobEffects.POISON, 80, 1);
                effect(target, caster, MobEffects.WEAKNESS, 80, 0);
            }
            case BOUNCE -> {
                if (!boss) {
                    SpellDamage.impulse(target, 0.0D, 0.95D * power, 0.0D);
                }
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
            }
            default -> {
            }
        }
    }

    private static void lift(LivingEntity target, ServerPlayer caster, int amplifier, boolean boss) {
        if (boss) {
            return;
        }
        MobEffect lift = ElementalBGRegistries.GRAVITY_LIFT.get();
        if (target.hasEffect(lift)) {
            return;
        }
        int rise = 10 + amplifier * 3;
        target.addEffect(new MobEffectInstance(lift, rise + GravityLiftEffect.HANG + GravityLiftEffect.SLAM, amplifier,
                false, true), caster);
        SpellDamage.impulse(target, 0.0D, 0.35D, 0.0D);
    }

    private static void chain(SpellContext ctx, LivingEntity first, float dealt) {
        chainLightning(ctx, first, dealt, CHAIN_TARGETS, 0.45F);
    }

    /** Arcs from {@code first} to up to {@code count} more enemies for {@code fraction} of the hit. */
    static void chainLightning(SpellContext ctx, LivingEntity first, float dealt, int count, float fraction) {
        if (chaining) {
            return;
        }
        List<LivingEntity> near = SpellTargeting.inSphere(ctx, first.position(), CHAIN_RANGE * 1.4D, count + 1);
        int done = 0;
        chaining = true;
        try {
            for (LivingEntity next : near) {
                if (next == first) {
                    continue;
                }
                Vec3 a = first.position().add(0.0D, first.getBbHeight() * 0.6D, 0.0D);
                SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_CHAIN, a, 0.0F, 0.0F, first.getId(), next.getId());
                SpellDamage.hurt(ctx, next, dealt * fraction / Math.max(0.01F, ctx.damageMultiplier()), null);
                effect(next, ctx.caster(), ElementalBGRegistries.STUNNED.get(), 8, 0);
                if (++done >= count) {
                    break;
                }
            }
        } finally {
            chaining = false;
        }
    }

    private static void bonus(SpellContext ctx, LivingEntity target, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        chaining = true;
        try {
            target.invulnerableTime = 0;
            target.hurt(ctx.level().damageSources().indirectMagic(SpellDamage.attacker(ctx), SpellDamage.attacker(ctx)), amount);
        } finally {
            chaining = false;
        }
    }

    static boolean isChaining() {
        return chaining;
    }

    private static void away(LivingEntity target, Vec3 from, float strength, double up) {
        Vec3 d = target.position().subtract(from);
        double l = Math.sqrt(d.x * d.x + d.z * d.z);
        if (l < 1.0E-3D) {
            d = new Vec3(target.getRandom().nextDouble() - 0.5D, 0.0D, target.getRandom().nextDouble() - 0.5D);
            l = Math.max(1.0E-3D, Math.sqrt(d.x * d.x + d.z * d.z));
        }
        double k = strength * (1.0D - target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) * 0.6D);
        SpellDamage.impulse(target, d.x / l * k, up, d.z / l * k);
    }

    private static void toward(LivingEntity target, Vec3 to, float strength, double up) {
        Vec3 d = to.subtract(target.position());
        double l = d.length();
        if (l < 0.8D) {
            return;
        }
        double k = Math.min(strength, l * 0.35D);
        SpellDamage.impulse(target, d.x / l * k, d.y / l * k * 0.5D + up, d.z / l * k);
    }

    private static void effect(LivingEntity target, ServerPlayer caster, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), caster);
    }
}
