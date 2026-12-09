package com.placeholder.modid.elementalbg.registry;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * 0.10.0 fire DoT ("Thiêu Đốt"): 1 + amplifier fire damage every 10 ticks and the target keeps
 * burning. Only runs on entities that carry it (vanilla effect tick, no extra scan).
 */
public class ScorchEffect extends MobEffect {
    public ScorchEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide || entity.fireImmune()) {
            return;
        }
        if (entity.getRemainingFireTicks() < 20) {
            entity.setSecondsOnFire(1);
        }
        int keep = entity.invulnerableTime;
        entity.invulnerableTime = 0;
        entity.hurt(entity.damageSources().onFire(), 1.0F + amplifier);
        entity.invulnerableTime = Math.min(keep, entity.invulnerableTime);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }
}
