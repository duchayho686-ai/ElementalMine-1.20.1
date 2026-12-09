package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * AOE_ZONE: SHOCKWAVE (instant ring around the caster, no entity), ERUPTION (delayed burst +
 * optional pillars at the aim point), METEOR_SHOWER (math-only meteors), TRAP (armed zone).
 */
public class AoeZoneArchetype implements ArchetypeExecutor {

    @Override
    public void execute(SpellContext ctx) {
        Spell spell = ctx.spell();
        if (spell.getShape() == SpellShape.SHOCKWAVE) {
            Vec3 center = ctx.caster().position();
            for (LivingEntity target : SpellTargeting.inSphere(ctx, center, spell.getRadius(), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), null);
                SpellDamage.knockbackFrom(target, center, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
            return;
        }
        Vec3 center = switch (spell.getShape()) {
            case TRAP -> ctx.groundAimPoint(Math.min(spell.getRange(), 12.0F));
            // 0.10.0: cone and spike line start at the caster's feet, the cyclone a little in front
            case CONE_BLAST, SPIKE_LINE, MAGMA_GEYSERS -> ctx.caster().position();
            case PRISM_MIRROR -> ctx.groundAimPoint(Math.min(spell.getRange(), 8.0F));
            // 0.12.0: the dragon roars from where it stands
            case DRAGON_ROAR -> ctx.caster().position();
            // 0.13.0: rift and space slash open from the caster along the look; the turret is built close by
            case VOID_RIFT, SPACE_SLASH -> ctx.caster().position();
            case TURRET -> ctx.groundAimPoint(Math.min(spell.getRange(), 6.0F));
            case CYCLONE -> {
                Vec3 look = ctx.look();
                Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
                yield ctx.caster().position().add(flat.scale(2.0D));
            }
            default -> ctx.groundAimPoint(spell.getRange());
        };
        SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        if (anchoredOnCaster(spell.getShape())) {
            // 0.11.0: aura / soul chains follow the caster (0.13.0: also null field, scythes, dome, corona, fan)
            int own = SpellZoneEntity.ownLifetime(spell.getShape());
            zone.configureAnchored(ctx.caster(), spell, ctx.damageMultiplier(), ctx.caster(), spell.getShape(),
                    own > 0 ? own : Math.max(20, spell.getDurationTicks()), spell.getRadius());
            ctx.level().addFreshEntity(zone);
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, ctx.caster().position());
            return;
        }
        zone.configure(ctx.caster(), spell, ctx.damageMultiplier(), center);
        ctx.level().addFreshEntity(zone);
        com.placeholder.modid.elementalbg.spell.WorldReactions.onImpact(ctx, center);
    }

    private static boolean anchoredOnCaster(SpellShape shape) {
        return switch (shape) {
            case HEAL_AURA, SOUL_CHAIN, HEALING_FLAME, NULL_FIELD, SCYTHE_SPIN, BOUNCE_DOME, CORONA, PURIFY, RAINBOW_FAN -> true;
            default -> false;
        };
    }
}
