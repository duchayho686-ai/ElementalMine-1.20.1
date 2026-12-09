package com.placeholder.modid.elementalbg.registry;

import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

/**
 * 0.12.0 status effects that act on the victim's senses.
 * <ul>
 *     <li>DAZZLED (Light): players get a white flash over the screen (client overlay, fades with the
 *     remaining time); mobs lose their target and stumble.</li>
 *     <li>DISORIENTED (Nightmare): players get their movement keys inverted (client input hook); mobs
 *     wander off in random directions and forget their target.</li>
 * </ul>
 * The server work is one cheap check every 10 ticks and only for mobs; players are handled on their own
 * client from the synced effect, so there is no extra packet.
 */
public class MindEffect extends ElementalStatusEffect {
    private final boolean disorient;

    public MindEffect(MobEffectCategory category, int color, boolean disorient) {
        super(category, color);
        this.disorient = disorient;
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide || !(entity instanceof Mob mob) || mob.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
        RandomSource random = mob.getRandom();
        double strength = disorient ? 0.35D : 0.12D;
        double ang = random.nextDouble() * Math.PI * 2.0D;
        Vec3 v = mob.getDeltaMovement();
        mob.setDeltaMovement(v.x + Math.cos(ang) * strength, v.y, v.z + Math.sin(ang) * strength);
        mob.hurtMarked = true;
        if (disorient) {
            mob.setYRot(mob.getYRot() + (random.nextFloat() - 0.5F) * 120.0F);
        }
    }
}
