package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellMechanics;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.ZoneTimings2;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import it.unimi.dsi.fastutil.ints.IntIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.List;

/**
 * 0.11.0 batch 2 zone behaviours (Lava, Ice, Nature, Plasma, Crystal, Spirit). Same rules as
 * {@link ZoneMechanics}: server only, queries every 2-10 ticks, capped target lists, block changes only
 * through the {@link TerrainManager} queue, at most one FX packet per discrete event. Timings shared with
 * the client painter live in {@link ZoneTimings2}.
 */
final class ZoneMechanics2 {
    private static final int MAX_REFLECT = 10;
    private static final float[] BOMB = new float[2];

    private ZoneMechanics2() {
    }

    static boolean handles(SpellShape shape) {
        return switch (shape) {
            case LAVA_POOL, MAGMA_GEYSERS, BLIZZARD, CHARGED_VINES, HEAL_AURA, THERMAL_BURST, PRISM_MIRROR, SOUL_CHAIN,
                    ICE_PRISON, CRYSTAL_CAGE, ICE_SLIDE, LAVA_FLOOD, ICE_AGE, VINE_WEB, PLASMA_SWEEP, CRYSTAL_CATHEDRAL,
                    SOUL_LEGION -> true;
            default -> false;
        };
    }

    /** Lifetime override at configure time, or -1 for the spell's own duration. */
    static int lifetime(SpellShape shape) {
        return switch (shape) {
            case MAGMA_GEYSERS -> ZoneTimings2.GEYSERS_LIFE;
            case THERMAL_BURST -> ZoneTimings2.BURST_LIFE;
            case ICE_AGE -> ZoneTimings2.ICE_AGE_LIFE;
            case CRYSTAL_CATHEDRAL -> ZoneTimings2.CATHEDRAL_LIFE;
            case PLASMA_SWEEP -> ZoneTimings2.SWEEP_LIFE;
            default -> -1;
        };
    }

    static void tick(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        int t = z.age();
        Vec3 c = z.position();
        float r = z.getRadius();
        switch (z.getShape()) {
            case LAVA_POOL -> {
                if (t % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 0.5D, 0.0D), r, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.3F, z);
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 20, 3);
                        effect(ctx, target, ElementalBGRegistries.SCORCH.get(), Math.max(60, spell.getStatusTicks()), 1);
                        target.setSecondsOnFire(3);
                    }
                }
            }
            case MAGMA_GEYSERS -> {
                for (int i = 0; i < ZoneTimings2.GEYSER_COUNT; i++) {
                    if (t != ZoneTimings2.GEYSER_START + i * ZoneTimings2.GEYSER_STEP) {
                        continue;
                    }
                    float d = ZoneTimings2.geyserDistance(i);
                    Vec3 p = ground(z, c.x + z.getDirX() * d, c.z + z.getDirZ() * d);
                    boolean last = i == ZoneTimings2.GEYSER_COUNT - 1;
                    float mult = last ? 1.6F : 1.0F;
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 1.0D, 0.0D), r * (last ? 1.4F : 1.0F),
                            spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * mult, z);
                        if (!boss(target)) {
                            Vec3 v = target.getDeltaMovement();
                            target.setDeltaMovement(v.x * 0.3D, 0.9D + spell.getKnockback() * 0.25D, v.z * 0.3D);
                            target.hurtMarked = true;
                        }
                        effect(ctx, target, ElementalBGRegistries.SCORCH.get(), Math.max(60, spell.getStatusTicks()), 1);
                        target.setSecondsOnFire(4);
                    }
                    if (last && spell.modifiesTerrain()) {
                        TerrainShapes.crater(ctx.level(), p, Math.min(3.0F, r * 1.2F), spell.getElement());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, p);
                }
            }
            case BLIZZARD -> {
                if (t % 8 == 0) {
                    boolean dmg = t % 16 == 0;
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                        if (dmg) {
                            SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, z);
                        }
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                        effect(ctx, target, ElementalBGRegistries.FROZEN.get(), 20, 0);
                        int frozen = Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 18);
                        target.setTicksFrozen(frozen);
                        // standing in the storm for ~3 s freezes the target solid for a moment
                        if (frozen >= target.getTicksRequiredToFreeze() && !target.hasEffect(ElementalBGRegistries.STUNNED.get())) {
                            effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 24, 0);
                        }
                    }
                }
            }
            case CHARGED_VINES -> vines(z, ctx, t, false);
            case VINE_WEB -> vines(z, ctx, t, true);
            case HEAL_AURA -> aura(z, ctx, t);
            case THERMAL_BURST -> {
                if (t < ZoneTimings2.BURST_AT && t % 4 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                        effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 8, 1);
                    }
                } else if (t == ZoneTimings2.BURST_AT) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r * 1.15D,
                            spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                        SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                        SpellDamage.impulse(target, 0.0D, 0.55D, 0.0D);
                        effect(ctx, target, ElementalBGRegistries.SCORCH.get(), Math.max(60, spell.getStatusTicks()), 1);
                        target.setSecondsOnFire(4);
                    }
                    if (spell.modifiesTerrain()) {
                        TerrainShapes.crater(ctx.level(), c, Math.min(4.0F, r * 0.6F), spell.getElement());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
                }
            }
            case PRISM_MIRROR -> mirror(z, ctx, t);
            case SOUL_CHAIN -> soulChain(z, ctx, t);
            case ICE_PRISON, CRYSTAL_CAGE -> encase(z, ctx, t);
            case ICE_SLIDE -> iceSlide(z, ctx, t);
            case LAVA_FLOOD -> lavaFlood(z, ctx, t);
            case ICE_AGE -> iceAge(z, ctx, t);
            case PLASMA_SWEEP -> sweep(z, ctx, t);
            case CRYSTAL_CATHEDRAL -> cathedral(z, ctx, t);
            case SOUL_LEGION -> legion(z, ctx, t);
            default -> {
            }
        }
    }

    /** @return true if the shape is a batch 2 shape (its expiry is handled here). */
    static boolean expire(SpellZoneEntity z, SpellContext ctx) {
        Spell spell = ctx.spell();
        switch (z.getShape()) {
            case ICE_PRISON, CRYSTAL_CAGE -> {
                Entity anchor = z.getAnchor();
                if (anchor instanceof LivingEntity prisoner && prisoner.isAlive()) {
                    prisoner.removeEffect(ElementalBGRegistries.STUNNED.get());
                    prisoner.removeEffect(ElementalBGRegistries.FROZEN.get());
                    Vec3 body = prisoner.position().add(0.0D, prisoner.getBbHeight() * 0.5D, 0.0D);
                    SpellDamage.hurt(ctx, prisoner, spell.getDamage() * 0.8F, z);
                    if (z.getShape() == SpellShape.CRYSTAL_CAGE) {
                        // the cage bursts into shards that hit up to 3 enemies around the prisoner
                        int n = 0;
                        for (LivingEntity near : SpellTargeting.inSphere(ctx, body, 5.0D, 4)) {
                            if (near == prisoner) {
                                continue;
                            }
                            SpellDamage.hurt(ctx, near, spell.getDamage() * 0.5F, z);
                            if (++n >= 3) {
                                break;
                            }
                        }
                    }
                    SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_IMPACT, body, 0.0F, 0.0F, -1, 0);
                }
                return true;
            }
            case CHARGED_VINES, VINE_WEB, CRYSTAL_CATHEDRAL, ICE_AGE -> {
                release(z);
                return true;
            }
            default -> {
                return handles(z.getShape());
            }
        }
    }

    // ------------------------------------------------------------------ behaviours

    /** Charged vines (and the ultimate web): hook enemies, drag them in, shock them over and over. */
    private static void vines(SpellZoneEntity z, SpellContext ctx, int t, boolean web) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        int hook = web ? ZoneTimings2.WEB_HOOK : ZoneTimings2.VINES_HOOK;
        int shock = web ? ZoneTimings2.WEB_SHOCK : ZoneTimings2.VINES_SHOCK;
        if (t == hook) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                z.hitIds().add(target.getId());
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, ElementalBGRegistries.ROOTED.get(), 20, 0);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
            return;
        }
        if (t < hook) {
            return;
        }
        int end = z.getLifetime() - ZoneTimings2.WEB_END_BEFORE;
        boolean finale = web && t == end;
        boolean zap = t % shock == 0;
        if (t % 4 != 0 && !finale) {
            return;
        }
        double pull = web ? 0.2D : 0.12D;
        IntIterator it = z.hitIds().iterator();
        while (it.hasNext()) {
            Entity e = ctx.level().getEntity(it.nextInt());
            if (!(e instanceof LivingEntity target) || !target.isAlive() || target.distanceToSqr(c) > r * r * 2.6D) {
                it.remove();
                continue;
            }
            if (finale) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 0.9D, 0.0D);
                }
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
                continue;
            }
            double ox = c.x - target.getX();
            double oz = c.z - target.getZ();
            double dist = Math.sqrt(ox * ox + oz * oz);
            if (dist > 1.2D && !boss(target)) {
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.5D + ox / dist * pull, v.y, v.z * 0.5D + oz / dist * pull);
                target.hurtMarked = true;
            }
            effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 10, 2);
            if (zap) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * (web ? 0.5F : 0.6F), z);
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 8, 0);
            }
        }
        if (web && t % 20 == 0) {
            for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, spell.getMaxTargets())) {
                ally.heal(Math.max(1.0F, spell.getHeal()));
            }
        }
        if (finale) {
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
        }
    }

    /** Healing aura that follows the caster: heals allies, thorns slow and nick enemies inside. */
    private static void aura(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        Vec3 c = anchor.position();
        float r = z.getRadius();
        if (t % 20 == 0) {
            for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, c, r, spell.getMaxTargets())) {
                ally.heal(Math.max(1.0F, spell.getHeal()));
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, true));
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, true));
            }
        }
        if (t % 10 == 5) {
            boolean dmg = t % 20 == 5;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 14, 1);
                if (dmg) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                }
            }
        }
    }

    /** Prism: turns hostile projectiles around (or shatters spell bolts) and fires refracted beams. */
    private static void mirror(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        ServerPlayer caster = ctx.caster();
        if (t % 2 == 0) {
            AABB box = new AABB(c, c).inflate(r, r * 0.8D + 1.0D, r).move(0.0D, r * 0.5D, 0.0D);
            List<Projectile> shots = ctx.level().getEntitiesOfClass(Projectile.class, box,
                    p -> p.isAlive() && p.getOwner() != caster && !(p.getOwner() != null && caster.isAlliedTo(p.getOwner())));
            int n = 0;
            for (Projectile p : shots) {
                Vec3 v = p.getDeltaMovement();
                Vec3 to = c.subtract(p.position());
                if (v.dot(to) > 0.0D) {
                    p.setDeltaMovement(v.scale(-1.1D));
                    p.setOwner(caster);
                    p.hasImpulse = true;
                    p.hurtMarked = true;
                }
                if (++n >= MAX_REFLECT) {
                    break;
                }
            }
            List<SpellProjectileEntity> bolts = ctx.level().getEntitiesOfClass(SpellProjectileEntity.class, box,
                    b -> b.isAlive() && b.getOwnerEntity() != caster
                            && !(b.getOwnerEntity() != null && caster.isAlliedTo(b.getOwnerEntity())));
            for (int i = 0; i < Math.min(MAX_REFLECT, bolts.size()); i++) {
                bolts.get(i).discard();
            }
        }
        if (t >= 10 && t % ZoneTimings2.MIRROR_BEAM_EVERY == 0) {
            Vec3 top = c.add(0.0D, 2.2D, 0.0D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, top, 12.0D, 3)) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, MobEffects.GLOWING, 40, 0);
            }
        }
    }

    /** Soul chains from the caster to up to 3 enemies: drain health and mana every pulse. */
    private static void soulChain(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        if (t == 2) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, 3)) {
                z.hitIds().add(target.getId());
            }
            return;
        }
        if (t < ZoneTimings2.CHAIN_PULSE || t % ZoneTimings2.CHAIN_PULSE != 0) {
            return;
        }
        ServerPlayer caster = ctx.caster();
        IntIterator it = z.hitIds().iterator();
        while (it.hasNext()) {
            Entity e = ctx.level().getEntity(it.nextInt());
            if (!(e instanceof LivingEntity target) || !target.isAlive() || target.distanceToSqr(c) > (r + 4.0D) * (r + 4.0D)) {
                it.remove();
                continue;
            }
            float before = target.getHealth();
            if (SpellDamage.hurt(ctx, target, spell.getDamage(), z)) {
                caster.heal(Math.max(0.0F, before - target.getHealth()) * 0.5F);
            }
            SpellMechanics.drainMana(caster, target, 5.0F);
            effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 12, 1);
            if (!boss(target)) {
                Vec3 to = c.subtract(target.position());
                double l = Math.max(0.1D, Math.sqrt(to.x * to.x + to.z * to.z));
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.5D + to.x / l * 0.25D, v.y, v.z * 0.5D + to.z / l * 0.25D);
                target.hurtMarked = true;
            }
        }
    }

    /** Ice prison / crystal cage glued to one target: no movement, no attacks, slow damage. */
    private static void encase(SpellZoneEntity z, SpellContext ctx, int t) {
        Entity anchor = z.getAnchor();
        if (!(anchor instanceof LivingEntity prisoner) || !prisoner.isAlive()) {
            z.discard();
            return;
        }
        if (t % 2 == 0) {
            Vec3 v = prisoner.getDeltaMovement();
            prisoner.setDeltaMovement(0.0D, Math.min(v.y, 0.0D), 0.0D);
            prisoner.hurtMarked = true;
        }
        if (t % 20 == 10) {
            SpellDamage.hurt(ctx, prisoner, ctx.spell().getDamage() * 0.15F, z);
            if (z.getShape() == SpellShape.ICE_PRISON) {
                prisoner.setTicksFrozen(Math.min(prisoner.getTicksRequiredToFreeze() + 20, prisoner.getTicksFrozen() + 30));
            }
        }
    }

    /** Ice slide under the caster: lays a slippery ice road and bowls enemies over. */
    private static void iceSlide(SpellZoneEntity z, SpellContext ctx, int t) {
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
        if (t % 2 == 0) {
            Vec3 front = rider.position().add(fx * 1.4D, 0.6D, fz * 1.4D);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, front, Math.max(2.0D, z.getRadius()), spell.getMaxTargets())) {
                if (z.hitIds().add(target.getId())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                    SpellDamage.knockbackFrom(target, rider.position(), spell.getKnockback() + 0.4F);
                    SpellDamage.impulse(target, 0.0D, 0.4D, 0.0D);
                    effect(ctx, target, ElementalBGRegistries.FROZEN.get(), Math.max(40, spell.getStatusTicks()), 0);
                }
            }
            if (spell.modifiesTerrain() && TerrainManager.enabled()) {
                BlockState ice = Blocks.PACKED_ICE.defaultBlockState();
                int restore = 200;
                BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
                BlockPos feet = rider.blockPosition();
                for (int s = -1; s <= 1; s++) {
                    int bx = Mth.floor(rider.getX() - fz * s);
                    int bz = Mth.floor(rider.getZ() + fx * s);
                    for (int dy = 1; dy <= 2; dy++) {
                        cursor.set(bx, feet.getY() - dy, bz);
                        BlockState below = ctx.level().getBlockState(cursor);
                        if (below.isAir()) {
                            continue;
                        }
                        if (below.isSolidRender(ctx.level(), cursor) && !below.hasBlockEntity() && !below.is(Blocks.PACKED_ICE)) {
                            TerrainManager.enqueue(ctx.level(), cursor, ice, restore);
                        }
                        break;
                    }
                }
            }
        }
    }

    /** Lava flood: a lava sea spreads out, volcanic bombs rain in, the centre erupts at the end. */
    private static void lavaFlood(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        int life = z.getLifetime();
        int end = life - ZoneTimings2.FLOOD_END_BEFORE;
        float spread = r * Math.min(1.0F, t / (float) ZoneTimings2.FLOOD_SPREAD);
        if (t >= 6 && t < end && t % 6 == 0) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 0.5D, 0.0D), spread, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 0.4F, z);
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 14, 3);
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 60, 2);
                target.setSecondsOnFire(4);
            }
        }
        int k = ZoneTimings2.floodBombAt(t, life);
        if (k >= 0) {
            ZoneTimings2.floodBomb(k, r, BOMB);
            Vec3 p = ground(z, c.x + BOMB[0], c.z + BOMB[1]);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, p.add(0.0D, 0.8D, 0.0D), 2.8D, 8)) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 1.2F, z);
                SpellDamage.knockbackFrom(target, p, 0.8F);
                SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
            }
            if (spell.modifiesTerrain() && k % 3 == 0) {
                TerrainShapes.crater(ctx.level(), p, 1.8F, spell.getElement());
            }
        }
        if (t == end) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r * 1.2D, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 1.2D, 0.0D);
                }
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 100, 2);
            }
            if (spell.modifiesTerrain()) {
                TerrainShapes.crater(ctx.level(), c, Math.min(5.0F, r * 0.45F), spell.getElement());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
        }
    }

    /** Ice age: frost spreads, everything inside freezes solid, then the ice shatters. */
    private static void iceAge(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        if (t < ZoneTimings2.ICE_AGE_FREEZE && t % 4 == 0) {
            float ring = r * Math.max(0.15F, t / (float) ZoneTimings2.ICE_AGE_FREEZE);
            boolean dmg = t % 8 == 0;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), ring, spell.getMaxTargets())) {
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 10, 3);
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 12));
                if (dmg) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.25F, z);
                }
            }
        } else if (t == ZoneTimings2.ICE_AGE_FREEZE) {
            int hold = ZoneTimings2.ICE_AGE_SHATTER - ZoneTimings2.ICE_AGE_FREEZE + 2;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), hold, 0);
                effect(ctx, target, ElementalBGRegistries.FROZEN.get(), hold, 1);
                z.hitIds().add(target.getId());
            }
            if (spell.modifiesTerrain()) {
                freezeGround(z, ctx, c, Math.min(9.0F, r));
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
        } else if (t > ZoneTimings2.ICE_AGE_FREEZE && t < ZoneTimings2.ICE_AGE_SHATTER && t % 2 == 0) {
            hold(z, ctx);
        } else if (t == ZoneTimings2.ICE_AGE_SHATTER) {
            shatter(z, ctx, c, spell.getDamage() * 3.0F, spell.getKnockback());
        }
    }

    /** Plasma annihilator: a huge beam from the caster sweeps across the front. */
    private static void sweep(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        if (t < ZoneTimings2.SWEEP_START || t > ZoneTimings2.SWEEP_END || t % 4 != 0) {
            return;
        }
        float ang = ZoneTimings2.sweepAngle(t);
        float base = (float) Math.atan2(z.getDirZ(), z.getDirX());
        double dx = Math.cos(base + ang);
        double dz = Math.sin(base + ang);
        float len = ZoneTimings2.sweepLength(spell.getRange());
        Vec3 pivot = anchor.position().add(0.0D, 1.2D, 0.0D);
        Vec3 o = z.tilt(anchor.position().add(dx * 1.2D, 1.2D, dz * 1.2D), pivot);
        Vec3 end = z.tilt(anchor.position().add(dx * (1.2D + len), 1.2D, dz * (1.2D + len)), pivot);
        for (LivingEntity target : SpellTargeting.alongSegment(ctx, o, end, 1.8D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), z);
            SpellDamage.knockbackFrom(target, anchor.position(), 0.5F);
            effect(ctx, target, ElementalBGRegistries.SCORCH.get(), 60, 1);
            target.setSecondsOnFire(4);
        }
    }

    /** Crystal cathedral: spire rings, a crystal prison for everyone inside, then the shatter. */
    private static void cathedral(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Vec3 c = z.position();
        float r = z.getRadius();
        for (int k = 0; k < ZoneTimings2.CATHEDRAL_RINGS.length; k++) {
            if (t != ZoneTimings2.CATHEDRAL_RINGS[k]) {
                continue;
            }
            double ring = r * ZoneTimings2.cathedralRing(k);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), ring, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                if (!boss(target)) {
                    SpellDamage.impulse(target, 0.0D, 0.6D, 0.0D);
                }
            }
            if (k == ZoneTimings2.CATHEDRAL_RINGS.length - 1 && spell.modifiesTerrain()) {
                TerrainShapes.pillars(ctx.level(), c, Math.min(8.0F, r * 0.8F), spell.getElement(),
                        ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20);
            }
        }
        if (t == ZoneTimings2.CATHEDRAL_CAGE) {
            int hold = ZoneTimings2.CATHEDRAL_SHATTER - ZoneTimings2.CATHEDRAL_CAGE + 2;
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c.add(0.0D, 1.0D, 0.0D), r, spell.getMaxTargets())) {
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), hold, 0);
                z.hitIds().add(target.getId());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, c);
        } else if (t > ZoneTimings2.CATHEDRAL_CAGE && t < ZoneTimings2.CATHEDRAL_SHATTER) {
            if (t % 2 == 0) {
                hold(z, ctx);
            }
            if (t % 10 == 0) {
                for (int id : z.hitIds()) {
                    if (ctx.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.35F, z);
                    }
                }
            }
        } else if (t == ZoneTimings2.CATHEDRAL_SHATTER) {
            shatter(z, ctx, c, spell.getDamage() * 3.0F, spell.getKnockback());
        }
    }

    /** Spirit legion: wisps dive one enemy after another, then a soul burst. */
    private static void legion(SpellZoneEntity z, SpellContext ctx, int t) {
        Spell spell = ctx.spell();
        Entity anchor = z.getAnchor();
        if (anchor == null || !anchor.isAlive()) {
            z.discard();
            return;
        }
        Vec3 c = anchor.position().add(0.0D, 1.0D, 0.0D);
        float r = z.getRadius();
        int end = z.getLifetime() - ZoneTimings2.LEGION_END_BEFORE;
        if (t >= ZoneTimings2.LEGION_START && t < end && (t - ZoneTimings2.LEGION_START) % ZoneTimings2.LEGION_EVERY == 0) {
            List<LivingEntity> list = SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets());
            if (!list.isEmpty()) {
                int dive = (t - ZoneTimings2.LEGION_START) / ZoneTimings2.LEGION_EVERY;
                LivingEntity target = list.get(dive % list.size());
                SpellDamage.hurt(ctx, target, spell.getDamage(), z);
                effect(ctx, target, MobEffects.WEAKNESS, 40, 0);
            }
        } else if (t == end) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, c, r, spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 2.5F, z);
                SpellDamage.knockbackFrom(target, c, spell.getKnockback());
                SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, anchor.position());
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void hold(SpellZoneEntity z, SpellContext ctx) {
        for (int id : z.hitIds()) {
            if (ctx.level().getEntity(id) instanceof LivingEntity target && target.isAlive() && !boss(target)) {
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(0.0D, Math.min(v.y, 0.0D), 0.0D);
                target.hurtMarked = true;
            }
        }
    }

    private static void shatter(SpellZoneEntity z, SpellContext ctx, Vec3 c, float damage, float knockback) {
        for (int id : z.hitIds()) {
            if (ctx.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                target.removeEffect(ElementalBGRegistries.STUNNED.get());
                SpellDamage.hurt(ctx, target, damage, z);
                SpellDamage.knockbackFrom(target, c, knockback);
                SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
            }
        }
        z.hitIds().clear();
        SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, c);
    }

    /** Frees everyone still held when the zone ends early (owner gone, chunk unload...). */
    private static void release(SpellZoneEntity z) {
        for (int id : z.hitIds()) {
            if (z.level().getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                target.removeEffect(ElementalBGRegistries.STUNNED.get());
            }
        }
        z.hitIds().clear();
    }

    /** Ice age: the surface inside the circle turns to packed ice for a while (queued, restored). */
    private static void freezeGround(SpellZoneEntity z, SpellContext ctx, Vec3 c, float radius) {
        if (!TerrainManager.enabled()) {
            return;
        }
        BlockState ice = Blocks.PACKED_ICE.defaultBlockState();
        int restore = ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20;
        int ri = (int) radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int x = Mth.floor(c.x) + dx;
                int zz = Mth.floor(c.z) + dz;
                int top = ctx.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zz) - 1;
                if (Math.abs(top - c.y) > 4.0D) {
                    continue;
                }
                cursor.set(x, top, zz);
                BlockState s = ctx.level().getBlockState(cursor);
                if (s.isSolidRender(ctx.level(), cursor) && !s.hasBlockEntity()) {
                    TerrainManager.enqueue(ctx.level(), cursor, ice, restore);
                }
            }
        }
    }

    private static Vec3 ground(SpellZoneEntity z, double x, double zz) {
        int top = z.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(zz));
        double y = Math.abs(top - z.getY()) <= 5.0D ? top : z.getY();
        return new Vec3(x, y, zz);
    }

    private static boolean boss(LivingEntity target) {
        return target.getType().is(Tags.EntityTypes.BOSSES);
    }

    private static void effect(SpellContext ctx, LivingEntity target, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), ctx.caster());
    }
}
