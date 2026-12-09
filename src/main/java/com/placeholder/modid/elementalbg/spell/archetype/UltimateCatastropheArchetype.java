package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.entity.SpellConstructEntity;
import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.List;

/**
 * ULTIMATE_CATASTROPHE, executed after the charge finished ({@code SpellCaster.tickCharge}).
 * <ul>
 *     <li>NOVA: one massive blast + temporary crater.</li>
 *     <li>REAPER_SCYTHE: instant frontal sweep, executes weakened non-boss targets, lifesteal.</li>
 *     <li>BEAST_CHARGE: one huge projectile (dragon / phoenix) that ploughs through everything.</li>
 *     <li>ILLUSION_CLONES: one construct that plays several virtual clones.</li>
 *     <li>TIME_STOP: zone centred on the caster.</li>
 *     <li>QUAKE: zone centred on the caster; TORNADO / TIDAL_WAVE: travelling zone in front of the caster.</li>
 *     <li>TEMPEST, VORTEX, BLACK_HOLE, GRAVITY_CRUSH, HOLY_RAIN, THUNDERSTORM, SUN_FALL, VOLCANO, SUPERNOVA,
 *     ORBITAL_STRIKE, METEOR_STORM: zone at the aim point.</li>
 * </ul>
 */
public class UltimateCatastropheArchetype implements ArchetypeExecutor {
    private static final float EXECUTE_THRESHOLD = 0.15F;
    private static final double SCYTHE_CONE_DOT = 0.25D;
    /** 0.12.0: how long a phoenix caster keeps the rebirth flame (revives once on death). */
    private static final int REBIRTH_FROM_ULTIMATE = 300;
    private static final int REBIRTH_FROM_ULTRA = 600;

    private static void grantRebirth(ServerPlayer caster, int ticks) {
        caster.addEffect(new MobEffectInstance(ElementalBGRegistries.REBIRTH.get(), ticks, 0, false, true));
    }

    @Override
    public void execute(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer caster = ctx.caster();
        switch (spell.getShape()) {
            case NOVA -> {
                Vec3 center = ctx.groundAimPoint(spell.getRange());
                for (LivingEntity target : SpellTargeting.inSphere(ctx, center, spell.getRadius(), spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage(), null);
                    SpellDamage.knockbackFrom(target, center, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.4D, 0.0D);
                }
                if (spell.modifiesTerrain()) {
                    TerrainShapes.crater(ctx.level(), center, spell.getRadius() * 0.6F, spell.getElement());
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, center);
            }
            case REAPER_SCYTHE -> scythe(ctx);
            case BEAST_CHARGE -> {
                Vec3 look = ctx.look();
                SpellProjectileEntity beast = new SpellProjectileEntity(ElementalBGRegistries.SPELL_PROJECTILE.get(), ctx.level());
                beast.configure(caster, spell, ctx.damageMultiplier(), ctx.eye().add(look.scale(1.5D)), look);
                ctx.level().addFreshEntity(beast);
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, caster.position());
                if ("phoenix".equals(spell.getElement().getId())) {
                    // 0.12.0: the phoenix ultimate also leaves a rebirth flame on the caster
                    grantRebirth(caster, REBIRTH_FROM_ULTIMATE);
                }
            }
            case TIME_STOP, QUAKE, SONIC_CATACLYSM, NIGHTMARE_REALM, TIME_COLLAPSE, MIRROR_MAZE, FORTRESS -> {
                spawnZone(ctx, caster.position());
                if (spell.getShape() == SpellShape.NIGHTMARE_REALM || spell.getShape() == SpellShape.MIRROR_MAZE) {
                    caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, spell.getDurationTicks(), 0, false, false));
                    AABB box = caster.getBoundingBox().inflate(spell.getRadius());
                    List<Mob> mobs = ctx.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == caster);
                    for (int i = 0; i < Math.min(20, mobs.size()); i++) {
                        mobs.get(i).setTarget(null);
                    }
                }
            }
            case GRIM_REAPER -> {
                // 0.13.0: Death looms behind the caster and follows them
                SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                zone.configureAnchored(caster, spell, ctx.damageMultiplier(), caster, spell.getShape(),
                        com.placeholder.modid.elementalbg.spell.ZoneTimings4.REAPER_LIFE, spell.getRadius());
                ctx.level().addFreshEntity(zone);
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false));
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, caster.position());
            }
            case PHOENIX_REBIRTH, DRAGON_FORM -> {
                // 0.12.0: zones glued to the caster
                SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                boolean dragon = spell.getShape() == SpellShape.DRAGON_FORM;
                int life = dragon ? Math.max(40, spell.getDurationTicks())
                        : com.placeholder.modid.elementalbg.spell.ZoneTimings3.REBIRTH_LIFE;
                zone.configureAnchored(caster, spell, ctx.damageMultiplier(), caster, spell.getShape(), life, spell.getRadius());
                ctx.level().addFreshEntity(zone);
                if (dragon) {
                    Vec3 look = ctx.look();
                    Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                    flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
                    com.placeholder.modid.elementalbg.network.ElementalBGNetwork.sendToPlayer(caster,
                            new com.placeholder.modid.elementalbg.network.DashMotionPacket(
                                    com.placeholder.modid.elementalbg.network.DashMotionPacket.SURF,
                                    (float) flat.x, 0.0F, (float) flat.z, spell.getSpeed(), life));
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, life, 1, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, life, 0, false, false));
                    com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(caster)
                            .ifPresent(data -> data.grantNoFall(ctx.gameTime() + life + 40));
                } else {
                    grantRebirth(caster, REBIRTH_FROM_ULTRA);
                    caster.clearFire();
                    caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, caster.position());
            }
            case ILLUSION_CLONES -> {
                SpellConstructEntity clones = new SpellConstructEntity(ElementalBGRegistries.SPELL_CONSTRUCT.get(), ctx.level());
                clones.configure(caster, spell, ctx.damageMultiplier(), caster.position());
                ctx.level().addFreshEntity(clones);
                caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, spell.getDurationTicks(), 0, false, false));
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, spell.getDurationTicks(), 1, false, false));
                AABB box = caster.getBoundingBox().inflate(16.0D);
                List<Mob> mobs = ctx.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == caster);
                for (int i = 0; i < Math.min(20, mobs.size()); i++) {
                    mobs.get(i).setTarget(null);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, caster.position());
            }
            case PLASMA_SWEEP, SOUL_LEGION -> {
                // 0.11.0: zones glued to the caster (the beam / the wisps follow them)
                SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                int life = spell.getShape() == SpellShape.PLASMA_SWEEP ? com.placeholder.modid.elementalbg.spell.ZoneTimings2.SWEEP_LIFE
                        : Math.max(40, spell.getDurationTicks());
                zone.configureAnchored(caster, spell, ctx.damageMultiplier(), caster, spell.getShape(), life, spell.getRadius());
                ctx.level().addFreshEntity(zone);
                if (spell.getShape() == SpellShape.PLASMA_SWEEP) {
                    caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, life, 3, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, life, 0, false, false));
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, caster.position());
            }
            case TORNADO, TIDAL_WAVE, TECTONIC_RIFT -> {
                // the body starts a few blocks in front of the caster and travels along the look direction
                Vec3 look = ctx.look();
                Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
                spawnZone(ctx, caster.position().add(flat.scale(spell.getShape() == SpellShape.TORNADO ? 4.0D : 2.0D)));
                if (spell.getShape() == SpellShape.TECTONIC_RIFT) {
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, false, false));
                }
            }
            default -> {
                Vec3 center = ctx.groundAimPoint(spell.getRange());
                if (spell.getShape() == com.placeholder.modid.elementalbg.spell.SpellShape.GRAVITY_CRUSH && spell.modifiesTerrain()) {
                    TerrainShapes.crater(ctx.level(), center, spell.getRadius() * 0.4F, spell.getElement());
                }
                spawnZone(ctx, center);
            }
        }
    }

    private void spawnZone(SpellContext ctx, Vec3 center) {
        SpellZoneEntity zone = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
        zone.configure(ctx.caster(), ctx.spell(), ctx.damageMultiplier(), center);
        ctx.level().addFreshEntity(zone);
        SpellShape shape = ctx.spell().getShape();
        if (shape != SpellShape.SUN_FALL && shape != SpellShape.SUPERNOVA && shape != SpellShape.GIANT_METEOR
                && shape != SpellShape.NUKE && shape != SpellShape.ARTIFICIAL_SUN) {
            // falling sun / supernova keep their burst for the end (sent from the zone on expire)
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, center);
        }
    }

    /** Wide frontal arc computed with a dot-product cone; no entity is spawned. */
    private void scythe(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer caster = ctx.caster();
        Vec3 origin = caster.position();
        Vec3 look = ctx.look();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        float healed = 0.0F;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, origin, spell.getRadius(), spell.getMaxTargets())) {
            Vec3 to = target.position().subtract(origin);
            Vec3 toFlat = new Vec3(to.x, 0.0D, to.z);
            if (toFlat.lengthSqr() > 1.0D && toFlat.normalize().dot(flat) < SCYTHE_CONE_DOT) {
                continue;
            }
            float before = target.getHealth();
            boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
            float damage = spell.getDamage();
            if (!boss && before <= target.getMaxHealth() * EXECUTE_THRESHOLD) {
                damage = Math.max(damage, before * 4.0F / Math.max(0.1F, ctx.damageMultiplier()));
            }
            if (SpellDamage.hurt(ctx, target, damage, null)) {
                healed += Math.max(0.0F, before - target.getHealth());
                SpellDamage.knockbackFrom(target, origin, spell.getKnockback());
            }
        }
        if (spell.getHeal() > 0.0F && healed > 0.0F) {
            caster.heal(healed * Math.min(1.0F, spell.getHeal()));
        }
        SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, origin.add(flat.scale(2.0D)));
    }
}
