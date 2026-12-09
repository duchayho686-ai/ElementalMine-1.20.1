package com.placeholder.modid.elementalbg.spell;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Math-only hit detection (AABB + segment tests). Every query is bounded by a radius and capped
 * to the closest N targets, so a huge mob crowd never costs more than one AABB lookup + a small sort.
 */
public final class SpellTargeting {
    private static final double MAX_QUERY_RADIUS = 32.0D;

    private SpellTargeting() {
    }

    public static List<LivingEntity> inSphere(SpellContext ctx, Vec3 center, double radius, int max) {
        double r = Math.min(radius, MAX_QUERY_RADIUS);
        AABB box = new AABB(center, center).inflate(r);
        List<LivingEntity> found = ctx.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!ctx.canAffect(e)) {
                return false;
            }
            double reach = r + e.getBbWidth() * 0.5D;
            return e.getBoundingBox().getCenter().distanceToSqr(center) <= reach * reach;
        });
        return closest(found, center, max);
    }

    /** Entities whose (inflated) bounding box intersects the segment start..end. */
    public static List<LivingEntity> alongSegment(SpellContext ctx, Vec3 start, Vec3 end, double width, int max) {
        double w = Math.min(width, 4.0D);
        AABB box = new AABB(start, end).inflate(w + 1.0D);
        List<LivingEntity> found = ctx.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!ctx.canAffect(e)) {
                return false;
            }
            AABB bb = e.getBoundingBox().inflate(w);
            return bb.contains(start) || bb.clip(start, end).isPresent();
        });
        return closest(found, start, max);
    }

    /** Caster, allied players and the caster's own pets in range (heals, buffs). */
    public static List<LivingEntity> alliesInSphere(SpellContext ctx, Vec3 center, double radius, int max) {
        double r = Math.min(radius, MAX_QUERY_RADIUS);
        UUID casterId = ctx.caster().getUUID();
        AABB box = new AABB(center, center).inflate(r);
        List<LivingEntity> found = ctx.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e instanceof ArmorStand || e.distanceToSqr(center) > r * r) {
                return false;
            }
            if (e == ctx.caster()) {
                return true;
            }
            if (e instanceof OwnableEntity ownable && casterId.equals(ownable.getOwnerUUID())) {
                return true;
            }
            return e instanceof Player && ctx.caster().isAlliedTo(e);
        });
        return closest(found, center, max);
    }

    private static List<LivingEntity> closest(List<LivingEntity> found, Vec3 center, int max) {
        int cap = Math.max(1, Math.min(max, Spell.MAX_TARGETS_CAP));
        if (found.size() <= cap) {
            return found;
        }
        List<LivingEntity> sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
        return new ArrayList<>(sorted.subList(0, cap));
    }
}
