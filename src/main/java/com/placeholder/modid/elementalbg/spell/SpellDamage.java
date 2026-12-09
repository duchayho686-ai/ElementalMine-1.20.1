package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Damage, knockback and element status application. Server only.
 */
public final class SpellDamage {

    /**
     * 0.20.0: true while a summon or an aftermath deals its damage. Such secondary hits apply the status, combos and
     * mastery like any hit, but never start another aftermath, hit burst, trait or on-hit mechanic (no cascades).
     */
    private static boolean secondary;

    private SpellDamage() {
    }

    /** 0.20.0: summon / aftermath damage (see {@link #secondary}). */
    public static boolean hurtSecondary(SpellContext ctx, LivingEntity target, float baseDamage, @Nullable Entity direct) {
        boolean was = secondary;
        secondary = true;
        try {
            return hurt(ctx, target, baseDamage, direct);
        } finally {
            secondary = was;
        }
    }

    public static boolean isSecondary() {
        return secondary;
    }

    /** 0.24.0: who a spell hit is blamed on: the caster, or the element shadow behind a puppet caster. */
    public static Entity attacker(SpellContext ctx) {
        return com.placeholder.modid.elementalbg.trial.ShadowPuppet.attackerOf(ctx.caster());
    }

    /**
     * Hurts a target with spell magic damage (scaled by the caster's multiplier) and applies the
     * spell's element status when the hit lands.
     */
    public static boolean hurt(SpellContext ctx, LivingEntity target, float baseDamage, @Nullable Entity direct) {
        float amount = baseDamage * ctx.damageMultiplier() * ctx.spell().getBalance();
        if (amount <= 0.0F || !ctx.canAffect(target)) {
            return false;
        }
        // 0.17.0: counter table (an essence strong against the target's essence hits harder)
        amount *= ElementReactions.counterFactor(ctx.spell(), target, ctx.gameTime());
        // 0.22.0: storm spells hit harder in the rain
        amount *= WorldReactions.weatherFactor(ctx, target);
        amount = Mastery.critical(ctx, amount);
        if (amount <= 0.0F) {
            return false;
        }
        Entity blame = attacker(ctx);
        DamageSource source = ctx.level().damageSources().indirectMagic(direct != null ? direct : blame, blame);
        target.invulnerableTime = 0;
        boolean hit = target.hurt(source, amount);
        if (hit) {
            applyStatus(ctx, target, amount);
            if (!secondary) {
                ElementTraits.apply(ctx, target, direct != null ? direct.position() : ctx.caster().position(), amount);
                if (ctx.spell().getMechanic() != SpellMechanic.NONE && !ElementTraits.isChaining()) {
                    SpellMechanics.onHit(ctx, target, direct, amount);
                }
            }
            SpellHitFeed.record(ctx.level(), ctx.spell(), target);
            if (!secondary) {
                HitBurst.apply(ctx, target, baseDamage);
                // 0.20.0: 4th VFX stage: the hit leaves an aftermath of the element that keeps hurting
                Aftermath.onHit(ctx, target);
                // 0.22.0: the world reacts (ice on water, grass fire, earth wall)
                WorldReactions.onHit(ctx, target);
            }
            ElementReactions.onHit(ctx, target, amount, source);
            Mastery.onHit(ctx, target, amount);
        }
        return hit;
    }

    /** Pushes the target away from {@code from} (horizontal) with the given strength. */
    public static void knockbackFrom(LivingEntity target, Vec3 from, float strength) {
        if (strength <= 0.0F) {
            return;
        }
        double dx = from.x - target.getX();
        double dz = from.z - target.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) {
            dx = (target.getRandom().nextDouble() - 0.5D) * 0.01D;
            dz = (target.getRandom().nextDouble() - 0.5D) * 0.01D;
        }
        target.knockback(strength * trialKnockback(target), dx, dz);
        target.hurtMarked = true;
    }

    /** 0.24.0: a player in an awakening trial takes 40% knockback, so the shadow's spells do not throw them out of the ring. */
    private static float trialKnockback(LivingEntity target) {
        return target instanceof ServerPlayer p
                && p.getPersistentData().contains(com.placeholder.modid.elementalbg.trial.AwakeningTrial.KEY) ? 0.4F : 1.0F;
    }

    /** Adds a velocity impulse (pull / launch) and marks it for client sync. */
    public static void impulse(LivingEntity target, double x, double y, double z) {
        float k = trialKnockback(target);
        target.push(x * k, y * k, z * k);
        target.hurtMarked = true;
    }

    public static void applyStatus(SpellContext ctx, LivingEntity target, float dealt) {
        Spell spell = ctx.spell();
        int ticks = spell.getStatusTicks();
        if (ticks <= 0) {
            return;
        }
        ServerPlayer caster = ctx.caster();
        switch (spell.getStatus()) {
            case BURN -> {
                // 0.10.0: real burn DoT on top of the vanilla fire
                target.setSecondsOnFire(Math.max(1, ticks / 20));
                effect(target, caster, ElementalBGRegistries.SCORCH.get(), ticks, spell.isUltimate() ? 1 : 0);
            }
            case SOAK -> {
                target.clearFire();
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 0);
            }
            case ROOT -> effect(target, caster, ElementalBGRegistries.ROOTED.get(), Math.min(ticks, 60), 0);
            case KNOCKBACK -> knockbackFrom(target, caster.position(), spell.getKnockback() + 0.6F);
            case SHOCK -> effect(target, caster, ElementalBGRegistries.STUNNED.get(), Math.min(ticks, 20), 0);
            case STAGGER -> {
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 1);
                effect(target, caster, MobEffects.WEAKNESS, ticks, 0);
            }
            case DEAFEN -> {
                effect(target, caster, MobEffects.CONFUSION, ticks, 0);
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, Math.min(ticks, 40), 0);
            }
            case FREEZE -> {
                effect(target, caster, ElementalBGRegistries.FROZEN.get(), ticks, 0);
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + ticks, 300));
            }
            case PIERCE -> effect(target, caster, MobEffects.GLOWING, ticks, 0);
            case HEAL -> caster.heal(dealt * 0.2F);
            case CRUSH -> {
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.3D, Math.min(v.y, -0.8D), v.z * 0.3D);
                target.hurtMarked = true;
            }
            case BLIND -> effect(target, caster, MobEffects.BLINDNESS, Math.min(ticks, 60), 0);
            case RADIANCE -> {
                effect(target, caster, MobEffects.GLOWING, ticks, 0);
                effect(target, caster, MobEffects.BLINDNESS, 20, 0);
            }
            case FEAR -> {
                effect(target, caster, MobEffects.WEAKNESS, ticks, 1);
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 0);
            }
            case SLOW -> effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 3);
            case BLAST -> impulse(target, 0.0D, 0.5D, 0.0D);
            case ERASE -> {
                List<MobEffectInstance> positive = new ArrayList<>();
                for (MobEffectInstance instance : target.getActiveEffects()) {
                    if (instance.getEffect().getCategory() == MobEffectCategory.BENEFICIAL) {
                        positive.add(instance);
                    }
                }
                for (int i = 0; i < Math.min(3, positive.size()); i++) {
                    target.removeEffect(positive.get(i).getEffect());
                }
            }
            case LIFESTEAL -> caster.heal(dealt * 0.3F);
            case CONFUSE -> effect(target, caster, MobEffects.CONFUSION, ticks, 0);
            case CORRODE -> effect(target, caster, MobEffects.POISON, ticks, 1);
            case STICKY -> effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
        }
    }

    private static void effect(LivingEntity target, Entity source, net.minecraft.world.effect.MobEffect effect,
                               int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), source);
    }
}
