package com.placeholder.modid.elementalbg.registry;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Gravity element signature: the target is lifted off the ground, hangs weightless, then is
 * slammed back down (fall damage does the rest). Runs on both sides so a lifted player moves
 * smoothly on its own client; the server only marks velocity dirty on the few slam ticks.
 * <pre>
 *   duration > HANG + SLAM  : rise   (vy toward +0.32, damped horizontally)
 *   duration > SLAM         : hang   (vy ~ 0, slow spin of momentum)
 *   duration <= SLAM        : slam   (vy = -1.9)
 * </pre>
 * Amplifier adds rise speed (stronger spells / ultimates lift higher).
 */
public class GravityLiftEffect extends ElementalStatusEffect {
    public static final int SLAM = 4;
    public static final int HANG = 8;

    public GravityLiftEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        MobEffectInstance instance = entity.getEffect(this);
        if (instance == null) {
            return;
        }
        int left = instance.getDuration();
        Vec3 v = entity.getDeltaMovement();
        boolean server = !entity.level().isClientSide;
        if (left > HANG + SLAM) {
            double rise = 0.26D + 0.06D * Math.min(amplifier, 3);
            entity.setDeltaMovement(v.x * 0.6D, Math.max(v.y, rise), v.z * 0.6D);
            entity.fallDistance = 0.0F;
        } else if (left > SLAM) {
            entity.setDeltaMovement(v.x * 0.5D, 0.02D, v.z * 0.5D);
            entity.fallDistance = 0.0F;
        } else {
            entity.setDeltaMovement(v.x * 0.2D, -1.9D, v.z * 0.2D);
            if (server) {
                entity.hurtMarked = true;
            }
        }
        if (server && !(entity instanceof ServerPlayer) && left > SLAM && (left & 3) == 0) {
            entity.hurtMarked = true;
        }
    }
}
