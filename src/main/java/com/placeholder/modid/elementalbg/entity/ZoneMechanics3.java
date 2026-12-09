package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.ZoneTimings3;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.List;

/**
 * 0.12.0 batch 3 zone behaviours (Gravity, Light, Darkness, Nightmare, Time, Phoenix, Dragon). Same rules
 * as {@link ZoneMechanics} / {@link ZoneMechanics2}: server only, entity queries every 2-10 ticks, capped
 * target lists, block changes only through the terrain queue, at most one FX packet per discrete event.
 * Timings shared with the client painter live in {@link ZoneTimings3}.
 */
final class ZoneMechanics3 {
    private static final int MAX_SLOWED_PROJECTILES = 20;
    private static final float[] POINT = new float[2];

    private ZoneMechanics3() {
    }

    static boolean handles(SpellShape shape) {
        return switch (shape) {
            case GRAVITY_WELL, GRAVITY_PRESS, FLASH_BURST, DARK_FOG, SHADOW_PIT, PHANTOM_AMBUSH, SLOW_FIELD, HEALING_FLAME,
                    DRAGON_ROAR, CLAW_POUNCE, GRAVITY_METEOR, SKY_LANCES, ABYSS, NIGHTMARE_REALM, TIME_COLLAPSE,
                    PHOENIX_REBIRTH, DRAGON_FORM -> true;
            default -> false;
        };
    }

    /** Lifetime override at configure time, or -1 for the spell's own duration. */
    static int lifetime(SpellShape shape) {
        return switch (shape) {
            case FLASH_BURST -> ZoneTimings3.FLASH_LIFE;
            case PHANTOM_AMBUSH -> ZoneTimings3.AMBUSH_LIFE;
            case DRAGON_ROAR -> ZoneTimings3.ROAR_LIFE;
            case GRAVITY_METEOR -> ZoneTimings3.METEOR_LIFE;
            case TIME_COLLAPSE -> ZoneTimings3.COLLAPSE_LIFE;
            default -> -1;
        };
    }

    static void tick(SpellZoneEntity z, SpellContext ctx) {
        int t = z.age();
        switch (z.getShape()) {
            case GRAVITY_WELL -> well(z, ctx, t);
            case GRAVITY_PRESS -> press(z, ctx, t);
            case FLASH_BURST -> {
                if (t == ZoneTimings3.FLASH_AT) {
                    Spell spell = ctx.spell();
                    Vec3 c = z.position().add(0.0D, 1.2D, 0.0D);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), Math.max(60, spell.getStatusTicks()), 0);
                        effect(ctx, target, MobEffects.GLOWING, 100, 0);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
                }
            }
            case DARK_FOG -> fog(z, ctx, t);
            case SHADOW_PIT -> pit(z, ctx, t);
            case PHANTOM_AMBUSH -> ambush(z, ctx, t);
            case SLOW_FIELD -> slowField(z, ctx, t);
            case HEALING_FLAME -> healingFlame(z, ctx, t);
            case DRAGON_ROAR -> {
                if (t == ZoneTimings3.ROAR_AT) {
                    Spell spell = ctx.spell();
                    Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        effect(ctx, target, ElementalBGRegistries.STUNNED.get(), Math.max(40, spell.getStatusTicks()), 0);
                        effect(ctx, target, MobEffects.WEAKNESS, 100, 1);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
                }
            }
            case CLAW_POUNCE -> claws(z, ctx, t);
            case GRAVITY_METEOR -> meteor(z, ctx, t);
            case SKY_LANCES -> lances(z, ctx, t);
            case ABYSS -> abyss(z, ctx, t);
            case NIGHTMARE_REALM -> realm(z, ctx, t);
            case TIME_COLLAPSE -> collapse(z, ctx, t);
            case PHOENIX_REBIRTH -> rebirth(z, ctx, t);
            case DRAGON_FORM -> dragonForm(z, ctx, t);
            default -> {
            }
        }
    }

    /** @return true if the shape is a batch-3 one (expiry handled here). */
    static boolean expire(SpellZoneEntity z, SpellContext ctx) {
        switch (z.getShape()) {
            case PHANTOM_AMBUSH -> z.hitIds().clear();
            case TIME_COLLAPSE -> {
                // ended early (owner gone): nobody stays frozen
                for (int id : z.hitIds()) {
                    if (z.level().getEntity(id) instanceof LivingEntity target) {
                        target.removeEffect(ElementalBGRegistries.TIME_STOPPED.get());
                    }
                }
                z.hitIds().clear();
            }
            case DRAGON_FORM -> {
                Entity anchor = z.getAnchor();
                if (anchor != null && anchor.isAlive()) {
                    Spell spell = ctx.spell();
                    Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius() * 2.0D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                        effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, anchor.position());
                }
            }
            default -> {
                return handles(z.getShape());
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ gravity

    /** Gravity well: drags everything into the singularity, then implodes and flings them up. */
    private static void well(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.2D, 0.0D);
        float r = z.getRadius();
        int implode = z.getLifetime() - ZoneTimings3.WELL_IMPLODE_BEFORE;
        if (t < implode && t % 2 == 0) {
            boolean dmg = t % 10 == 0;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.8D, spell.getMaxTargets())) {
                double dist = pull(target, c, 0.3D, 0.8D);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 10, 1);
                if (dmg && dist <= r) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.4F, z);
                }
            }
        } else if (t == implode) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.5D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.5F, z);
                effect(ctx, target, ElementalBGRegistries.GRAVITY_LIFT.get(), 24, 1);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
        }
    }

    /** Gravity press: pins everyone inside to the ground and cracks it. */
    private static void press(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t == ZoneTimings3.PRESS_SLAM) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), Math.min(3.0F, r * 0.45F), spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
        }
        if (t >= ZoneTimings3.PRESS_SLAM && t % 4 == 0) {
            boolean dmg = t % 20 == 0;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                if (!boss(target)) {
                    Vec3 v = target.getDeltaMovement();
                    target.setDeltaMovement(v.x * 0.2D, Math.min(v.y, -1.0D), v.z * 0.2D);
                    target.hurtMarked = true;
                }
                effect(ctx, target, ElementalBGRegistries.ROOTED.get(), 8, 0);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 12, 3);
                if (dmg) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
                }
            }
        }
    }

    /** Gravity Ultra: lifts every enemy into the air, then drops a meteor on them. */
    private static void meteor(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 ground = z.position();
        float r = z.getRadius();
        if (t < ZoneTimings3.METEOR_LAND && t % 2 == 0) {
            double hover = ground.y + ZoneTimings3.METEOR_HOVER;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, ground.add(0.0D, 3.0D, 0.0D), r * 1.4D,
                    spell.getMaxTargets())) {
                if (boss(target)) {
                    continue;
                }
                Vec3 to = ground.subtract(target.position());
                double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                double pullX = flat > 1.0D ? to.x / flat * 0.12D : 0.0D;
                double pullZ = flat > 1.0D ? to.z / flat * 0.12D : 0.0D;
                double vy = t < ZoneTimings3.METEOR_LIFT_END ? Math.max(-0.3D, Math.min(0.45D, (hover - target.getY()) * 0.25D))
                        : 0.02D;
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.5D + pullX, vy, v.z * 0.5D + pullZ);
                target.fallDistance = 0.0F;
                target.hurtMarked = true;
                z.hitIds().add(target.getId());
            }
        } else if (t == ZoneTimings3.METEOR_LAND) {
            Vec3 c = ground.add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 3.0D, 0.0D), r * 1.4D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
                if (!boss(target)) {
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    Vec3 v = target.getDeltaMovement();
                    target.setDeltaMovement(v.x, -2.2D, v.z);
                    target.hurtMarked = true;
                }
            }
            z.hitIds().clear();
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), ground, Math.min(7.0F, r * 0.6F), spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, ground);
        } else if (t > ZoneTimings3.METEOR_LAND && t % 10 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, ground.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.3F, z);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 14, 2);
            }
        }
    }

    // ------------------------------------------------------------------ light

    /** Light Ultra: lances of light strike enemies one after another, then a blinding radial flash. */
    private static void lances(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        int k = ZoneTimings3.lanceAt(t, z.getLifetime());
        if (k >= 0) {
            List<LivingEntity> list = SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r * 1.2D, spell.getMaxTargets());
            Vec3 p;
            if (!list.isEmpty()) {
                p = list.get(k % list.size()).position();
            } else {
                ZoneTimings3.lancePoint(k, r, POINT);
                p = c.add(POINT[0], 0.0D, POINT[1]);
            }
            for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), 2.5D, 6)) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), 30, 0);
            }
            SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, p, 0.0F, 0.0F, -1, 0);
        } else if (t == z.getLifetime() - ZoneTimings3.LANCES_FINAL_BEFORE) {
            Vec3 cc = c.add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, cc, r * 1.3D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.5F, z);
                effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), 80, 0);
                SpellDamage.knockbackFrom(target, cc, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
        }
    }

    // ------------------------------------------------------------------ darkness

    /** Dark fog: blinds and weakens enemies inside; monsters inside lose track of their target. */
    private static void fog(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t % 10 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        boolean dmg = t % 20 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
            effect(ctx, target, MobEffects.BLINDNESS, 40, 0);
            effect(ctx, target, MobEffects.DARKNESS, 60, 0);
            effect(ctx, target, MobEffects.WEAKNESS, 30, 0);
            if (target instanceof Mob mob && mob.getTarget() == ctx.caster()) {
                mob.setTarget(null);
            }
            if (dmg) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
            }
        }
        // the caster hides in their own fog
        if (ctx.caster().distanceToSqr(c) <= r * r) {
            ctx.caster().addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        }
    }

    /** Shadow pit: the ground opens, enemies are dragged in and swallowed, then shadows erupt. */
    private static void pit(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        int erupt = z.getLifetime() - ZoneTimings3.PIT_ERUPT_BEFORE;
        if (t == ZoneTimings3.PIT_OPEN && spell.modifiesTerrain()) {
            TerrainShapes.crater(ctx.level(), c, Math.min(3.5F, r * 0.55F), spell.getElement());
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
        }
        if (t >= ZoneTimings3.PIT_OPEN && t < erupt && t % 2 == 0) {
            boolean dmg = t % 10 == 0;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r * 1.3D, spell.getMaxTargets())) {
                double dist = pull(target, c, 0.22D, 0.6D);
                if (!boss(target)) {
                    Vec3 v = target.getDeltaMovement();
                    target.setDeltaMovement(v.x, Math.min(v.y, -0.35D), v.z);
                }
                if (dist < r * 0.5D) {
                    effect(ctx, target, ElementalBGRegistries.ROOTED.get(), 6, 0);
                }
                if (dmg && dist <= r) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.4F, z);
                }
            }
        } else if (t == erupt) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r * 1.2D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.2F, z);
                effect(ctx, target, MobEffects.BLINDNESS, 40, 0);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 1.0D, 0.0D);
                }
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
        }
    }

    /** Darkness Ultra: a dome of night pulls everyone in, shadow hands slam them, then it collapses. */
    private static void abyss(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        Vec3 cc = c.add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        int end = z.getLifetime() - ZoneTimings3.ABYSS_COLLAPSE_BEFORE;
        if (t < end) {
            if (t % 2 == 0) {
                for (LivingEntity target : SpellTargeting.inSphere(ctx, cc, r * 1.3D, spell.getMaxTargets())) {
                    pull(target, c, 0.12D, 1.0D);
                }
            }
            if (t % 10 == 0) {
                for (LivingEntity target : SpellTargeting.inSphere(ctx, cc, r, spell.getMaxTargets())) {
                    effect(ctx, target, MobEffects.BLINDNESS, 30, 0);
                    effect(ctx, target, MobEffects.DARKNESS, 60, 0);
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.35F, z);
                }
            }
            if (t >= 10 && t % ZoneTimings3.ABYSS_HAND_EVERY == 0) {
                List<LivingEntity> list = SpellTargeting.inSphere(ctx, cc, r, spell.getMaxTargets());
                if (!list.isEmpty()) {
                    LivingEntity target = list.get((t / ZoneTimings3.ABYSS_HAND_EVERY) % list.size());
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.2F, z);
                    effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 12, 0);
                    if (!boss(target)) {
                        Vec3 v = target.getDeltaMovement();
                        target.setDeltaMovement(v.x * 0.3D, -1.0D, v.z * 0.3D);
                        target.hurtMarked = true;
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, target.position());
                }
            }
        } else if (t == end) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, cc, r * 1.3D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 0.8D, 0.0D);
                }
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), c, Math.min(6.0F, r * 0.5F), spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
        }
    }

    // ------------------------------------------------------------------ nightmare

    /** Phantom ambush: marks enemies, then phantoms strike them from every side, five times. */
    private static void ambush(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        if (t == ZoneTimings3.AMBUSH_MARK) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), Math.min(6, spell.getMaxTargets()))) {
                z.hitIds().add(target.getId());
            }
            return;
        }
        int k = t - ZoneTimings3.AMBUSH_FIRST;
        if (k < 0 || k % ZoneTimings3.AMBUSH_EVERY != 0 || k / ZoneTimings3.AMBUSH_EVERY >= ZoneTimings3.AMBUSH_STRIKES) {
            return;
        }
        int strike = k / ZoneTimings3.AMBUSH_EVERY;
        boolean last = strike == ZoneTimings3.AMBUSH_STRIKES - 1;
        double ang = strike * 2.4D;
        for (int id : z.hitIds()) {
            if (ctx.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * (last ? 1.2F : 0.6F), z);
                effect(ctx, target, ElementalBGRegistries.DISORIENTED.get(), Math.max(60, spell.getStatusTicks()), 0);
                if (last) {
                    effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
                } else if (!boss(target)) {
                    SpellDamage.impulse(target, Math.cos(ang) * 0.45D, 0.15D, Math.sin(ang) * 0.45D);
                }
            }
        }
    }

    /** Nightmare Ultra: the area becomes a nightmare; phantoms hit everyone in turn, then a scream. */
    private static void realm(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        int end = z.getLifetime() - ZoneTimings3.REALM_SCREAM_BEFORE;
        if (t < end) {
            if (t % 10 == 0) {
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                    effect(ctx, target, ElementalBGRegistries.DISORIENTED.get(), 30, 0);
                    effect(ctx, target, MobEffects.DARKNESS, 40, 0);
                }
            }
            if (t >= ZoneTimings3.REALM_STRIKE_START && (t - ZoneTimings3.REALM_STRIKE_START) % ZoneTimings3.REALM_STRIKE_EVERY == 0) {
                List<LivingEntity> list = SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets());
                if (!list.isEmpty()) {
                    int n = (t - ZoneTimings3.REALM_STRIKE_START) / ZoneTimings3.REALM_STRIKE_EVERY;
                    LivingEntity target = list.get(n % list.size());
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                    if (!boss(target)) {
                        double ang = n * 2.4D;
                        SpellDamage.impulse(target, Math.cos(ang) * 0.5D, 0.2D, Math.sin(ang) * 0.5D);
                    }
                }
            }
        } else if (t == end) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.5F, z);
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 40, 0);
                effect(ctx, target, ElementalBGRegistries.DISORIENTED.get(), 100, 0);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ time

    /** Slow field: everything inside, enemies and their projectiles, moves in slow motion. */
    private static void slowField(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t % 4 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        boolean dmg = t % 20 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
            effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 12, 3);
            effect(ctx, target, MobEffects.DIG_SLOWDOWN, 12, 2);
            if (dmg) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
            }
        }
        slowProjectiles(z, ctx, c, r, 0.6D);
    }

    /** Time Ultra: a giant clock stops time for everyone inside, then every hit lands at once. */
    private static void collapse(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t >= ZoneTimings3.COLLAPSE_FORM && t < ZoneTimings3.COLLAPSE_RELEASE && t % 4 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                target.addEffect(new MobEffectInstance(ElementalBGRegistries.TIME_STOPPED.get(), 8, 0, false, false), ctx.caster());
                if (!boss(target)) {
                    target.setDeltaMovement(Vec3.ZERO);
                    target.hurtMarked = true;
                }
                if (target instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
                z.hitIds().add(target.getId());
            }
            slowProjectiles(z, ctx, c, r, 0.0D);
        } else if (t == ZoneTimings3.COLLAPSE_RELEASE) {
            for (int id : z.hitIds()) {
                if (ctx.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                    target.removeEffect(ElementalBGRegistries.TIME_STOPPED.get());
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 3.5F, z);
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
                }
            }
            z.hitIds().clear();
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ phoenix

    /** Healing flame around the caster: heals allies, burns enemies. */
    private static void healingFlame(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t == 2) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                target.setSecondsOnFire(4);
            }
        }
        if (t % 10 != 0) {
            return;
        }
        for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, spell.getMaxTargets())) {
            ally.heal(spell.getHeal());
            ally.clearFire();
            if (t % 20 == 0) {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, true));
            }
        }
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage() * 0.4F, z);
            target.setSecondsOnFire(3);
            effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 60, 0);
        }
    }

    /** Phoenix Ultra: three waves of fire around the caster while their wounds close. */
    private static void rebirth(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
        if (t % 10 == 0 && anchor instanceof LivingEntity self) {
            self.heal(Math.max(1.0F, spell.getHeal()));
            self.clearFire();
        }
        for (int i = 0; i < ZoneTimings3.REBIRTH_PULSES.length; i++) {
            if (t != ZoneTimings3.REBIRTH_PULSES[i]) {
                continue;
            }
            float mult = i == ZoneTimings3.REBIRTH_PULSES.length - 1 ? 1.8F : 1.0F;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius() * (0.7F + 0.15F * i), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * mult, z);
                target.setSecondsOnFire(5);
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), Math.max(60, spell.getStatusTicks()), 1);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, anchor.position());
        }
    }

    // ------------------------------------------------------------------ dragon

    /** Claw pounce: three slashes in front of the caster after the leap. */
    private static void claws(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        // the lifetime carries the pounce travel time on top of CLAW_LIFE; slashes start after landing
        int local = t - Math.max(0, z.getLifetime() - ZoneTimings3.CLAW_LIFE);
        for (int i = 0; i < ZoneTimings3.CLAW_HITS.length; i++) {
            if (local != ZoneTimings3.CLAW_HITS[i]) {
                continue;
            }
            Spell spell = ctx.spell();
            boolean last = i == ZoneTimings3.CLAW_HITS.length - 1;
            Vec3 look = anchor.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0D, look.z);
            flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
            Vec3 hit = anchor.position().add(0.0D, 1.0D, 0.0D).add(flat.scale(2.0D));
            for (LivingEntity target : SpellTargeting.inSphere(ctx, hit, z.getRadius(), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * (last ? 1.5F : 1.0F), z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, flat.x * (last ? 1.0D : 0.35D), last ? 0.5D : 0.1D, flat.z * (last ? 1.0D : 0.35D));
                }
            }
        }
    }

    /** Dragon Ultra: the caster becomes a dragon and charges along their look, trampling and breathing fire. */
    private static void dragonForm(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        // keep the entity (and so its client tracking) with the charging caster
        z.setPos(anchor.getX(), anchor.getY(), anchor.getZ());
        Spell spell = ctx.spell();
        Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
        if (t % ZoneTimings3.FORM_TRAMPLE_EVERY == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.6F, z);
                if (!boss(target)) {
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
                }
            }
        }
        if (t % ZoneTimings3.FORM_BREATH_EVERY == 0 && anchor instanceof LivingEntity living) {
            Vec3 eye = living.getEyePosition();
            Vec3 end = eye.add(living.getLookAngle().scale(10.0D));
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, eye, end, 1.8D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.8F, z);
                target.setSecondsOnFire(4);
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 60, 1);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Drags a target toward {@code c}; returns its distance. Bosses are not moved. */
    private static double pull(LivingEntity target, Vec3 c, double strength, double deadZone) {
        Vec3 to = c.subtract(target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D));
        double dist = to.length();
        if (!boss(target) && dist > deadZone) {
            Vec3 v = to.scale(strength / dist);
            SpellDamage.impulse(target, v.x, v.y * 0.5D + 0.02D, v.z);
            target.fallDistance = 0.0F;
        }
        return dist;
    }

    /** Scales the velocity of other players' projectiles inside the zone (0 = frozen in place). */
    private static void slowProjectiles(SpellZoneEntity z, SpellContext ctx, Vec3 c, double r, double factor) {
        ServerPlayer caster = ctx.caster();
        AABB box = new AABB(c, c).inflate(r);
        List<Projectile> projectiles = z.level().getEntitiesOfClass(Projectile.class, box, p -> p.getOwner() != caster);
        for (int i = 0; i < Math.min(MAX_SLOWED_PROJECTILES, projectiles.size()); i++) {
            Projectile p = projectiles.get(i);
            p.setDeltaMovement(p.getDeltaMovement().scale(factor));
            p.hurtMarked = true;
        }
    }

    private static boolean boss(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES);
    }

    private static void effect(SpellContext ctx, LivingEntity target, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), ctx.caster());
    }
}
