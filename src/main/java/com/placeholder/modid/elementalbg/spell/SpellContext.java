package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.integration.ElementalBGHooks;
import com.placeholder.modid.elementalbg.integration.IElementalBGHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Everything an archetype executor or spell entity needs for one activation (server only).
 */
public record SpellContext(ServerPlayer caster, ServerLevel level, Spell spell, float damageMultiplier,
                           IElementalBGHooks hooks) {

    public static SpellContext of(ServerPlayer caster, Spell spell) {
        IElementalBGHooks hooks = ElementalBGHooks.get();
        // 0.18.0: element mastery (level, Might perk, awakening) scales the spell's damage
        return new SpellContext(caster, caster.serverLevel(), spell,
                hooks.getDamageMultiplier(caster) * Mastery.damageFactor(caster, spell)
                        * com.placeholder.modid.elementalbg.domain.DomainSkill.casterBonus(caster), hooks);
    }

    /** Context with a damage multiplier captured at cast time (used by long-lived spell entities). */
    public static SpellContext of(ServerPlayer caster, Spell spell, float damageMultiplier) {
        return new SpellContext(caster, caster.serverLevel(), spell, damageMultiplier, ElementalBGHooks.get());
    }

    public Vec3 eye() {
        return caster.getEyePosition();
    }

    public Vec3 look() {
        return caster.getLookAngle();
    }

    public long gameTime() {
        return level.getGameTime();
    }

    public boolean canAffect(LivingEntity target) {
        return target.isAlive() && !hooks.isAllyOrProtected(caster, target);
    }

    /** Block raycast along the caster's look, returns the hit point or the point at max range. */
    public Vec3 aimPoint(double maxRange) {
        Vec3 start = eye();
        Vec3 end = start.add(look().scale(maxRange));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    /**
     * Aim point dropped onto the ground below it (max 12 blocks), for zones and ultimates. 0.16.0: the aim also
     * stops at the first creature under the crosshair (not only at blocks), so aiming at an enemy's body puts the
     * zone at that enemy instead of on the ground far behind it.
     */
    public Vec3 groundAimPoint(double maxRange) {
        Vec3 aim = aimPoint(maxRange);
        Vec3 start = eye();
        net.minecraft.world.phys.AABB sweep = caster.getBoundingBox().expandTowards(aim.subtract(start)).inflate(1.0D);
        net.minecraft.world.phys.EntityHitResult mob = net.minecraft.world.entity.projectile.ProjectileUtil
                .getEntityHitResult(level, caster, start, aim, sweep,
                        e -> e instanceof LivingEntity living && e != caster && !e.isSpectator() && canAffect(living));
        if (mob != null) {
            aim = mob.getLocation();
        }
        Vec3 below = aim.add(0.0D, -12.0D, 0.0D);
        BlockHitResult hit = level.clip(new ClipContext(aim.add(0.0D, 0.2D, 0.0D), below,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS ? aim : hit.getLocation();
    }
}
