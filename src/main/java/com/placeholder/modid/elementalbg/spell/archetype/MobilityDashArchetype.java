package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.network.DashMotionPacket;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * MOBILITY_DASH: DASH (velocity burst, hits along the path), BLINK (raycast teleport to a
 * collision-free spot), LEAP (jump, slam on landing), FLIGHT (short glide). All variants grant a
 * short fall-damage immunity. Damage along a path is computed once (segment test), not per tick.
 */
public class MobilityDashArchetype implements ArchetypeExecutor {
    private static final int NO_FALL_BONUS_TICKS = 40;

    @Override
    public void execute(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        long now = ctx.gameTime();
        ElementalProgressionCapability.get(player).ifPresent(data ->
                data.grantNoFall(now + spell.getDurationTicks() + NO_FALL_BONUS_TICKS));
        // 0.14.0: movement skills are held (see MobilityChannel); rewind and swap stay instant
        if (com.placeholder.modid.elementalbg.spell.MobilityChannel.channels(spell)) {
            com.placeholder.modid.elementalbg.spell.MobilityChannel.start(ctx);
            return;
        }
        switch (spell.getShape()) {
            case BLINK -> blink(ctx);
            case LEAP -> leap(ctx);
            case FLIGHT -> flight(ctx);
            case SURF, ICE_SLIDE -> surf(ctx);
            case PHASE -> phase(ctx);
            case SHADOW_BEHIND -> shadowBehind(ctx);
            case REWIND -> rewind(ctx);
            case CLAW_POUNCE -> clawPounce(ctx);
            case VOID_GATE -> voidGate(ctx);
            case SWAP_PLACES -> swapPlaces(ctx);
            default -> dash(ctx);
        }
    }

    /** 0.10.0 dash speed per tick (the client applies it for range / speed ticks). */
    private static final float MAX_DASH_SPEED = 1.8F;

    /** Water: steerable wave ride, the wave (an anchored zone) drags enemies along. */
    private void surf(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        int ticks = Math.max(20, spell.getDurationTicks());
        ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.SURF, (float) flat.x, 0.0F,
                (float) flat.z, spell.getSpeed(), ticks));
        player.resetFallDistance();
        ElementalProgressionCapability.get(player).ifPresent(data -> data.grantNoFall(ctx.gameTime() + ticks + 40));
        SpellZoneEntity wave = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        wave.configureAnchored(player, spell, ctx.damageMultiplier(), player, spell.getShape(), ticks, spell.getRadius());
        ctx.level().addFreshEntity(wave);
    }

    /**
     * 0.11.0 spirit: phase dash. Goes straight through walls and enemies to the first free spot near the
     * end of the range, turns the caster invisible for a moment and hurts everything on the line.
     */
    private void phase(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        Vec3 flat = new Vec3(look.x, Math.max(-0.3D, Math.min(0.3D, look.y)), look.z).normalize();
        Vec3 origin = player.position();
        Vec3 target = null;
        double range = spell.getRange();
        // search from the far end back to the caster, then a little beyond (so a wall at the end is crossed)
        for (double d = range; d >= 2.0D && target == null; d -= 0.5D) {
            target = freeSpot(player, origin, origin.add(flat.scale(d)));
        }
        for (double d = range + 0.5D; d <= range + 4.0D && target == null; d += 0.5D) {
            target = freeSpot(player, origin, origin.add(flat.scale(d)));
        }
        if (target == null) {
            return;
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, origin);
        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 50, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));
        for (LivingEntity victim : SpellTargeting.alongSegment(ctx, origin.add(0.0D, 1.0D, 0.0D), target.add(0.0D, 1.0D, 0.0D),
                spell.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, victim, spell.getDamage(), null);
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, true), player);
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, target);
    }

    @javax.annotation.Nullable
    private static Vec3 freeSpot(ServerPlayer player, Vec3 origin, Vec3 candidate) {
        for (int up = 0; up <= 2; up++) {
            Vec3 c = candidate.add(0.0D, up, 0.0D);
            AABB box = player.getBoundingBox().move(c.subtract(origin));
            if (player.level().noCollision(player, box)) {
                return c;
            }
        }
        return null;
    }

    private void dash(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        Vec3 dir = new Vec3(look.x, look.y * 0.3D, look.z).normalize();
        Vec3 start = player.position();
        Vec3 end = start.add(dir.scale(spell.getRange()));
        // 0.10.0: the client drives the whole dash (one packet), so it really covers the spell range
        float speed = Math.min(MAX_DASH_SPEED, spell.getSpeed());
        int ticks = Math.max(3, (int) Math.ceil(spell.getRange() / speed));
        ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.DASH, (float) dir.x, (float) dir.y,
                (float) dir.z, speed, ticks));
        player.resetFallDistance();
        for (LivingEntity target : SpellTargeting.alongSegment(ctx, start.add(0.0D, 1.0D, 0.0D),
                end.add(0.0D, 1.0D, 0.0D), spell.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), null);
            SpellDamage.knockbackFrom(target, start, spell.getKnockback());
        }
    }

    /** Free spot for the caster's feet near the aim point (walking back toward the caster), or null. */
    @javax.annotation.Nullable
    private static Vec3 blinkTarget(SpellContext ctx, double range) {
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        Vec3 origin = player.position();
        Vec3 aim = ctx.aimPoint(range).subtract(look.scale(0.6D));
        Vec3 feet = new Vec3(aim.x, aim.y - player.getEyeHeight() + 0.1D, aim.z);
        for (int i = 0; i < 12; i++) {
            // 0.13.0: also step up (aiming at the ground at a shallow angle put the feet under the surface,
            // and walking back along the look never got out of it, so the blink silently failed)
            Vec3 candidate = freeSpot(player, origin, feet.subtract(look.scale(i * 0.5D)));
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * 0.14.0: teleports go as far as the crosshair points (a block or an enemy close by gives a short hop,
     * open sky the full distance), up to this many blocks.
     */
    public static double blinkRange(Spell spell) {
        return Math.min(80.0D, Math.max(spell.getRange() * 2.0D, spell.getRange() + 16.0D));
    }

    /** 0.14.0 held teleport: the first step is the skill's own (portals, shadow strike), the next ones blink. */
    public static void channelBlink(SpellContext ctx, boolean first) {
        switch (ctx.spell().getShape()) {
            case VOID_GATE -> {
                if (first) {
                    voidGate(ctx);
                } else {
                    blink(ctx);
                }
            }
            case SHADOW_BEHIND -> {
                if (first) {
                    shadowBehind(ctx);
                } else {
                    blink(ctx);
                }
            }
            default -> blink(ctx);
        }
    }

    /** 0.14.0: the dragon pounce ends (key released) with its three claw rakes where the dragon stands. */
    public static void pounceFinish(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        SpellZoneEntity claws = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        claws.configureAnchored(player, spell, ctx.damageMultiplier(), player, SpellShape.CLAW_POUNCE,
                com.placeholder.modid.elementalbg.spell.ZoneTimings3.CLAW_LIFE, spell.getRadius());
        ctx.level().addFreshEntity(claws);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 0, false, false));
    }

    private static void blink(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 origin = player.position();
        Vec3 target = blinkTarget(ctx, blinkRange(spell));
        if (target == null) {
            return;
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, origin);
        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        // 0.10.0: the blink leaves a damaging streak along the whole path
        for (LivingEntity victim : SpellTargeting.alongSegment(ctx, origin.add(0.0D, 1.0D, 0.0D), target.add(0.0D, 1.0D, 0.0D),
                1.2D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, victim, spell.getDamage() * 0.7F, null);
        }
        if (spell.getMechanic() == com.placeholder.modid.elementalbg.spell.SpellMechanic.CHAIN_LIGHTNING
                || "storm".equals(spell.getElement().getId())) {
            SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, target, 0.0F, 0.0F, -1, 0);
        }
        for (LivingEntity victim : SpellTargeting.inSphere(ctx, target, spell.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, victim, spell.getDamage(), null);
            SpellDamage.knockbackFrom(victim, target, spell.getKnockback());
        }
    }

    private void leap(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? Vec3.ZERO : flat.normalize().scale(spell.getSpeed() * 0.85D);
        player.setDeltaMovement(flat.x, 1.25D, flat.z);
        player.hurtMarked = true;
        player.resetFallDistance();
        ElementalProgressionCapability.get(player).ifPresent(data -> data.setPendingSlam(spell.getId()));
    }

    private void flight(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 look = ctx.look();
        player.setDeltaMovement(look.x * spell.getSpeed() * 0.6D, 0.9D, look.z * spell.getSpeed() * 0.6D);
        player.hurtMarked = true;
        player.resetFallDistance();
        // 0.10.0: steerable glide for the whole duration (client applied)
        ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.GLIDE, 0.0F, 0.0F, 0.0F,
                spell.getSpeed() * 0.5F, Math.max(10, spell.getDurationTicks() - 8)));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, spell.getDurationTicks(), 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, spell.getDurationTicks(), 1, false, false));
    }

    /** Landing slam of a LEAP, triggered from the fall event. */
    public static void slam(ServerPlayer player, String spellId) {
        Spell spell = SpellRegistry.get(spellId);
        if (spell == null || spell.getShape() != SpellShape.LEAP) {
            return;
        }
        SpellContext ctx = SpellContext.of(player, spell);
        Vec3 center = player.position();
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, spell.getRadius() + 1.5D, spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, null);
            SpellDamage.knockbackFrom(target, center, spell.getKnockback() + 0.4F);
        }
        if (spell.modifiesTerrain()) {
            com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes.crater(ctx.level(), center,
                    Math.min(3.5F, spell.getRadius() * 0.6F), spell.getElement());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
    }

    // ------------------------------------------------------------------ 0.12.0 batch 3

    /** Living enemy closest to the crosshair within {@code range} (cone of about 30 degrees), or null. */
    @javax.annotation.Nullable
    private static LivingEntity crosshairTarget(SpellContext ctx, double range) {
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        LivingEntity best = null;
        double bestDot = 0.86D;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, eye, range, 16)) {
            Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(eye);
            double len = to.length();
            if (len < 1.0E-3D) {
                continue;
            }
            double dot = to.scale(1.0D / len).dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = target;
            }
        }
        return best;
    }

    /** Nightmare: steps out of the target's own shadow right behind it, strikes and leaves it reeling. */
    private static void shadowBehind(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        LivingEntity target = crosshairTarget(ctx, blinkRange(spell));
        if (target == null) {
            blink(ctx);
            return;
        }
        Vec3 origin = player.position();
        Vec3 facing = target.getLookAngle();
        Vec3 back = new Vec3(facing.x, 0.0D, facing.z);
        if (back.lengthSqr() < 1.0E-4D) {
            back = target.position().subtract(origin).multiply(1.0D, 0.0D, 1.0D);
        }
        back = back.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : back.normalize();
        Vec3 spot = null;
        double behind = target.getBbWidth() * 0.5D + 1.2D;
        for (int i = 0; i < 6 && spot == null; i++) {
            double ang = (i % 2 == 0 ? 1 : -1) * (i / 2) * 0.6D;
            double cos = Math.cos(ang);
            double sin = Math.sin(ang);
            Vec3 dir = new Vec3(-back.x * cos + back.z * sin, 0.0D, -back.z * cos - back.x * sin);
            spot = freeSpot(player, origin, target.position().add(dir.scale(behind)));
        }
        if (spot == null) {
            blink(ctx);
            return;
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, origin);
        Vec3 to = target.position().subtract(spot);
        float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0D);
        player.teleportTo(ctx.level(), spot.x, spot.y, spot.z, yaw, 10.0F);
        player.resetFallDistance();
        SpellDamage.hurt(ctx, target, spell.getDamage() * 1.5F, null);
        target.addEffect(new MobEffectInstance(ElementalBGRegistries.STUNNED.get(), 24, 0, false, true), player);
        target.addEffect(new MobEffectInstance(ElementalBGRegistries.DISORIENTED.get(), Math.max(60, spell.getStatusTicks()), 0,
                false, true), player);
        for (LivingEntity victim : SpellTargeting.inSphere(ctx, spot, spell.getRadius(), spell.getMaxTargets())) {
            if (victim != target) {
                SpellDamage.hurt(ctx, victim, spell.getDamage() * 0.6F, null);
                victim.addEffect(new MobEffectInstance(ElementalBGRegistries.DISORIENTED.get(), 40, 0, false, true), player);
            }
        }
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, spot);
    }

    /** Time: winds the caster back about three seconds, to where they stood and the health they had. */
    private void rewind(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            int i = data.rewindSample(player.level(), ctx.gameTime(), 60);
            if (i < 0) {
                return;
            }
            Vec3 origin = player.position();
            Vec3 back = new Vec3(data.historyX(i), data.historyY(i), data.historyZ(i));
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, origin);
            // the place left behind collapses on whoever stands there
            for (LivingEntity victim : SpellTargeting.inSphere(ctx, origin.add(0.0D, 1.0D, 0.0D), spell.getRadius(),
                    spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, victim, spell.getDamage(), null);
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true), player);
            }
            if (back.distanceToSqr(origin) > 0.25D
                    && player.level().noCollision(player, player.getBoundingBox().move(back.subtract(origin)))) {
                player.teleportTo(back.x, back.y, back.z);
            }
            float hp = data.historyHp(i);
            if (hp > player.getHealth()) {
                player.setHealth(Math.min(player.getMaxHealth(), hp));
            }
            player.clearFire();
            player.resetFallDistance();
            data.clearHistory();
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, player.position());
        });
    }

    /** Dragon: pounces onto the enemy under the crosshair, then rakes it with three claw slashes. */
    private static void clawPounce(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        LivingEntity target = crosshairTarget(ctx, spell.getRange());
        Vec3 start = player.position();
        Vec3 dir;
        double dist;
        if (target != null) {
            Vec3 to = target.position().subtract(start);
            // stop just in front of the target; the dash keeps ~2 blocks of momentum after its last tick
            dist = Math.max(0.0D, to.length() - target.getBbWidth() * 0.5D - 3.4D);
            dir = to.lengthSqr() < 1.0E-4D ? ctx.look() : to.normalize();
        } else {
            Vec3 look = ctx.look();
            dir = new Vec3(look.x, look.y * 0.3D, look.z).normalize();
            dist = spell.getRange() * 0.6D;
        }
        float speed = Math.min(MAX_DASH_SPEED, spell.getSpeed());
        int ticks = Math.max(1, (int) Math.round(dist / speed));
        if (dist > 0.5D) {
            ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.DASH, (float) dir.x,
                    (float) Math.max(-0.3D, Math.min(0.5D, dir.y)), (float) dir.z, speed, ticks));
        }
        player.resetFallDistance();
        SpellZoneEntity claws = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        claws.configureAnchored(player, spell, ctx.damageMultiplier(), player, SpellShape.CLAW_POUNCE,
                com.placeholder.modid.elementalbg.spell.ZoneTimings3.CLAW_LIFE + ticks, spell.getRadius());
        ctx.level().addFreshEntity(claws);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 0, false, false));
    }

    // ------------------------------------------------------------------ 0.13.0 batch 4

    /**
     * Void: blinks to the aim point and leaves two linked portals (where the caster stood and where they
     * arrived). For a while the caster and allies stepping into one come out of the other.
     */
    private static void voidGate(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 origin = player.position();
        Vec3 target = blinkTarget(ctx, blinkRange(spell));
        if (target == null) {
            return;
        }
        Vec3 look = ctx.look();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, origin);
        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        // the caster just came through: no instant trip back
        player.getPersistentData().putLong("elementalbg_gate", ctx.gameTime() + 40);
        SpellZoneEntity entry = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        entry.configure(player, spell, ctx.damageMultiplier(), origin.add(flat));
        SpellZoneEntity exit = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        exit.configure(player, spell, ctx.damageMultiplier(), target.subtract(flat.scale(2.0D)));
        ctx.level().addFreshEntity(entry);
        ctx.level().addFreshEntity(exit);
        SpellZoneEntity.link(entry, exit);
        for (LivingEntity victim : SpellTargeting.inSphere(ctx, target.add(0.0D, 1.0D, 0.0D), spell.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, victim, spell.getDamage(), null);
            SpellDamage.knockbackFrom(victim, target, spell.getKnockback());
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, target);
    }

    /** Illusion: trades places with the enemy under the crosshair, which is left confused and blind. */
    private void swapPlaces(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        LivingEntity target = crosshairTarget(ctx, spell.getRange());
        if (target == null || target.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)) {
            blink(ctx);
            return;
        }
        Vec3 mine = player.position();
        Vec3 theirs = target.position();
        float yaw = player.getYRot() + 180.0F;
        player.teleportTo(ctx.level(), theirs.x, theirs.y, theirs.z, yaw, player.getXRot());
        player.resetFallDistance();
        if (target instanceof ServerPlayer other) {
            other.teleportTo(ctx.level(), mine.x, mine.y, mine.z, other.getYRot(), other.getXRot());
        } else {
            target.teleportTo(mine.x, mine.y, mine.z);
            if (target instanceof net.minecraft.world.entity.Mob mob) {
                mob.setTarget(null);
            }
        }
        target.resetFallDistance();
        SpellDamage.hurt(ctx, target, spell.getDamage(), null);
        target.addEffect(new MobEffectInstance(ElementalBGRegistries.DISORIENTED.get(), Math.max(60, spell.getStatusTicks()), 0,
                false, true), player);
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, true), player);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, mine);
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, theirs);
    }
}
