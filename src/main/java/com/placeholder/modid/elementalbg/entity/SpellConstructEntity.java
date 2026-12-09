package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Temporary construct: SPHERE_SHIELD (follows the caster; absorption itself is a capability value
 * handled in the hurt event) or DECOY (stationary clone that makes nearby mobs drop the caster as
 * target and bursts when it expires).
 */
public class SpellConstructEntity extends AbstractSpellEntity {
    private static final int DECOY_INTERVAL = 20;
    private static final double DECOY_RANGE = 16.0D;
    private static final int DECOY_MAX_MOBS = 20;
    private static final int MAX_CLONES = 4;
    private static final double CLONE_SPREAD = 2.5D;
    private int cloneCount = 1;

    public SpellConstructEntity(EntityType<? extends SpellConstructEntity> type, Level level) {
        super(type, level);
    }

    public void configure(ServerPlayer owner, Spell spell, float damageMultiplier, Vec3 pos) {
        setup(owner, spell, damageMultiplier, spell.getDurationTicks(), spell.getShape() == SpellShape.SPHERE_SHIELD ? 1.6F : spell.getRadius());
        setPos(pos.x, pos.y, pos.z);
        cloneCount = spell.getShape() == SpellShape.ILLUSION_CLONES ? Math.max(1, Math.min(MAX_CLONES, spell.getCount())) : 1;
    }

    public int getCloneCount() {
        return cloneCount;
    }

    public boolean isDecoyLike() {
        return getShape() == SpellShape.DECOY || getShape() == SpellShape.ILLUSION_CLONES;
    }

    /** Position of clone {@code i}; clones are virtual (no extra entities), laid out on a ring. */
    public Vec3 clonePos(int i) {
        if (cloneCount <= 1) {
            return position();
        }
        int idx = (i * SpellVisuals.RING_POINTS / cloneCount) % SpellVisuals.RING_POINTS;
        return position().add(SpellVisuals.COS[idx] * CLONE_SPREAD, 0.0D, SpellVisuals.SIN[idx] * CLONE_SPREAD);
    }

    @Override
    protected void serverTick(SpellContext ctx) {
        ServerPlayer owner = ctx.caster();
        if (getShape() == SpellShape.SPHERE_SHIELD) {
            setPos(owner.getX(), owner.getY(), owner.getZ());
            return;
        }
        if (isDecoyLike() && tickCount % DECOY_INTERVAL == 0) {
            AABB box = getBoundingBox().inflate(DECOY_RANGE);
            List<Mob> mobs = ctx.level().getEntitiesOfClass(Mob.class, box, m -> m.getTarget() == owner);
            int n = Math.min(DECOY_MAX_MOBS, mobs.size());
            for (int i = 0; i < n; i++) {
                mobs.get(i).setTarget(null);
                Vec3 lure = clonePos(i % cloneCount);
                mobs.get(i).getNavigation().moveTo(lure.x, lure.y, lure.z, 1.0D);
            }
        }
    }

    @Override
    protected void onExpire(SpellContext ctx) {
        if (!isDecoyLike()) {
            return;
        }
        Spell spell = ctx.spell();
        float multiplier = getShape() == SpellShape.DECOY ? 2.0F : 1.0F;
        for (int c = 0; c < cloneCount; c++) {
            Vec3 center = clonePos(c);
            for (LivingEntity target : SpellTargeting.inSphere(ctx, center, spell.getRadius(), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * multiplier, this);
                SpellDamage.knockbackFrom(target, center, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
        }
    }

    @Override
    protected void clientTick() {
        if (getShape() == SpellShape.SPHERE_SHIELD) {
            Entity owner = getOwnerEntity();
            if (owner != null) {
                setPos(owner.getX(), owner.getY(), owner.getZ());
            }
        }
        Element element = getElement();
        if (element == null || tickCount % 4 != 0 || !SpellVisuals.isNearViewer(getX(), getY(), getZ())) {
            return;
        }
        double r = getShape() == SpellShape.SPHERE_SHIELD ? 1.3D : 0.6D;
        int phase = tickCount / 4;
        for (int c = 0; c < cloneCount; c++) {
            Vec3 p = clonePos(c);
            SpellVisuals.ring(level(), element, p.x, p.y + 0.3D, p.z, r, 6, phase + c, 0.0D);
            SpellVisuals.ring(level(), element, p.x, p.y + 1.0D, p.z, r * 1.1D, 6, phase + 3 + c, 0.0D);
            SpellVisuals.ring(level(), element, p.x, p.y + 1.7D, p.z, r * 0.8D, 4, phase + 6 + c, 0.0D);
        }
    }

    @Override
    protected double visualRadius() {
        return cloneCount > 1 ? CLONE_SPREAD + 2.5D : 2.5D;
    }

    @Override
    protected void writeExtraSpawnData(net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeByte(cloneCount);
    }

    @Override
    protected void readExtraSpawnData(net.minecraft.network.FriendlyByteBuf buf) {
        cloneCount = Math.max(1, Math.min(MAX_CLONES, buf.readByte()));
    }
}
