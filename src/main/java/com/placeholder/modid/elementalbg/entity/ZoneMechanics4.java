package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellMechanics;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.ZoneTimings4;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.13.0 batch 4 zone behaviours (Void, Spectrum, Space, Reaper, Chaos, Aurora, Explosion, Illusion, Acid,
 * Angel, Slime, Technology, Creation, Solar). Same rules as the earlier ZoneMechanics classes: server only,
 * entity queries every 2-10 ticks, capped target lists, block changes only through the terrain queue, at most
 * one FX packet per discrete event. Timings shared with the client painter live in {@link ZoneTimings4}.
 */
final class ZoneMechanics4 {
    private static final int MAX_PROJECTILES = 20;
    /** Persistent-data key: game time until which an entity cannot use a void gate again. */
    private static final String GATE_COOLDOWN = "elementalbg_gate";

    private ZoneMechanics4() {
    }

    static boolean handles(SpellShape shape) {
        return switch (shape) {
            case NULL_FIELD, VOID_RIFT, RAINBOW_FAN, SPACE_SLASH, DEATH_MARK, SCYTHE_SPIN, CHAOS_FIELD, AURORA_RIBBON,
                    TIMED_BOMB, MINEFIELD, GOO_POOL, PURIFY, BOUNCE_DOME, MISSILE_SALVO, TURRET, CORONA, VOID_GATE,
                    VOID_ERASURE, SPECTRUM_CASCADE, SINGULARITY, GRIM_REAPER, CHAOS_RAIN, AURORA_CURTAIN, NUKE,
                    MIRROR_MAZE, ACID_DELUGE, HEAVEN_PILLAR, GIANT_SLIME, ORBITAL_ARRAY, FORTRESS, ARTIFICIAL_SUN -> true;
            default -> false;
        };
    }

    /** Lifetime override at configure time, or -1 for the spell's own duration. */
    static int lifetime(SpellShape shape) {
        return switch (shape) {
            case RAINBOW_FAN -> ZoneTimings4.FAN_LIFE;
            case SPACE_SLASH -> ZoneTimings4.SLASH_LIFE;
            case DEATH_MARK -> ZoneTimings4.MARK_LIFE;
            case SCYTHE_SPIN -> ZoneTimings4.SPIN_LIFE;
            case TIMED_BOMB -> ZoneTimings4.BOMB_LIFE;
            case PURIFY -> ZoneTimings4.PURIFY_LIFE;
            case MISSILE_SALVO -> ZoneTimings4.SALVO_LIFE;
            case VOID_GATE -> ZoneTimings4.GATE_LIFE;
            case VOID_ERASURE -> ZoneTimings4.ERASURE_LIFE;
            case SPECTRUM_CASCADE -> ZoneTimings4.CASCADE_LIFE;
            case SINGULARITY -> ZoneTimings4.SINGULARITY_LIFE;
            case GRIM_REAPER -> ZoneTimings4.REAPER_LIFE;
            case NUKE -> ZoneTimings4.NUKE_LIFE;
            case HEAVEN_PILLAR -> ZoneTimings4.PILLAR_LIFE;
            case GIANT_SLIME -> ZoneTimings4.GIANT_LIFE;
            case ORBITAL_ARRAY -> ZoneTimings4.ARRAY_LIFE;
            case ARTIFICIAL_SUN -> ZoneTimings4.SUN_LIFE;
            default -> -1;
        };
    }

    /** Culling half-size, or -1 to use the default. */
    static double visualRadius(SpellShape shape, float radius) {
        if (!handles(shape)) {
            return -1.0D;
        }
        return switch (shape) {
            case VOID_GATE -> 6.0D;
            case RAINBOW_FAN, VOID_RIFT, SPACE_SLASH -> 40.0D;
            case NUKE, SINGULARITY -> Math.max(radius * 2.5D + 2.0D, 30.0D);
            case ARTIFICIAL_SUN, HEAVEN_PILLAR, ORBITAL_ARRAY, MISSILE_SALVO, SPECTRUM_CASCADE, GIANT_SLIME -> Math.max(radius * 1.5D + 2.0D, 26.0D);
            default -> Math.max(radius * 1.5D + 1.0D, 18.0D);
        };
    }

    static void tick(SpellZoneEntity z, SpellContext ctx) {
        int t = z.age();
        switch (z.getShape()) {
            case NULL_FIELD -> nullField(z, ctx, t);
            case VOID_RIFT -> voidRift(z, ctx, t);
            case VOID_GATE -> gate(z, ctx, t);
            case RAINBOW_FAN -> rainbowFan(z, ctx, t);
            case SPACE_SLASH -> spaceSlash(z, ctx, t);
            case DEATH_MARK -> deathMark(z, ctx, t);
            case SCYTHE_SPIN -> scytheSpin(z, ctx, t);
            case CHAOS_FIELD -> chaosField(z, ctx, t);
            case AURORA_RIBBON -> auroraRibbon(z, ctx, t);
            case TIMED_BOMB -> timedBomb(z, ctx, t);
            case MINEFIELD -> minefield(z, ctx, t);
            case GOO_POOL -> gooPool(z, ctx, t);
            case PURIFY -> purify(z, ctx, t);
            case BOUNCE_DOME -> bounceDome(z, ctx, t);
            case MISSILE_SALVO -> missileSalvo(z, ctx, t);
            case TURRET -> turret(z, ctx, t);
            case CORONA -> corona(z, ctx, t);
            case VOID_ERASURE -> voidErasure(z, ctx, t);
            case SPECTRUM_CASCADE -> spectrumCascade(z, ctx, t);
            case SINGULARITY -> singularity(z, ctx, t);
            case GRIM_REAPER -> grimReaper(z, ctx, t);
            case CHAOS_RAIN -> chaosRain(z, ctx, t);
            case AURORA_CURTAIN -> auroraCurtain(z, ctx, t);
            case NUKE -> nuke(z, ctx, t);
            case MIRROR_MAZE -> mirrorMaze(z, ctx, t);
            case ACID_DELUGE -> acidDeluge(z, ctx, t);
            case HEAVEN_PILLAR -> heavenPillar(z, ctx, t);
            case GIANT_SLIME -> giantSlime(z, ctx, t);
            case ORBITAL_ARRAY -> orbitalArray(z, ctx, t);
            case FORTRESS -> fortress(z, ctx, t);
            case ARTIFICIAL_SUN -> artificialSun(z, ctx, t);
            default -> {
            }
        }
    }

    /** @return true if the shape is a batch-4 one (expiry handled here). */
    static boolean expire(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        switch (z.getShape()) {
            case VOID_RIFT -> {
                // the rift snaps shut: one last hit along the whole tear
                Vec3[] seg = riftSegment(z, spell);
                for (LivingEntity target : SpellTargeting.alongSegment(ctx, seg[0], seg[1], 2.2D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.6F, z);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, seg[1]);
            }
            case SPACE_SLASH -> {
                Vec3[] seg = tearSegment(z);
                for (LivingEntity target : SpellTargeting.alongSegment(ctx, seg[0], seg[1], 2.5D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.2F, z);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position().add(z.getDirX() * z.getRadius() * 0.6D, 0.0D,
                        z.getDirZ() * z.getRadius() * 0.6D));
            }
            case AURORA_CURTAIN, CHAOS_FIELD, ACID_DELUGE, MIRROR_MAZE -> {
                Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                }
                if (z.getShape() == SpellShape.ACID_DELUGE && spell.modifiesTerrain()) {
                    TerrainShapes.crater(ctx.level(), z.position(), z.getRadius() * 0.35F, spell.getElement());
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
            }
            case FORTRESS -> SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
            case VOID_GATE -> {
                if (z.level().getEntity(z.linkId()) instanceof SpellZoneEntity other && other.isAlive()) {
                    other.setLinkId(-1);
                }
            }
            default -> {
                return handles(z.getShape());
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Void

    /** Field around the caster: enemy projectiles vanish, enemies inside take true damage and are slowed. */
    private static void nullField(SpellZoneEntity z, SpellContext ctx, int t) {
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t % 2 == 0) {
            erase(z, ctx, c, r);
        }
        if (t % 10 == 5) {
            Spell spell = ctx.spell();
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
            }
        }
    }

    private static Vec3[] riftSegment(SpellZoneEntity z, Spell spell) {
        Vec3 a = z.position().add(z.getDirX() * 2.0D, 1.0D, z.getDirZ() * 2.0D);
        double len = Math.max(10.0D, spell.getRange());
        Vec3 pivot = z.position().add(0.0D, 1.2D, 0.0D);
        return new Vec3[]{z.tilt(a, pivot), z.tilt(a.add(z.getDirX() * len, 0.0D, z.getDirZ() * len), pivot)};
    }

    /** A tear along the look direction: swallows projectiles, drags enemies into the line, true damage. */
    private static void voidRift(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < ZoneTimings4.RIFT_OPEN) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3[] seg = riftSegment(z, spell);
        if (t % 2 == 0) {
            Vec3 mid = seg[0].add(seg[1]).scale(0.5D);
            double half = seg[0].distanceTo(seg[1]) * 0.5D + 2.0D;
            AABB box = new AABB(mid, mid).inflate(half, 3.0D, half);
            eraseIn(z, ctx, box, seg);
        }
        if (t == ZoneTimings4.RIFT_OPEN || t % 6 == 0) {
            boolean dmg = t == ZoneTimings4.RIFT_OPEN || t % 12 == 0;
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, seg[0], seg[1], z.getRadius(), spell.getMaxTargets())) {
                Vec3 p = closestOnSegment(seg[0], seg[1], target.position().add(0.0D, 1.0D, 0.0D));
                pull(target, p, 0.35D, 0.6D);
                if (dmg) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                }
            }
        }
    }

    /** Two linked portals: the caster and allies stepping into one come out of the other. */
    private static void gate(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t % 2 != 0 || t < 6) {
            return;
        }
        if (!(z.level().getEntity(z.linkId()) instanceof SpellZoneEntity other) || !other.isAlive()) {
            return;
        }
        long now = ctx.gameTime();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        for (LivingEntity user : SpellTargeting.alliesInSphere(ctx, c, 1.4D, 4)) {
            if (user.getPersistentData().getLong(GATE_COOLDOWN) > now) {
                continue;
            }
            user.getPersistentData().putLong(GATE_COOLDOWN, now + 30);
            Vec3 out = other.position().add(other.getDirX() * 1.2D, 0.1D, other.getDirZ() * 1.2D);
            Vec3 v = user.getDeltaMovement();
            if (user instanceof ServerPlayer player) {
                player.teleportTo(out.x, out.y, out.z);
                player.resetFallDistance();
            } else {
                user.teleportTo(out.x, out.y, out.z);
            }
            user.setDeltaMovement(v);
            user.hurtMarked = true;
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, out);
        }
    }

    /** Ultra: a sphere of nothing forms, then erases what is inside with true damage and a crater. */
    private static void voidErasure(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.5D, 0.0D);
        float r = z.getRadius();
        if (t % 2 == 0) {
            erase(z, ctx, c, r * 1.3D);
        }
        if (t < ZoneTimings4.ERASURE_AT && t % 4 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.3D, spell.getMaxTargets())) {
                pull(target, c, 0.18D, 1.0D);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 10, 3);
            }
        }
        if (t == ZoneTimings4.ERASURE_AT) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.0F, z);
                SpellMechanics.trueDamage(ctx, target, spell.getDamage() * ctx.damageMultiplier());
                effect(ctx, target, MobEffects.DARKNESS, 80, 0);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.5F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ Spectrum

    /** Seven rainbow lasers fan out from the caster and sweep side to side. */
    private static void rainbowFan(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 4 || t % 4 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Entity anchor = z.getAnchor();
        Vec3 origin = (anchor != null ? anchor.position() : z.position()).add(0.0D, 1.3D, 0.0D);
        double len = Math.max(12.0D, spell.getRange());
        it.unimi.dsi.fastutil.ints.IntOpenHashSet hitThisPulse = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
        for (int i = 0; i < ZoneTimings4.FAN_BEAMS; i++) {
            double a = ZoneTimings4.fanAngle(i, t);
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            double dx = z.getDirX() * cos - z.getDirZ() * sin;
            double dz = z.getDirZ() * cos + z.getDirX() * sin;
            Vec3 end = z.tilt(origin.add(dx * len, 0.0D, dz * len), origin.subtract(0.0D, 0.1D, 0.0D));
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, origin, end, 1.2D, spell.getMaxTargets())) {
                if (hitThisPulse.add(target.getId())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                }
            }
        }
    }

    /** Ultra: seven giant colour beams land one after another around the area, then converge. */
    private static void spectrumCascade(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        int i = ZoneTimings4.cascadeAt(t);
        if (i >= 0) {
            double a = i * Math.PI * 2.0D / ZoneTimings4.FAN_BEAMS;
            Vec3 p = z.position().add(Math.cos(a) * r * 0.55D, 0.0D, Math.sin(a) * r * 0.55D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), r * 0.45D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                SpellDamage.knockbackFrom(target, p, spell.getKnockback() * 0.5F);
            }
            SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, p, 0.0F, 0.0F, -1, 0);
        }
        if (t == ZoneTimings4.CASCADE_FINAL) {
            Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.2F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.35F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ Space

    /** The open tear a space slash leaves: perpendicular to the facing, in front of the caster. */
    private static Vec3[] tearSegment(SpellZoneEntity z) {
        double r = z.getRadius();
        Vec3 mid = z.position().add(z.getDirX() * r * 0.6D, 1.0D, z.getDirZ() * r * 0.6D);
        Vec3 side = new Vec3(-z.getDirZ(), 0.0D, z.getDirX()).scale(r * 0.85D);
        Vec3 pivot = z.position().add(0.0D, 1.2D, 0.0D);
        return new Vec3[]{z.tilt(mid.subtract(side), pivot), z.tilt(mid.add(side), pivot)};
    }

    /** A huge slash in front of the caster rips space open; the tear keeps sucking enemies in. */
    private static void spaceSlash(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        if (t == ZoneTimings4.SLASH_AT) {
            Vec3 origin = z.position();
            Vec3 aim = z.aim();
            Vec3 eye = origin.add(0.0D, 1.2D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, eye.add(aim.scale(r * 0.5D)), r * 1.1D, spell.getMaxTargets())) {
                Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(eye);
                double dist = to.length();
                if (dist > 1.5D && to.dot(aim) / dist < 0.2D) {
                    continue;
                }
                SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
            }
            if (spell.modifiesTerrain()) {
                Vec3[] seg = tearSegment(z);
                TerrainShapes.crater(ctx.level(), seg[0].add(seg[1]).scale(0.5D).subtract(0.0D, 1.0D, 0.0D), 2.5F, spell.getElement());
            }
            return;
        }
        if (t > ZoneTimings4.SLASH_AT && t % 4 == 0) {
            Vec3[] seg = tearSegment(z);
            boolean dmg = t % 12 == 0;
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, seg[0], seg[1], r * 0.7D, spell.getMaxTargets())) {
                pull(target, closestOnSegment(seg[0], seg[1], target.position().add(0.0D, 1.0D, 0.0D)), 0.3D, 0.8D);
                if (dmg) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
                }
            }
        }
    }

    /** Ultra: a black hole pulls in everything (creatures, items, projectiles), then explodes. */
    private static void singularity(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        Vec3 c = z.position().add(0.0D, 2.5D, 0.0D);
        if (t < ZoneTimings4.SINGULARITY_BLAST) {
            if (t % 2 == 0) {
                double strength = 0.2D + 0.5D * t / ZoneTimings4.SINGULARITY_BLAST;
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 2.0D, spell.getMaxTargets())) {
                    pull(target, c, strength, 0.8D);
                    if (t % 10 == 0 && target.distanceToSqr(c) < r * r * 0.12D) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.6F, z);
                    }
                }
                AABB box = new AABB(c, c).inflate(r * 2.0D);
                List<Entity> loose = z.level().getEntities(z, box,
                        e -> e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof Projectile);
                for (int i = 0; i < Math.min(MAX_PROJECTILES, loose.size()); i++) {
                    Entity e = loose.get(i);
                    Vec3 to = c.subtract(e.position());
                    double d = to.length();
                    if (d > 0.6D) {
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.6D).add(to.scale(0.3D / d)));
                        e.hurtMarked = true;
                    }
                }
            }
            return;
        }
        if (t == ZoneTimings4.SINGULARITY_BLAST) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 1.5F);
                SpellDamage.impulse(target, 0.0D, 0.8D, 0.0D);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.5F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ Reaper

    /** Marks enemies with a death sigil (no healing), then reaps them all at once. */
    private static void deathMark(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        if (t == ZoneTimings4.MARK_AT) {
            Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
                z.hitIds().add(target.getId());
                effect(ctx, target, ElementalBGRegistries.SOUL_SEAL.get(), ZoneTimings4.MARK_REAP + 80, 0);
                effect(ctx, target, MobEffects.GLOWING, ZoneTimings4.MARK_REAP, 0);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, ZoneTimings4.MARK_REAP, 1);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
        } else if (t == ZoneTimings4.MARK_REAP) {
            for (int id : z.hitIds()) {
                if (z.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                    // EXECUTE mechanic on the spell adds the missing-health bonus
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.8F, z);
                }
            }
            z.hitIds().clear();
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
        }
    }

    /** Two scythes whirl around the caster, cutting and drawing enemies in. */
    private static void scytheSpin(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t % 5 != 2) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            pull(target, c, 0.25D, 1.8D);
        }
    }

    /** Ultra: Death itself rises behind the caster and swings its scythe three times, then reaps. */
    private static void grimReaper(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        for (int swing : ZoneTimings4.REAPER_SWINGS) {
            if (t == swing) {
                float healed = 0.0F;
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                    float before = target.getHealth();
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                    healed += Math.max(0.0F, before - target.getHealth());
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 0.6F);
                }
                if (spell.getHeal() > 0.0F && healed > 0.0F) {
                    ctx.caster().heal(Math.min(8.0F, healed * spell.getHeal() * 0.2F));
                }
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                return;
            }
        }
        if (t == ZoneTimings4.REAPER_FINAL) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
                if (!boss && target.getHealth() <= target.getMaxHealth() * 0.3F) {
                    SpellMechanics.trueDamage(ctx, target, target.getHealth() + 1.0F);
                } else {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                }
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
        }
    }

    // ------------------------------------------------------------------ Chaos

    /** Unstable field: every pulse a random point bursts; every hit rolls a random effect. */
    private static void chaosField(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 6 || t % ZoneTimings4.CHAOS_EVERY != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage() * 0.6F, z);
        }
        Vec3 p = z.meteorPoint(t);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), 2.8D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, p, spell.getKnockback());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, p);
    }

    /** Ultra: chaos bolts rain on random points; some tear the ground. */
    private static void chaosRain(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 10 || t % ZoneTimings4.CHAOS_RAIN_EVERY != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 p = z.meteorPoint(t);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), 3.0D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, p, spell.getKnockback() * 0.6F);
        }
        if (spell.modifiesTerrain() && t % 12 == 0) {
            TerrainShapes.crater(ctx.level(), p, 2.0F, spell.getElement());
        }
        if (t % 6 == 0) {
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, p);
        }
    }

    // ------------------------------------------------------------------ Aurora

    /** Waving ribbons of light: hit enemies many times, heal and hasten allies. */
    private static void auroraRibbon(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 4 || t % 6 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
        }
        healAllies(ctx, c, z.getRadius(), Math.max(1.0F, spell.getHeal()), 1);
    }

    /** Ultra: a sky-high curtain of light; enemies under it freeze and burn, allies regenerate and run. */
    private static void auroraCurtain(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 8 || t % 8 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
        }
        healAllies(ctx, c, z.getRadius(), Math.max(1.5F, spell.getHeal()), 2);
    }

    // ------------------------------------------------------------------ Explosion

    /** Planted bomb: counts down, then a big blast that leaves a crater. */
    private static void timedBomb(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t != ZoneTimings4.BOMB_FUSE) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 0.5D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            float falloff = (float) Math.max(0.5D, 1.0D - target.position().distanceTo(c) / (z.getRadius() * 1.6D));
            SpellDamage.hurt(ctx, target, spell.getDamage() * falloff, z);
            SpellDamage.knockbackFrom(target, c, spell.getKnockback());
            SpellDamage.impulse(target, 0.0D, 0.6D, 0.0D);
        }
        if (spell.modifiesTerrain()) {
            TerrainShapes.crater(ctx.level(), z.position(), z.getRadius() * 0.5F, spell.getElement());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
    }

    /** Six proximity mines; the synced state is a bit mask of mines that already went off. */
    private static void minefield(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < ZoneTimings4.MINE_ARM || t % 2 != 0) {
            return;
        }
        int state = z.zoneState();
        if (state == (1 << ZoneTimings4.MINES) - 1) {
            z.discard();
            return;
        }
        Spell spell = ctx.spell();
        float r = z.getRadius();
        List<LivingEntity> near = SpellTargeting.inSphere(ctx, z.position(), r + 2.0D, 16);
        if (near.isEmpty()) {
            return;
        }
        for (int i = 0; i < ZoneTimings4.MINES; i++) {
            if ((state & (1 << i)) != 0) {
                continue;
            }
            Vec3 m = minePos(z, i);
            boolean tripped = false;
            for (LivingEntity e : near) {
                if (e.distanceToSqr(m) < 3.2D) {
                    tripped = true;
                    break;
                }
            }
            if (!tripped) {
                continue;
            }
            state |= 1 << i;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, m.add(0.0D, 0.5D, 0.0D), 3.5D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                SpellDamage.knockbackFrom(target, m, spell.getKnockback());
                SpellDamage.impulse(target, 0.0D, 0.7D, 0.0D);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), m, 2.0F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, m);
            break;
        }
        z.setZoneState(state);
    }

    static Vec3 minePos(SpellZoneEntity z, int i) {
        double d = z.getRadius() * ZoneTimings4.mineDist(i);
        return z.position().add(ZoneTimings4.mineX(i) * d, 0.0D, ZoneTimings4.mineZ(i) * d);
    }

    /** Ultra: siren, white flash, the blast and a mushroom cloud; the ground keeps burning for a while. */
    private static void nuke(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        if (t == ZoneTimings4.NUKE_BLAST) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                float falloff = (float) Math.max(0.45D, 1.0D - target.position().distanceTo(c) / (r * 1.8D));
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F * falloff, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 1.6F);
                SpellDamage.impulse(target, 0.0D, 1.0D, 0.0D);
                target.setSecondsOnFire(8);
                effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), 60, 0);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), Math.max(6.0F, r * 0.5F), spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        } else if (t > ZoneTimings4.NUKE_BLAST && t % 10 == 0) {
            // fallout: weakness and slow poison under the cloud
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.25F, z);
                effect(ctx, target, MobEffects.WEAKNESS, 60, 1);
                effect(ctx, target, MobEffects.POISON, 60, 0);
            }
        }
    }

    // ------------------------------------------------------------------ Illusion

    /** Ultra: a ring of mirrors traps enemies; mirror doubles strike from every side. */
    private static void mirrorMaze(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        Vec3 c = z.position();
        if (t % 4 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r + 3.0D, spell.getMaxTargets())) {
                Vec3 to = target.position().subtract(c);
                double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                if (flat > r - 1.0D && flat < r + 3.0D && !target.getType().is(Tags.EntityTypes.BOSSES)) {
                    // bounced back off the mirror wall
                    SpellDamage.impulse(target, -to.x / flat * 0.6D, 0.15D, -to.z / flat * 0.6D);
                }
                if (flat <= r) {
                    effect(ctx, target, ElementalBGRegistries.DISORIENTED.get(), 30, 0);
                }
            }
        }
        if (t >= 10 && t % 8 == 0) {
            List<LivingEntity> inside = SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets());
            if (!inside.isEmpty()) {
                LivingEntity target = inside.get((t / 8) % inside.size());
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, MobEffects.BLINDNESS, 30, 0);
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, target.position());
            }
        }
    }

    // ------------------------------------------------------------------ Acid / Slime pools

    /** Puddle on the ground: acid corrodes armor, slime glues feet (the spell's own mechanic). */
    private static void gooPool(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t % 10 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 0.5D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            if (target.getY() - z.getY() > 2.0D) {
                continue;
            }
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
        }
    }

    /** Ultra: acid clouds pour down; armor melts, the ground is eaten away at the end. */
    private static void acidDeluge(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 10 || t % 6 != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        boolean melt = t % 24 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, z.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            if (melt) {
                SpellMechanics.corrode(ctx, target, 2, 10);
            }
        }
    }

    /** Ultra: a giant slime crashes down and splits into slimes that hop outward. */
    private static void giantSlime(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        if (t == ZoneTimings4.GIANT_LAND) {
            Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.7D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.0F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
            return;
        }
        int hop = ZoneTimings4.hopAt(t);
        if (hop < 0) {
            return;
        }
        List<LivingEntity> hit = new ArrayList<>();
        for (int j = 0; j < ZoneTimings4.GIANT_SPLITS; j++) {
            Vec3 p = slimePos(z, j, hop);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), 3.0D, spell.getMaxTargets())) {
                if (!hit.contains(target)) {
                    hit.add(target);
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.7F, z);
                    SpellDamage.impulse(target, 0.0D, 0.7D, 0.0D);
                }
            }
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
    }

    static Vec3 slimePos(SpellZoneEntity z, int split, int hop) {
        double a = split * Math.PI * 2.0D / ZoneTimings4.GIANT_SPLITS + hop * 0.35D;
        double d = z.getRadius() * ZoneTimings4.hopDist(hop);
        return z.position().add(Math.cos(a) * d, 0.0D, Math.sin(a) * d);
    }

    /** A springy dome on the caster: enemy projectiles bounce back at their shooter, enemies are flung off. */
    private static void bounceDome(SpellZoneEntity z, SpellContext ctx, int t) {
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        ServerPlayer caster = ctx.caster();
        if (t % 2 == 0) {
            AABB box = new AABB(c, c).inflate(r + 1.0D);
            List<Projectile> projectiles = z.level().getEntitiesOfClass(Projectile.class, box,
                    p -> !friendly(caster, p.getOwner()) && !z.hitIds().contains(p.getId()));
            for (int i = 0; i < Math.min(MAX_PROJECTILES, projectiles.size()); i++) {
                Projectile p = projectiles.get(i);
                Entity shooter = p.getOwner();
                Vec3 v = p.getDeltaMovement();
                double speed = Math.max(0.8D, v.length() * 1.2D);
                Vec3 dir = shooter != null ? shooter.position().add(0.0D, shooter.getBbHeight() * 0.6D, 0.0D)
                        .subtract(p.position()).normalize() : v.scale(-1.0D).normalize();
                p.setDeltaMovement(dir.scale(speed));
                p.setOwner(caster);
                p.hurtMarked = true;
                z.hitIds().add(p.getId());
            }
        }
        if (t % 6 == 0) {
            Spell spell = ctx.spell();
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.9D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                SpellDamage.impulse(target, 0.0D, 0.45D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------------ Angel

    /** Holy light: cleanses harmful effects from the caster and allies, heals them, smites enemies nearby. */
    private static void purify(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t != ZoneTimings4.PURIFY_AT) {
            follow(z);
            return;
        }
        Spell spell = ctx.spell();
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, 8)) {
            cleanse(ally);
            ally.heal(Math.max(2.0F, spell.getHeal()));
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, true));
        }
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, c, spell.getKnockback());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
    }

    /** Ultra: a column of heavenly light slams down and keeps burning; allies inside are cleansed and healed. */
    private static void heavenPillar(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
        if (t == ZoneTimings4.PILLAR_SLAM) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.7D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.5F, z);
                SpellDamage.impulse(target, 0.0D, 0.9D, 0.0D);
            }
            for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, 8)) {
                cleanse(ally);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.3F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        } else if (t > ZoneTimings4.PILLAR_SLAM && t % 8 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.7D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.6F, z);
            }
            healAllies(ctx, c, r, Math.max(1.5F, spell.getHeal()), 0);
        }
    }

    // ------------------------------------------------------------------ Technology

    /** Locks onto enemies, then missiles fall from the sky one after another. */
    private static void missileSalvo(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        if (t == ZoneTimings4.SALVO_LOCK) {
            lockTargets(z, ctx, z.getRadius() * 1.3D, ZoneTimings4.SALVO_MISSILES);
            return;
        }
        int i = ZoneTimings4.missileAt(t);
        if (i < 0) {
            return;
        }
        Vec3 p = lockedPoint(z, i, t);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 0.8D, 0.0D), 2.8D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, p, spell.getKnockback());
        }
        if (spell.modifiesTerrain() && i % 3 == 0) {
            TerrainShapes.crater(ctx.level(), p, 1.8F, spell.getElement());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, p);
    }

    /** Ultra: satellites lock onto up to five enemies and track them with lasers, then converge. */
    private static void orbitalArray(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        if (t == ZoneTimings4.ARRAY_LOCK) {
            lockTargets(z, ctx, r * 1.4D, ZoneTimings4.ARRAY_BEAMS);
            return;
        }
        if (t >= ZoneTimings4.ARRAY_FIRE && t < ZoneTimings4.ARRAY_FINAL && t % 6 == 0) {
            for (int i = 0; i < ZoneTimings4.ARRAY_BEAMS; i++) {
                Vec3 p = lockedPoint(z, i, t);
                for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), 2.0D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                }
            }
        }
        if (t == ZoneTimings4.ARRAY_FINAL) {
            Vec3 c = z.position().add(0.0D, 1.0D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.4F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    private static void lockTargets(SpellZoneEntity z, SpellContext ctx, double radius, int max) {
        z.hitIds().clear();
        for (LivingEntity target : SpellTargeting.inSphere(ctx, z.position().add(0.0D, 1.0D, 0.0D), radius, max)) {
            z.hitIds().add(target.getId());
            effect(ctx, target, MobEffects.GLOWING, 60, 0);
        }
    }

    /** Current position of locked target {@code i} (cycled), or a pseudo-random spot of the zone. */
    private static Vec3 lockedPoint(SpellZoneEntity z, int i, int t) {
        int n = z.hitIds().size();
        if (n > 0) {
            int k = 0;
            int want = i % n;
            for (int id : z.hitIds()) {
                if (k++ == want) {
                    if (z.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                        return target.position();
                    }
                    break;
                }
            }
        }
        return z.meteorPoint(t + i * 7);
    }

    // ------------------------------------------------------------------ Creation

    /** A built turret: every half second it fires a bolt at the nearest enemy. */
    private static void turret(SpellZoneEntity z, SpellContext ctx, int t) {
        if (t < 8 || t % ZoneTimings4.TURRET_EVERY != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 head = z.position().add(0.0D, 2.2D, 0.0D);
        List<LivingEntity> targets = SpellTargeting.inSphere(ctx, head, z.getRadius(), 1);
        if (!targets.isEmpty()) {
            LivingEntity target = targets.get(0);
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, head, spell.getKnockback());
        }
    }

    /** Ultra: a ring of stone walls goes up around the caster with four turrets; allies inside are tougher. */
    private static void fortress(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        if (t == 2 && spell.modifiesTerrain()) {
            int restore = Math.max(60, z.getLifetime());
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0D;
                Vec3 look = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
                TerrainShapes.wall(ctx.level(), z.position(), look, r * 0.75D, 3, 4, spell.getElement(), restore);
            }
        }
        if (t % 20 == 0) {
            for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, z.position().add(0.0D, 1.0D, 0.0D), r * 0.75D, 8)) {
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false));
            }
        }
        if (t >= 10 && t % ZoneTimings4.FORTRESS_FIRE_EVERY == 0) {
            for (int i = 0; i < ZoneTimings4.FORTRESS_TURRETS; i++) {
                Vec3 head = fortressTurret(z, i).add(0.0D, 4.5D, 0.0D);
                List<LivingEntity> targets = SpellTargeting.inSphere(ctx, head, r * 1.6D, 1);
                if (!targets.isEmpty()) {
                    SpellDamage.hurt(ctx, targets.get(0), spell.getDamage(), z);
                }
            }
        }
    }

    static Vec3 fortressTurret(SpellZoneEntity z, int i) {
        double a = Math.PI / 4.0D + i * Math.PI / 2.0D;
        double d = z.getRadius() * 0.75D;
        return z.position().add(Math.cos(a) * d, 0.0D, Math.sin(a) * d);
    }

    // ------------------------------------------------------------------ Solar

    /** A blazing corona around the caster: blinding flash on cast, then it burns whoever comes close. */
    private static void corona(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = follow(z).add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t == 2) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.4D, spell.getMaxTargets())) {
                effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), Math.max(40, spell.getStatusTicks()), 0);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position());
        }
        if (t % 10 == 5) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                target.setSecondsOnFire(3);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 0.5F);
            }
        }
    }

    /** Ultra: an artificial sun hovers over the area burning and blinding, then collapses and explodes. */
    private static void artificialSun(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        float r = z.getRadius();
        Vec3 ground = z.position().add(0.0D, 1.0D, 0.0D);
        if (t >= ZoneTimings4.SUN_RISE && t < ZoneTimings4.SUN_COLLAPSE && t % 10 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, ground, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                target.setSecondsOnFire(4);
                if (t % 30 == 0) {
                    effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), 40, 0);
                }
            }
        }
        if (t == ZoneTimings4.SUN_COLLAPSE + 10) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, ground, r * 1.2D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                SpellDamage.knockbackFrom(target, ground, spell.getKnockback() * 1.4F);
                SpellDamage.impulse(target, 0.0D, 0.8D, 0.0D);
                target.setSecondsOnFire(8);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), z.position(), r * 0.5F, spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, z.position());
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Anchored zones follow their anchor; returns the zone position. */
    private static Vec3 follow(SpellZoneEntity z) {
        Entity anchor = z.getAnchor();
        if (anchor != null && anchor.isAlive()) {
            z.setPos(anchor.getX(), anchor.getY(), anchor.getZ());
        }
        return z.position();
    }

    private static boolean friendly(ServerPlayer caster, Entity owner) {
        return owner == caster || (owner instanceof Player p && caster.isAlliedTo(p));
    }

    /** Removes enemy projectiles (vanilla and other players' spell shots) within {@code r}. */
    private static void erase(SpellZoneEntity z, SpellContext ctx, Vec3 c, double r) {
        eraseIn(z, ctx, new AABB(c, c).inflate(r), null);
    }

    private static void eraseIn(SpellZoneEntity z, SpellContext ctx, AABB box, Vec3[] segment) {
        ServerPlayer caster = ctx.caster();
        List<Entity> found = z.level().getEntities(z, box, e -> {
            if (e instanceof Projectile p) {
                return !friendly(caster, p.getOwner());
            }
            return e instanceof SpellProjectileEntity s && !friendly(caster, s.getOwnerEntity());
        });
        Vec3 last = null;
        for (int i = 0; i < Math.min(MAX_PROJECTILES, found.size()); i++) {
            Entity e = found.get(i);
            if (segment != null && closestOnSegment(segment[0], segment[1], e.position()).distanceToSqr(e.position()) > 9.0D) {
                continue;
            }
            last = e.position();
            e.discard();
        }
        if (last != null) {
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, last);
        }
    }

    private static Vec3 closestOnSegment(Vec3 a, Vec3 b, Vec3 p) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        if (len2 < 1.0E-6D) {
            return a;
        }
        double k = Math.max(0.0D, Math.min(1.0D, p.subtract(a).dot(ab) / len2));
        return a.add(ab.scale(k));
    }

    private static void pull(LivingEntity target, Vec3 to, double strength, double deadZone) {
        if (target.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        Vec3 d = to.subtract(target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D));
        double len = d.length();
        if (len > deadZone) {
            Vec3 v = d.scale(strength / len);
            SpellDamage.impulse(target, v.x, v.y * 0.5D + 0.03D, v.z);
        }
    }

    private static void healAllies(SpellContext ctx, Vec3 c, double r, float amount, int speedAmp) {
        for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, 8)) {
            ally.heal(amount);
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, speedAmp, false, true));
        }
    }

    private static void cleanse(LivingEntity ally) {
        List<MobEffect> bad = new ArrayList<>();
        for (MobEffectInstance inst : ally.getActiveEffects()) {
            if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                bad.add(inst.getEffect());
            }
        }
        for (MobEffect effect : bad) {
            ally.removeEffect(effect);
        }
        ally.clearFire();
    }

    private static void effect(SpellContext ctx, LivingEntity target, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), ctx.caster());
    }
}
