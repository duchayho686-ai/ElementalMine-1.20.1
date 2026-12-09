package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.entity.SpellConstructEntity;
import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * SHIELD_COUNTER: SPHERE_SHIELD (absorb pool + 30% reflect, stored in the capability),
 * WALL (temporary blocks through the batched block queue; falls back to a shield when terrain
 * effects are disabled), HEAL_FIELD (zone entity), DECOY (clone construct + invisibility).
 */
public class ShieldCounterArchetype implements ArchetypeExecutor {
    private static final float SHIELD_REFLECT = 0.3F;

    @Override
    public void execute(SpellContext ctx) {
        Spell spell = ctx.spell();
        switch (spell.getShape()) {
            case WALL -> {
                if (TerrainManager.enabled()) {
                    int half = Math.max(1, Math.round(spell.getRadius()));
                    TerrainShapes.wall(ctx.level(), ctx.caster().position(), ctx.look(), 4.0D, half, 4,
                            spell.getElement(), spell.getDurationTicks());
                }
                wallEruption(ctx);
            }
            case HEAL_FIELD -> {
                SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                zone.configure(ctx.caster(), spell, ctx.damageMultiplier(), ctx.caster().position());
                ctx.level().addFreshEntity(zone);
            }
            case DECOY -> decoy(ctx);
            default -> shield(ctx);
        }
    }

    /**
     * 0.10.0: the wall bursts out of the ground: enemies standing on its line are thrown up and
     * stunned. The real blocks then stop arrows and other projectiles.
     */
    private void wallEruption(SpellContext ctx) {
        Spell spell = ctx.spell();
        net.minecraft.world.phys.Vec3 look = ctx.look();
        net.minecraft.world.phys.Vec3 flat = new net.minecraft.world.phys.Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new net.minecraft.world.phys.Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        net.minecraft.world.phys.Vec3 side = new net.minecraft.world.phys.Vec3(-flat.z, 0.0D, flat.x);
        net.minecraft.world.phys.Vec3 base = ctx.caster().position().add(flat.scale(4.0D)).add(0.0D, 0.5D, 0.0D);
        double half = Math.max(1.0D, spell.getRadius());
        for (net.minecraft.world.entity.LivingEntity target : com.placeholder.modid.elementalbg.spell.SpellTargeting
                .alongSegment(ctx, base.add(side.scale(-half)), base.add(side.scale(half)), 1.5D, spell.getMaxTargets())) {
            com.placeholder.modid.elementalbg.spell.SpellDamage.hurt(ctx, target, Math.max(4.0F, spell.getDamage()), null);
            com.placeholder.modid.elementalbg.spell.SpellDamage.impulse(target, flat.x * 0.6D, 1.0D, flat.z * 0.6D);
            target.addEffect(new MobEffectInstance(ElementalBGRegistries.STUNNED.get(), 20, 0, false, true), ctx.caster());
        }
        com.placeholder.modid.elementalbg.spell.SpellFx.send(ctx,
                com.placeholder.modid.elementalbg.network.SpellFxPacket.FX_IMPACT, base);
    }

    private void shield(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        float pool = spell.getCount() * ctx.damageMultiplier();
        ElementalProgressionCapability.get(player).ifPresent(data ->
                data.setShield(ctx.gameTime() + spell.getDurationTicks(), pool, SHIELD_REFLECT));
        SpellConstructEntity construct = new SpellConstructEntity(ElementalBGRegistries.SPELL_CONSTRUCT.get(), ctx.level());
        construct.configure(player, spell, ctx.damageMultiplier(), player.position());
        ctx.level().addFreshEntity(construct);
    }

    private void decoy(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        SpellConstructEntity decoy = new SpellConstructEntity(ElementalBGRegistries.SPELL_CONSTRUCT.get(), ctx.level());
        decoy.configure(player, spell, ctx.damageMultiplier(), player.position());
        ctx.level().addFreshEntity(decoy);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, spell.getDurationTicks(), 0, false, false));
        AABB box = player.getBoundingBox().inflate(16.0D);
        List<Mob> mobs = ctx.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == player);
        for (int i = 0; i < Math.min(20, mobs.size()); i++) {
            mobs.get(i).setTarget(null);
        }
    }

    /** True if this shape is visualised by a construct entity (used by documentation/tests). */
    public static boolean usesConstruct(SpellShape shape) {
        return shape == SpellShape.SPHERE_SHIELD || shape == SpellShape.DECOY;
    }
}
