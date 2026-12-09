package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.world.entity.LivingEntity;

/**
 * 0.14.0: every spell hit bursts in a small explosion of the element (the client draws it from the hit
 * packet it already receives, so this adds no traffic) that also hurts other enemies close to the target.
 * Higher tiers and ultimates burst wider. A target bursts at most once every {@link #EVERY} ticks, and a
 * burst never sets off another one.
 */
public final class HitBurst {
    private static final int EVERY = 8;
    private static final float DAMAGE = 0.3F;
    private static final int MAX_TARGETS = 4;
    private static final String KEY = ElementalBG.MODID + "_burst";
    private static boolean bursting;

    private HitBurst() {
    }

    /** Burst radius for a spell (shared with the client painter). */
    public static float radius(Spell spell) {
        float base = switch (spell.getElement().getTier()) {
            case STARTER -> 1.4F;
            case BASIC -> 1.6F;
            case COMMON_FUSION -> 1.8F;
            case RARE -> 2.0F;
            case SUPERIOR -> 2.3F;
        };
        if (spell.isUltra()) {
            return base * 1.6F;
        }
        return spell.getArchetype().requiresCharge() ? base * 1.35F : base;
    }

    static void apply(SpellContext ctx, LivingEntity target, float baseDamage) {
        if (bursting || baseDamage <= 0.0F) {
            return;
        }
        long now = ctx.gameTime();
        if (target.getPersistentData().getLong(KEY) > now) {
            return;
        }
        target.getPersistentData().putLong(KEY, now + EVERY);
        float r = radius(ctx.spell());
        bursting = true;
        try {
            int n = 0;
            for (LivingEntity other : SpellTargeting.inSphere(ctx, target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                    r, MAX_TARGETS + 1)) {
                if (other == target || n >= MAX_TARGETS) {
                    continue;
                }
                n++;
                if (SpellDamage.hurt(ctx, other, baseDamage * DAMAGE, null)) {
                    SpellDamage.knockbackFrom(other, target.position(), 0.35F);
                }
            }
        } finally {
            bursting = false;
        }
    }
}
