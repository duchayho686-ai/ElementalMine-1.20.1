package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;


/**
 * 0.10.0 batch 1 zone behaviours (Fire, Water, Grass, Wind, Storm, Earth, Sound). Kept out of
 * {@link SpellZoneEntity} so that class stays readable. Rules: server only, queries every 2-4 ticks
 * (single-target bubble every 2), capped target lists, block changes only through the batched
 * {@link TerrainManager} queue, one FX packet per discrete event.
 */
final class ZoneMechanics {
    private static final float TAU = (float) (Math.PI * 2.0D);

    private ZoneMechanics() {
    }

    static void tick(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        int t = z.age();
        Vec3 c = z.position();
        float r = z.getRadius();
        switch (z.getShape()) {
            case WHIRLPOOL, MAELSTROM -> {
                boolean big = z.getShape() == com.placeholder.modid.elementalbg.spell.SpellShape.MAELSTROM;
                if (t % 4 == 0) {
                    swirl(ctx, z, c, r * 1.5D, big ? 0.42D : 0.26D, big ? 0.36D : 0.3D, t % (big ? 10 : 12) == 0,
                            spell.getDamage() * (big ? 0.5F : 1.0F), r * 0.8D);
                }
                if (big && t == z.getLifetime() - 24) {
                    geyser(ctx, z, c, r, spell.getDamage() * 3.0F, 1.6D);
                    SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                }
            }
            case ROOT_BIND -> {
                if (t == 3) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        root(ctx, target, Math.min(100, spell.getStatusTicks()));
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                } else if (t > 3 && t % 4 == 0) {
                    boolean dmg = t % 20 == 0;
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.9D, spell.getMaxTargets())) {
                        root(ctx, target, 14);
                        if (dmg) {
                            SpellDamage.hurt(ctx, target, spell.getDamage() * 0.25F, z);
                        }
                    }
                }
            }
            case SPORE_CLOUD -> {
                if (t % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.35F, z);
                        effect(ctx, target, MobEffects.POISON, Math.max(60, spell.getStatusTicks()), 1);
                        effect(ctx, target, MobEffects.CONFUSION, 80, 0);
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                    }
                }
            }
            case UPDRAFT -> {
                if (t == 2) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        if (!boss(target)) {
                            target.setDeltaMovement(0.0D, 1.3D, 0.0D);
                            target.hurtMarked = true;
                            target.fallDistance = 0.0F;
                        }
                        z.hitIds().add(target.getId());
                    }
                } else if (t == SpellZoneEntity.UPDRAFT_SLAM) {
                    // combo finisher: everyone still caught in the column is slammed down
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 4.0D, 0.0D), r + 4.0D,
                            spell.getMaxTargets())) {
                        if (!z.hitIds().contains(target.getId())) {
                            continue;
                        }
                        Vec3 v = target.getDeltaMovement();
                        target.setDeltaMovement(v.x * 0.2D, -2.2D, v.z * 0.2D);
                        target.hurtMarked = true;
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 1.2F, z);
                        effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 16, 0);
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                }
            }
            case CYCLONE -> {
                if (t % 4 == 0) {
                    Vec3 core = z.front(t);
                    spin(ctx, z, core, r * 1.2D, 0.3D, 0.26D, 0.2D, SpellZoneEntity.CYCLONE_SPEED, t % 12 == 0,
                            spell.getDamage());
                }
            }
            case THUNDER_STRIKE -> {
                for (int i = 0; i < SpellZoneEntity.THUNDER_STRIKES.length; i++) {
                    if (t == SpellZoneEntity.THUNDER_STRIKES[i]) {
                        Vec3 p = i == 1 ? c : c.add(Mth.cos(i * 2.1F) * r * 0.35D, 0.0D, Mth.sin(i * 2.1F) * r * 0.35D);
                        for (LivingEntity target : SpellTargeting.inSphere(ctx, p, r * 0.75D, spell.getMaxTargets())) {
                            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                            SpellDamage.knockbackFrom(target, p, spell.getKnockback() * 0.5F);
                            effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 20, 0);
                        }
                        if (i == SpellZoneEntity.THUNDER_STRIKES.length - 1 && spell.modifiesTerrain()) {
                            TerrainShapes.crater(ctx.level(), p, Math.min(3.0F, r * 0.35F), spell.getElement());
                        }
                        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, p, 0.0F, 0.0F, -1, 0);
                    }
                }
            }
            case SPIKE_LINE -> spikeLine(z, ctx, t);
            case CONE_BLAST -> {
                if (t == 1) {
                    coneBlast(z, ctx);
                }
            }
            case BUBBLE_PRISON -> bubble(z, ctx, t);
            case SURF -> {
                if (t % 2 == 0) {
                    surf(z, ctx);
                }
            }
            case THORN_FOREST -> {
                float grow = Math.min(1.0F, t / 20.0F);
                if (t == 20) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                        root(ctx, target, 50);
                        if (!boss(target)) {
                            SpellDamage.impulse(target, 0.0D, 0.55D, 0.0D);
                        }
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                } else if (t % 8 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * grow, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                        effect(ctx, target, MobEffects.POISON, 60, 0);
                    }
                }
                if (t % 20 == 0 && spell.getHeal() > 0.0F) {
                    for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, spell.getMaxTargets())) {
                        ally.heal(spell.getHeal());
                    }
                }
            }
            case WORLD_TREE -> {
                if (t >= 16 && t % 4 == 0) {
                    boolean dmg = t % 12 == 0;
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                        double ox = c.x - target.getX();
                        double oz = c.z - target.getZ();
                        double dist = Math.sqrt(ox * ox + oz * oz);
                        if (dist > r * 0.35D && !boss(target)) {
                            Vec3 v = target.getDeltaMovement();
                            target.setDeltaMovement(v.x * 0.4D + ox / dist * 0.3D, Math.min(v.y, 0.1D), v.z * 0.4D + oz / dist * 0.3D);
                            target.hurtMarked = true;
                        } else {
                            root(ctx, target, 16);
                        }
                        if (dmg) {
                            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                            effect(ctx, target, MobEffects.POISON, 60, 1);
                        }
                    }
                }
                if (t % 20 == 0) {
                    for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, spell.getMaxTargets())) {
                        ally.heal(Math.max(1.0F, spell.getHeal()));
                    }
                }
            }
            case GIANT_METEOR -> {
                if (t < SpellZoneEntity.METEOR_FALL && t % 4 == 0) {
                    // the shadow grows: everyone under it is slowed (telegraph)
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 8, 0);
                    }
                } else if (t == SpellZoneEntity.METEOR_FALL) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.3D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 1.4F);
                        SpellDamage.impulse(target, 0.0D, 1.0D, 0.0D);
                        effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 120, 2);
                        target.setSecondsOnFire(8);
                    }
                    if (spell.modifiesTerrain()) {
                        TerrainShapes.crater(ctx.level(), c, r * 0.55F, spell.getElement());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                } else if (t > SpellZoneEntity.METEOR_FALL && t % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 0.9D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.06F, z);
                        effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 40, 1);
                    }
                }
            }
            case SUPERSTORM -> {
                if (t % 4 == 0) {
                    superstorm(z, ctx, c, r, t);
                }
            }
            case THUNDER_GOD -> {
                int end = z.getLifetime() - 22;
                if (t >= 10 && t < end && t % 6 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, 4)) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 16, 0);
                        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, target.position(), 0.0F, 0.0F, -1, 0);
                    }
                } else if (t == end) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 4.0F, z);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                        effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 40, 0);
                    }
                    if (spell.modifiesTerrain()) {
                        TerrainShapes.crater(ctx.level(), c, r * 0.35F, spell.getElement());
                    }
                    SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, c, 0.0F, 0.0F, -1, 1);
                    SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                }
            }
            case TECTONIC_RIFT -> rift(z, ctx, t);
            case SONIC_CATACLYSM -> {
                for (int i = 0; i < SpellZoneEntity.SONIC_PULSES.length; i++) {
                    if (t == SpellZoneEntity.SONIC_PULSES[i]) {
                        sonicPulse(ctx, z, c, r * (0.45D + 0.18D * i), spell.getDamage(), 30, spell.getKnockback());
                    }
                }
                if (t == SpellZoneEntity.SONIC_FINAL) {
                    sonicPulse(ctx, z, c, r * 1.25D, spell.getDamage() * 2.5F, 50, spell.getKnockback() * 1.6F);
                    SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                }
            }
            default -> {
            }
        }
    }

    /** @return true if the shape was handled. */
    static boolean expire(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        switch (z.getShape()) {
            case WHIRLPOOL -> {
                geyser(ctx, z, c, r * 0.8D, spell.getDamage() * 2.0F, 1.2D);
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                return true;
            }
            case CYCLONE -> {
                Vec3 core = z.front(z.age());
                for (LivingEntity target : SpellTargeting.inSphere(ctx, core, r * 1.2D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, z);
                    SpellDamage.knockbackFrom(target, core, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.8D, 0.0D);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, core);
                return true;
            }
            case BUBBLE_PRISON -> {
                Entity anchor = z.getAnchor();
                if (anchor instanceof LivingEntity prisoner && prisoner.isAlive()) {
                    prisoner.removeEffect(ElementalBGRegistries.BUBBLED.get());
                    SpellDamage.hurt(ctx, prisoner, spell.getDamage() * 0.8F, z);
                    SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_IMPACT, prisoner.position().add(0.0D,
                            prisoner.getBbHeight() * 0.5D, 0.0D), 0.0F, 0.0F, -1, 0);
                }
                return true;
            }
            case THORN_FOREST, WORLD_TREE -> {
                float mult = z.getShape() == com.placeholder.modid.elementalbg.spell.SpellShape.WORLD_TREE ? 3.0F : 2.0F;
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * mult, z);
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.6D, 0.0D);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                return true;
            }
            case SUPERSTORM -> {
                for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.3D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 2.0F, z);
                    SpellDamage.knockbackFrom(target, c, spell.getKnockback() * 1.5F);
                    SpellDamage.impulse(target, 0.0D, 1.0D, 0.0D);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
                return true;
            }
            case MAELSTROM, ROOT_BIND, SPORE_CLOUD, UPDRAFT, THUNDER_STRIKE, SPIKE_LINE, CONE_BLAST, SURF, GIANT_METEOR,
                    THUNDER_GOD, TECTONIC_RIFT, SONIC_CATACLYSM -> {
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ behaviours

    /** Whirlpool: inward pull + spin around the center, damage near the eye. */
    private static void swirl(SpellContext ctx, SpellZoneEntity z, Vec3 c, double reach, double pull, double spin,
                              boolean damageTick, float damage, double damageRadius) {
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, reach, ctx.spell().getMaxTargets())) {
            double ox = target.getX() - c.x;
            double oz = target.getZ() - c.z;
            double dist = Math.sqrt(ox * ox + oz * oz);
            if (dist > 0.5D && !boss(target)) {
                double k = Math.min(1.0D, dist / 2.0D);
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.5D + (-ox / dist * pull + -oz / dist * spin) * k,
                        Math.min(v.y, 0.0D) - 0.02D,
                        v.z * 0.5D + (-oz / dist * pull + ox / dist * spin) * k);
                target.hurtMarked = true;
            }
            effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 10, 1);
            if (damageTick && dist <= damageRadius) {
                SpellDamage.hurt(ctx, target, damage, z);
            }
        }
    }

    private static void geyser(SpellContext ctx, SpellZoneEntity z, Vec3 c, double radius, float damage, double up) {
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, radius, ctx.spell().getMaxTargets())) {
            SpellDamage.hurt(ctx, target, damage, z);
            if (!boss(target)) {
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.3D, up, v.z * 0.3D);
                target.hurtMarked = true;
            }
        }
    }

    /** Tornado-like pull, spin and lift around a moving core. */
    private static void spin(SpellContext ctx, SpellZoneEntity z, Vec3 core, double reach, double pull, double spin,
                             double lift, double carry, boolean damageTick, float damage) {
        for (LivingEntity target : SpellTargeting.inSphere(ctx, core, reach, ctx.spell().getMaxTargets())) {
            if (boss(target)) {
                if (damageTick) {
                    SpellDamage.hurt(ctx, target, damage, z);
                }
                continue;
            }
            double ox = target.getX() - core.x;
            double oz = target.getZ() - core.z;
            double dist = Math.sqrt(ox * ox + oz * oz);
            double px = 0.0D;
            double pz = 0.0D;
            if (dist > 0.4D) {
                px = (-ox / dist) * pull + (-oz / dist) * spin;
                pz = (-oz / dist) * pull + (ox / dist) * spin;
            }
            double up = target.getY() - core.y < 5.0D ? lift : 0.0D;
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x * 0.5D + px + z.getDirX() * carry, Math.max(v.y, up),
                    v.z * 0.5D + pz + z.getDirZ() * carry);
            target.hurtMarked = true;
            target.fallDistance = 0.0F;
            if (damageTick) {
                SpellDamage.hurt(ctx, target, damage, z);
            }
        }
    }

    /** One spike per tick erupts along the line; each enemy is hit once. Every second spike leaves a stone column. */
    private static void spikeLine(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        int count = spikeCount(spell.getRange());
        if (t < 1 || t > count) {
            return;
        }
        double d = 1.5D + (t - 1) * SpellZoneEntity.SPIKE_STEP;
        Vec3 p = ground(z, z.getX() + z.getDirX() * d, z.getZ() + z.getDirZ() * d);
        double w = Math.max(1.4D, z.getRadius() * 0.45D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 0.8D, 0.0D), w + 0.8D, spell.getMaxTargets())) {
            if (!z.hitIds().add(target.getId())) {
                continue;
            }
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            if (!boss(target)) {
                target.setDeltaMovement(z.getDirX() * 0.3D, 1.0D, z.getDirZ() * 0.3D);
                target.hurtMarked = true;
            }
            effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 12, 0);
        }
        if (spell.modifiesTerrain() && t % 2 == 0 && TerrainManager.enabled()) {
            BlockState stone = Blocks.POINTED_DRIPSTONE.defaultBlockState();
            BlockState base = Blocks.DRIPSTONE_BLOCK.defaultBlockState();
            BlockPos at = BlockPos.containing(p);
            int restore = 120;
            TerrainManager.enqueue(ctx.level(), at, base, restore);
            TerrainManager.enqueue(ctx.level(), at.above(), base, restore);
            TerrainManager.enqueue(ctx.level(), at.above(2), stone, restore);
        }
    }

    public static int spikeCount(float range) {
        return Math.max(6, Math.min(22, (int) (range / SpellZoneEntity.SPIKE_STEP)));
    }

    /** Sound cone in front of the caster: math only, so it goes straight through walls. */
    private static void coneBlast(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        Vec3 o = z.position();
        double len = Math.min(30.0D, spell.getRange());
        float cos = 0.72F; // ~44 degrees half angle
        // 0.14.0: the cone follows the aim in 3D (fired up a slope or down from a ledge)
        Vec3 eye = o.add(0.0D, 1.2D, 0.0D);
        Vec3 aim = z.aim();
        for (LivingEntity target : SpellTargeting.inSphere(ctx, eye.add(aim.scale(len * 0.5D)), len * 0.6D,
                spell.getMaxTargets())) {
            Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(eye);
            double dist = to.length();
            if (dist > len || (dist > 1.5D && to.dot(aim) / dist < cos)) {
                continue;
            }
            SpellDamage.hurt(ctx, target, spell.getDamage() * (dist < len * 0.4D ? 1.3F : 1.0F), z);
            SpellDamage.knockbackFrom(target, o, spell.getKnockback() * 1.5F);
            SpellDamage.impulse(target, 0.0D, 0.35D, 0.0D);
            effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 24, 0);
        }
    }

    /** The prisoner floats inside the bubble, can't move or attack, and slowly drowns. */
    private static void bubble(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (!(anchor instanceof LivingEntity prisoner) || !prisoner.isAlive()) {
            z.discard();
            return;
        }
        if (t % 2 == 0) {
            double lift = prisoner.getY() < z.getStartY() + 1.6D ? 0.12D : 0.0D;
            prisoner.setDeltaMovement(0.0D, lift, 0.0D);
            prisoner.hurtMarked = true;
            prisoner.fallDistance = 0.0F;
        }
        if (t % 20 == 10) {
            SpellDamage.hurt(ctx, prisoner, ctx.spell().getDamage() * 0.2F, z);
            prisoner.setAirSupply(Math.max(0, prisoner.getAirSupply() - 60));
        }
    }

    /** Surf wave under the caster: enemies in front are hit once and dragged along. */
    private static void surf(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        Entity rider = z.getAnchor();
        if (rider == null || !rider.isAlive()) {
            z.discard();
            return;
        }
        Vec3 look = rider.getLookAngle();
        double l = Math.sqrt(look.x * look.x + look.z * look.z);
        double fx = l > 1.0E-3D ? look.x / l : z.getDirX();
        double fz = l > 1.0E-3D ? look.z / l : z.getDirZ();
        Vec3 front = rider.position().add(fx * 1.5D, 0.5D, fz * 1.5D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, front, Math.max(2.2D, z.getRadius()), spell.getMaxTargets())) {
            if (z.hitIds().add(target.getId())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            }
            if (!boss(target)) {
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(fx * 1.0D + v.x * 0.2D, Math.max(v.y, 0.35D), fz * 1.0D + v.z * 0.2D);
                target.hurtMarked = true;
            }
        }
    }

    /** Hurricane: global swirl + three orbiting tornadoes that lift whoever they touch. */
    private static void superstorm(SpellZoneEntity z, SpellContext ctx, Vec3 c, float r, int t) {
        Spell spell = ctx.spell();
        boolean damageTick = t % 12 == 0;
        double orbit = r * 0.5D;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.3D, spell.getMaxTargets())) {
            double ox = target.getX() - c.x;
            double oz = target.getZ() - c.z;
            double dist = Math.max(0.3D, Math.sqrt(ox * ox + oz * oz));
            double best = Double.MAX_VALUE;
            for (int k = 0; k < 3; k++) {
                float a = superstormAngle(t, k);
                double tx = c.x + Mth.cos(a) * orbit;
                double tz = c.z + Mth.sin(a) * orbit;
                double d2 = (target.getX() - tx) * (target.getX() - tx) + (target.getZ() - tz) * (target.getZ() - tz);
                best = Math.min(best, d2);
            }
            boolean inFunnel = best < (r * 0.3D) * (r * 0.3D);
            if (!boss(target)) {
                Vec3 v = target.getDeltaMovement();
                double up = inFunnel && target.getY() - c.y < 7.0D ? 0.34D : v.y;
                target.setDeltaMovement(v.x * 0.5D + (-oz / dist) * 0.22D + (-ox / dist) * 0.06D, up,
                        v.z * 0.5D + (ox / dist) * 0.22D + (-oz / dist) * 0.06D);
                target.hurtMarked = true;
                target.fallDistance = 0.0F;
            }
            if (damageTick) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * (inFunnel ? 1.0F : 0.35F), z);
            }
        }
    }

    public static float superstormAngle(float tick, int k) {
        return tick * 0.06F + k * TAU / 3.0F;
    }

    /** Rift: opens along the look over {@link SpellZoneEntity#RIFT_OPEN} ticks, trench + pillars, two aftershocks. */
    private static void rift(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        double len = riftLength(spell.getRange());
        double w = Math.max(2.0D, z.getRadius() * 0.3D);
        if (t <= SpellZoneEntity.RIFT_OPEN && t % 2 == 0) {
            double d0 = len * Math.max(0, t - 2) / SpellZoneEntity.RIFT_OPEN;
            double d1 = len * t / SpellZoneEntity.RIFT_OPEN;
            Vec3 a = z.position().add(z.getDirX() * d0, 0.5D, z.getDirZ() * d0);
            Vec3 b = z.position().add(z.getDirX() * d1, 0.5D, z.getDirZ() * d1);
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, a, b, w, spell.getMaxTargets())) {
                if (!z.hitIds().add(target.getId())) {
                    continue;
                }
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 1.0D, 0.0D);
                }
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 24, 0);
            }
            if (spell.modifiesTerrain() && TerrainManager.enabled()) {
                trench(z, ctx, d0, d1, w);
            }
        }
        if (t == 45 || t == 75) {
            Vec3 a = z.position().add(0.0D, 0.5D, 0.0D);
            Vec3 b = a.add(z.getDirX() * len, 0.0D, z.getDirZ() * len);
            for (LivingEntity target : SpellTargeting.alongSegment(ctx, a, b, w * 1.6D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.8F, z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 0.9D, 0.0D);
                }
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, z.position().add(z.getDirX() * len * 0.5D, 0.0D, z.getDirZ() * len * 0.5D));
        }
    }

    public static double riftLength(float range) {
        return Math.max(14.0D, Math.min(34.0D, range));
    }

    private static void trench(SpellZoneEntity z, SpellContext ctx, double d0, double d1, double w) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState rock = Blocks.TUFF.defaultBlockState();
        int restore = ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20;
        int half = (int) Math.min(2, Math.round(w * 0.5D));
        double sx = -z.getDirZ();
        double sz = z.getDirX();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (double d = Math.floor(d0); d < d1; d += 1.0D) {
            double x = z.getX() + z.getDirX() * d;
            double zz = z.getZ() + z.getDirZ() * d;
            int y = Mth.floor(ground(z, x, zz).y);
            for (int s = -half; s <= half; s++) {
                for (int dy = 1; dy <= 3; dy++) {
                    cursor.set(Mth.floor(x + sx * s), y - dy, Mth.floor(zz + sz * s));
                    TerrainManager.enqueue(ctx.level(), cursor, air, restore);
                }
            }
            if (((int) d) % 3 == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    int px = Mth.floor(x + sx * (half + 2) * side);
                    int pz = Mth.floor(zz + sz * (half + 2) * side);
                    int h = 2 + (((int) d) % 2) * 2;
                    for (int dy = 0; dy < h; dy++) {
                        cursor.set(px, y + dy, pz);
                        TerrainManager.enqueue(ctx.level(), cursor, rock, restore);
                    }
                }
            }
        }
    }

    private static void sonicPulse(SpellContext ctx, SpellZoneEntity z, Vec3 c, double radius, float damage, int stun,
                                   float knockback) {
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, radius, ctx.spell().getMaxTargets())) {
            SpellDamage.hurt(ctx, target, damage, z);
            SpellDamage.knockbackFrom(target, c, knockback);
            SpellDamage.impulse(target, 0.0D, 0.3D, 0.0D);
            effect(ctx, target, ElementalBGRegistries.STUNNED.get(), stun, 0);
            effect(ctx, target, MobEffects.CONFUSION, 120, 0);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Vec3 ground(SpellZoneEntity z, double x, double zz) {
        int top = z.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(zz));
        double y = Math.abs(top - z.getY()) <= 5.0D ? top : z.getY();
        return new Vec3(x, y, zz);
    }

    private static void root(SpellContext ctx, LivingEntity target, int ticks) {
        effect(ctx, target, ElementalBGRegistries.ROOTED.get(), ticks, 0);
        Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(0.0D, Math.min(v.y, 0.0D), 0.0D);
        target.hurtMarked = true;
    }

    private static boolean boss(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES);
    }

    private static void effect(SpellContext ctx, LivingEntity target, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), ctx.caster());
    }

}
