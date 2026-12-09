package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.entity.SpellBeamEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * BEAM_RAY: LASER / WIDE_BEAM. Spawns one beam entity that follows the caster's aim for the
 * spell duration; the caster is slowed while channeling.
 */
public class BeamRayArchetype implements ArchetypeExecutor {

    @Override
    public void execute(SpellContext ctx) {
        SpellBeamEntity beam = new SpellBeamEntity(ElementalBGRegistries.SPELL_BEAM.get(), ctx.level());
        beam.configure(ctx.caster(), ctx.spell(), ctx.damageMultiplier());
        ctx.level().addFreshEntity(beam);
        int slow = ctx.spell().getShape() == SpellShape.WIDE_BEAM ? 2 : 1;
        ctx.caster().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ctx.spell().getDurationTicks(), slow, false, false));
    }
}
