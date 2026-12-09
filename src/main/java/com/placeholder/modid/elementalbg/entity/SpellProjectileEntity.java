package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * One server entity per cast, even for barrages: a BARRAGE / HOMING_SWARM is a single entity
 * with a wider hit volume, and the client draws {@code visualCount} virtual bullets around it.
 * Collision = block raycast + segment-vs-AABB test per tick (no physics engine).
 */
public class SpellProjectileEntity extends AbstractSpellEntity {
    private static final int HOMING_INTERVAL = 4;
    private static final double HOMING_RANGE = 16.0D;

    private final IntOpenHashSet alreadyHit = new IntOpenHashSet();
    private int visualCount = 1;
    private boolean homing;
    private float hitRadius = 0.4F;
    private float splashRadius;
    private int pierceLeft;
    private float speed = 1.6F;
    /** Ultimate dragon / phoenix: wide hitbox, flies through blocks and every target. */
    private boolean beast;
    /** 0.10.0: sound waves fly through blocks. */
    private boolean phasing;
    /** Client only: last positions (newest first, xyz packed) for the VFX trail ribbon. */
    public static final int TRAIL_MAX = 10;
    private final double[] trail = new double[TRAIL_MAX * 3];
    private int trailSize;

    public SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, Level level) {
        super(type, level);
    }

    public void configure(ServerPlayer owner, Spell spell, float damageMultiplier, Vec3 start, Vec3 direction) {
        SpellShape shape = spell.getShape();
        int lifetime = (int) Math.ceil(spell.getRange() / Math.max(0.1F, spell.getSpeed())) + 2;
        setup(owner, spell, damageMultiplier, Math.min(lifetime, 200), spell.getRadius());
        this.speed = spell.getSpeed();
        this.visualCount = shape == SpellShape.BARRAGE || shape == SpellShape.HOMING_SWARM ? spell.getCount() : 1;
        this.homing = shape == SpellShape.HOMING_SWARM;
        this.beast = shape == SpellShape.BEAST_CHARGE;
        this.phasing = spell.isPhasing();
        this.hitRadius = switch (shape) {
            case BARRAGE, BEAST_CHARGE -> Math.max(0.8F, spell.getRadius());
            case PIERCING_BOLT -> 0.45F;
            default -> 0.65F;
        };
        this.splashRadius = shape == SpellShape.ORB || shape == SpellShape.HOMING_SWARM || shape == SpellShape.BEAST_CHARGE
                ? spell.getRadius() : 0.0F;
        this.pierceLeft = switch (shape) {
            case PIERCING_BOLT -> spell.getPierce();
            case BARRAGE, BEAST_CHARGE -> spell.getMaxTargets();
            default -> 0;
        };
        // beasts are huge: start a little above eye height so wings and claws clear the ground
        setPos(start.x, start.y + (beast ? 0.8D : 0.0D), start.z);
        Vec3 dir = direction.normalize();
        if (beast && dir.y < -0.06D) {
            // beasts fly level (at most a slight dive) so their body stays above the ground instead of burrowing
            dir = new Vec3(dir.x, -0.06D, dir.z).normalize();
        }
        setDeltaMovement(dir.scale(speed));
    }

    @Override
    protected void serverTick(SpellContext ctx) {
        Vec3 pos = position();
        Vec3 velocity = getDeltaMovement();
        if (homing && tickCount % HOMING_INTERVAL == 0) {
            velocity = steer(ctx, pos, velocity);
            setDeltaMovement(velocity);
        }
        Vec3 next = pos.add(velocity);
        BlockHitResult blockHit = beast || phasing ? null : level().clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        boolean hitBlock = blockHit != null && blockHit.getType() != HitResult.Type.MISS;
        Vec3 end = hitBlock ? blockHit.getLocation() : next;

        Spell spell = ctx.spell();
        float perHit = spell.getShape() == SpellShape.BARRAGE
                ? spell.getDamage() * Math.max(1, (spell.getCount() + 1) / 2)
                : spell.getDamage();
        List<LivingEntity> targets = SpellTargeting.alongSegment(ctx, pos, end, hitRadius, spell.getMaxTargets());
        for (LivingEntity target : targets) {
            if (!alreadyHit.add(target.getId())) {
                continue;
            }
            if (SpellDamage.hurt(ctx, target, perHit, this) && spell.getHeal() > 0.0F) {
                ctx.caster().heal(spell.getHeal());
            }
            SpellDamage.knockbackFrom(target, pos, spell.getKnockback());
            if (beast) {
                SpellDamage.impulse(target, velocity.x * 0.3D, 0.5D, velocity.z * 0.3D);
            }
            if (pierceLeft-- <= 0) {
                explode(ctx, target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D));
                discard();
                return;
            }
        }
        if (hitBlock) {
            explode(ctx, end);
            discard();
            return;
        }
        setPos(next.x, next.y, next.z);
    }

    @Override
    protected void onExpire(SpellContext ctx) {
        if (beast) {
            explode(ctx, position());
        }
    }

    private Vec3 steer(SpellContext ctx, Vec3 pos, Vec3 velocity) {
        List<LivingEntity> candidates = SpellTargeting.inSphere(ctx, pos, HOMING_RANGE, 6);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        Vec3 dir = velocity.normalize();
        for (LivingEntity candidate : candidates) {
            if (alreadyHit.contains(candidate.getId())) {
                continue;
            }
            Vec3 to = candidate.getBoundingBox().getCenter().subtract(pos);
            double dist = to.lengthSqr();
            if (dist < bestDist && to.normalize().dot(dir) > 0.2D) {
                best = candidate;
                bestDist = dist;
            }
        }
        if (best == null) {
            return velocity;
        }
        Vec3 desired = best.getBoundingBox().getCenter().subtract(pos).normalize();
        return dir.lerp(desired, 0.35D).normalize().scale(speed);
    }

    private void explode(SpellContext ctx, Vec3 point) {
        Spell spell = ctx.spell();
        if (splashRadius > 0.0F) {
            for (LivingEntity target : SpellTargeting.inSphere(ctx, point, splashRadius, spell.getMaxTargets())) {
                if (alreadyHit.add(target.getId())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 0.6F, this);
                    SpellDamage.knockbackFrom(target, point, spell.getKnockback());
                }
            }
        }
        if (spell.modifiesTerrain()) {
            TerrainShapes.crater(ctx.level(), point, Math.min(4.5F, Math.max(1.8F, splashRadius * 0.8F)), spell.getElement());
        }
        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_IMPACT, point, getYRot(), getXRot(), ctx.caster().getId(), 0);
        com.placeholder.modid.elementalbg.spell.WorldReactions.onImpact(ctx, point);
    }

    public int getVisualCount() {
        return visualCount;
    }

    public boolean isBeast() {
        return beast;
    }

    /** Client trail history, newest first; {@link #getTrailSize()} entries of xyz. */
    public double[] getTrail() {
        return trail;
    }

    public int getTrailSize() {
        return trailSize;
    }

    @Override
    protected void clientTick() {
        Vec3 velocity = getDeltaMovement();
        System.arraycopy(trail, 0, trail, 3, (TRAIL_MAX - 1) * 3);
        trail[0] = getX();
        trail[1] = getY();
        trail[2] = getZ();
        if (trailSize < TRAIL_MAX) {
            trailSize++;
        }
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        Element element = getElement();
        if (element == null || !SpellVisuals.isNearViewer(getX(), getY(), getZ())) {
            return;
        }
        int trail = SpellVisuals.take(2);
        for (int i = 0; i < trail; i++) {
            double f = i * 0.5D;
            level().addParticle(SpellVisuals.dust(element, i == 0), getX() - velocity.x * f, getY() - velocity.y * f,
                    getZ() - velocity.z * f, 0.0D, 0.0D, 0.0D);
        }
        if (beast) {
            SpellVisuals.ring(level(), element, getX(), getY(), getZ(), Math.max(1.0D, getRadius() * 0.6D), 8, tickCount * 3, 0.0D);
            SpellVisuals.ring(level(), element, getX() - velocity.x, getY() + 0.6D, getZ() - velocity.z, 1.2D, 4, tickCount * 5, 0.0D);
        }
        if (visualCount > 1) {
            int ghosts = SpellVisuals.take(Math.min(visualCount, 6));
            double spread = Math.max(0.4D, getRadius());
            int step = SpellVisuals.RING_POINTS / Math.max(1, ghosts);
            for (int k = 0; k < ghosts; k++) {
                int i = (tickCount * 2 + k * step) % SpellVisuals.RING_POINTS;
                level().addParticle(SpellVisuals.dust(element, (k & 1) == 0),
                        getX() + SpellVisuals.COS[i] * spread, getY() + SpellVisuals.SIN[i] * spread * 0.5D,
                        getZ() + SpellVisuals.SIN[i] * spread, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @Override
    protected double visualRadius() {
        return beast ? getRadius() + 3.0D : Math.max(1.0D, getRadius()) + 1.0D;
    }

    @Override
    protected void writeExtraSpawnData(FriendlyByteBuf buf) {
        buf.writeByte(visualCount);
        buf.writeBoolean(homing);
        buf.writeBoolean(beast);
        Vec3 v = getDeltaMovement();
        buf.writeFloat((float) v.x);
        buf.writeFloat((float) v.y);
        buf.writeFloat((float) v.z);
    }

    @Override
    protected void readExtraSpawnData(FriendlyByteBuf buf) {
        visualCount = buf.readByte();
        homing = buf.readBoolean();
        beast = buf.readBoolean();
        setDeltaMovement(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }
}
