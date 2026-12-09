package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Channeled beam glued to the caster's eyes. Damage pulses every {@value #PULSE_INTERVAL} ticks
 * (raycast + segment test, capped targets); only the beam length is synced, and only when it
 * changes noticeably. The client rebuilds the beam from the owner's look direction.
 */
public class SpellBeamEntity extends AbstractSpellEntity {
    private static final int PULSE_INTERVAL = 4;
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(SpellBeamEntity.class, EntityDataSerializers.FLOAT);

    public SpellBeamEntity(EntityType<? extends SpellBeamEntity> type, Level level) {
        super(type, level);
    }

    public void configure(ServerPlayer owner, Spell spell, float damageMultiplier) {
        setup(owner, spell, damageMultiplier, spell.getDurationTicks(), spell.getRadius());
        Vec3 eye = owner.getEyePosition();
        setPos(eye.x, eye.y - 0.2D, eye.z);
        entityData.set(LENGTH, spell.getRange());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(LENGTH, 0.0F);
    }

    public float getLength() {
        return entityData.get(LENGTH);
    }

    @Override
    protected void serverTick(SpellContext ctx) {
        ServerPlayer owner = ctx.caster();
        Vec3 start = owner.getEyePosition().add(0.0D, -0.2D, 0.0D);
        setPos(start.x, start.y, start.z);
        setYRot(owner.getYRot());
        setXRot(owner.getXRot());
        if (tickCount % PULSE_INTERVAL != 0) {
            return;
        }
        Spell spell = ctx.spell();
        Vec3 look = owner.getLookAngle();
        Vec3 max = start.add(look.scale(spell.getRange()));
        BlockHitResult hit = level().clip(new ClipContext(start, max, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? max : hit.getLocation();
        float length = (float) start.distanceTo(end);
        if (Math.abs(length - getLength()) > 0.25F) {
            entityData.set(LENGTH, length);
        }
        for (LivingEntity target : SpellTargeting.alongSegment(ctx, start, end, spell.getRadius() * 0.5D, spell.getMaxTargets())) {
            if (SpellDamage.hurt(ctx, target, spell.getDamage(), this)) {
                SpellDamage.impulse(target, look.x * spell.getKnockback(), 0.05D, look.z * spell.getKnockback());
            }
        }
        // 0.14.0: the beam chews into whatever it touches
        if (hit.getType() != HitResult.Type.MISS && (tickCount / PULSE_INTERVAL) % 3 == 1 && spell.modifiesTerrain()) {
            com.placeholder.modid.elementalbg.spell.terrain.SpellDestruction.beamTip(ctx.level(), spell, end);
        }
        if (tickCount == PULSE_INTERVAL && hit.getType() != HitResult.Type.MISS) {
            SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_IMPACT, end, owner.getYRot(), owner.getXRot(), owner.getId(), 0);
            com.placeholder.modid.elementalbg.spell.WorldReactions.onImpact(ctx, end);
        }
    }

    private Vec3 direction() {
        Entity owner = getOwnerEntity();
        return owner != null ? owner.getLookAngle() : Vec3.directionFromRotation(getXRot(), getYRot());
    }

    @Override
    protected void clientTick() {
        Entity owner = getOwnerEntity();
        if (owner != null) {
            Vec3 eye = owner.getEyePosition();
            setPos(eye.x, eye.y - 0.2D, eye.z);
        }
        Element element = getElement();
        if (element == null || !SpellVisuals.isNearViewer(getX(), getY(), getZ())) {
            return;
        }
        float length = getLength();
        int n = SpellVisuals.take(Math.min(10, Math.max(2, (int) (length / 1.5F))));
        if (n <= 0) {
            return;
        }
        Vec3 dir = direction();
        double step = length / n;
        double offset = (tickCount % 3) / 3.0D * step;
        for (int k = 0; k < n; k++) {
            double d = offset + k * step;
            level().addParticle(SpellVisuals.dust(element, (k & 1) == 0),
                    getX() + dir.x * d, getY() + dir.y * d, getZ() + dir.z * d, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected double visualRadius() {
        return getRadius() + 1.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        Vec3 start = position();
        Vec3 end = start.add(direction().scale(getLength()));
        return new AABB(start, end).inflate(visualRadius());
    }
}
