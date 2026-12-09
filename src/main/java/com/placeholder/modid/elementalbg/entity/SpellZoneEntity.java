package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.SpellTargeting;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainShapes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Area effect: ERUPTION, METEOR_SHOWER, TRAP, HEAL_FIELD, TEMPEST, VORTEX and the ultimate fields
 * (TORNADO and TIDAL_WAVE travel along a deterministic path, see {@link #front(float)}).
 * Meteors are pure math: server and client derive the same impact points from the entity id and
 * tick, so a whole meteor shower costs zero extra entities and zero extra packets.
 */
public class SpellZoneEntity extends AbstractSpellEntity {
    public static final int ERUPTION_DELAY = 10;
    private static final int METEOR_INTERVAL = 6;
    private static final int METEOR_START = 10;
    /** Tornado / tidal wave speed in blocks per tick, and how long the wave keeps rolling. */
    public static final double TORNADO_SPEED = 0.2D;
    public static final double WAVE_SPEED = 0.45D;
    public static final int WAVE_TRAVEL = 56;
    public static final int ORBITAL_LOCK = 24;
    public static final int STORM_INTERVAL = 8;
    /** 0.10.0 batch 1 timings (shared with the client painter). */
    public static final double CYCLONE_SPEED = 0.32D;
    public static final int UPDRAFT_SLAM = 18;
    public static final int[] THUNDER_STRIKES = {6, 13, 20};
    public static final double SPIKE_STEP = 1.6D;
    public static final int METEOR_FALL = 40;
    public static final int RIFT_OPEN = 20;
    public static final int[] SONIC_PULSES = {10, 28, 46, 64};
    public static final int SONIC_FINAL = 88;
    private float dirX;
    private float dirZ = 1.0F;
    /** 0.14.0: aim pitch (radians, up positive) for the aimed shapes in {@link #tilts}. */
    private float pitch;
    /** Network id of the entity this zone sticks to (bubble: the prisoner, surf: the caster), -1 = none. */
    private int anchorId = -1;
    private double startY;
    private final it.unimi.dsi.fastutil.ints.IntOpenHashSet hitIds = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
    /** 0.13.0: small synced state (e.g. which mines of a minefield went off); changes only on events. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> STATE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(SpellZoneEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.INT);
    /** 0.13.0: server-only id of a linked zone (the other end of a void gate). */
    private int linkId = -1;

    public SpellZoneEntity(EntityType<? extends SpellZoneEntity> type, Level level) {
        super(type, level);
    }

    public void configure(ServerPlayer owner, Spell spell, float damageMultiplier, Vec3 center) {
        int lifetime = switch (spell.getShape()) {
            case ERUPTION -> ERUPTION_DELAY + 2;
            case CONE_BLAST -> 14;
            case UPDRAFT -> UPDRAFT_SLAM + 10;
            case THUNDER_STRIKE -> 30;
            case SPIKE_LINE -> 36;
            case GIANT_METEOR -> Math.max(METEOR_FALL + 40, spell.getDurationTicks());
            case SONIC_CATACLYSM -> SONIC_FINAL + 14;
            default -> {
                int own = ZoneMechanics2.lifetime(spell.getShape());
                if (own <= 0) {
                    own = ZoneMechanics3.lifetime(spell.getShape());
                }
                if (own <= 0) {
                    own = ZoneMechanics4.lifetime(spell.getShape());
                }
                yield own > 0 ? own : spell.getDurationTicks();
            }
        };
        setup(owner, spell, damageMultiplier, lifetime, spell.getRadius());
        setPos(center.x, center.y, center.z);
        Vec3 look = owner.getLookAngle();
        double l = Math.sqrt(look.x * look.x + look.z * look.z);
        if (l > 1.0E-4D) {
            dirX = (float) (look.x / l);
            dirZ = (float) (look.z / l);
        }
        pitch = aimPitch(look);
    }

    private static float aimPitch(Vec3 look) {
        return (float) Math.max(-1.05D, Math.min(1.05D, Math.asin(Math.max(-1.0D, Math.min(1.0D, look.y)))));
    }

    /** 0.14.0: aimed shapes follow the caster's pitch, so they can be fired up a slope or down from a ledge. */
    public static boolean tilts(SpellShape shape) {
        return switch (shape) {
            case CONE_BLAST, RAINBOW_FAN, VOID_RIFT, SPACE_SLASH, PLASMA_SWEEP -> true;
            default -> false;
        };
    }

    public float getPitch() {
        return tilts(getShape()) ? pitch : 0.0F;
    }

    /** Unit aim vector (horizontal direction lifted by the pitch). */
    public Vec3 aim() {
        double p = getPitch();
        return new Vec3(dirX * Math.cos(p), Math.sin(p), dirZ * Math.cos(p));
    }

    /**
     * Rotates a point laid out on the horizontal plane around {@code pivot} by the aim pitch (about the axis
     * perpendicular to the facing), so horizontal layouts follow the aim.
     */
    public Vec3 tilt(Vec3 p, Vec3 pivot) {
        float a = getPitch();
        if (Math.abs(a) < 1.0E-3F) {
            return p;
        }
        double kx = -dirZ;
        double kz = dirX;
        double vx = p.x - pivot.x;
        double vy = p.y - pivot.y;
        double vz = p.z - pivot.z;
        double c = Math.cos(a);
        double s = Math.sin(a);
        double dot = kx * vx + kz * vz;
        // Rodrigues: v cos + (k x v) sin + k (k.v)(1 - cos), with k = (kx, 0, kz)
        double cx = -kz * vy;
        double cy = kz * vx - kx * vz;
        double cz = kx * vy;
        return new Vec3(pivot.x + vx * c + cx * s + kx * dot * (1.0D - c),
                pivot.y + vy * c + cy * s,
                pivot.z + vz * c + cz * s + kz * dot * (1.0D - c));
    }

    /** 0.10.0: a zone glued to an entity (bubble prison on a target, surf wave under the caster). */
    public void configureAnchored(ServerPlayer owner, Spell spell, float damageMultiplier, net.minecraft.world.entity.Entity anchor,
                                  SpellShape shape, int lifetime, float radius) {
        setup(owner, spell, damageMultiplier, lifetime, radius);
        overrideShape(shape);
        setPos(anchor.getX(), anchor.getY(), anchor.getZ());
        anchorId = anchor.getId();
        startY = anchor.getY();
        Vec3 look = owner.getLookAngle();
        double l = Math.sqrt(look.x * look.x + look.z * look.z);
        if (l > 1.0E-4D) {
            dirX = (float) (look.x / l);
            dirZ = (float) (look.z / l);
        }
        pitch = aimPitch(look);
    }

    @Override
    protected void writeExtraSpawnData(FriendlyByteBuf buf) {
        buf.writeFloat(dirX);
        buf.writeFloat(dirZ);
        buf.writeFloat(pitch);
        buf.writeVarInt(anchorId + 1);
    }

    @Override
    protected void readExtraSpawnData(FriendlyByteBuf buf) {
        dirX = buf.readFloat();
        dirZ = buf.readFloat();
        pitch = buf.readFloat();
        anchorId = buf.readVarInt() - 1;
    }

    public boolean isAnchored() {
        return anchorId >= 0;
    }

    @javax.annotation.Nullable
    public net.minecraft.world.entity.Entity getAnchor() {
        return anchorId < 0 ? null : level().getEntity(anchorId);
    }

    public float getDirX() {
        return dirX;
    }

    public float getDirZ() {
        return dirZ;
    }

    /** True for zones whose body travels (tornado, tidal wave). */
    public boolean isMoving() {
        return getShape() == SpellShape.TORNADO || getShape() == SpellShape.TIDAL_WAVE || getShape() == SpellShape.CYCLONE;
    }

    /** How far the tidal wave rolls (0.10.0: scales with the longer lifetime). */
    public int waveTravel() {
        return Math.max(WAVE_TRAVEL, getLifetime() - 8);
    }

    /**
     * Where a moving zone's body is at {@code tick} (deterministic, same on both sides; the entity
     * itself stays at its origin, so nothing is synced while it travels). Y follows the ground
     * within a few blocks of the origin.
     */
    public Vec3 front(float tick) {
        double d = switch (getShape()) {
            case TORNADO -> TORNADO_SPEED * tick;
            case CYCLONE -> CYCLONE_SPEED * tick;
            case TIDAL_WAVE -> WAVE_SPEED * Math.min(tick, waveTravel());
            default -> 0.0D;
        };
        double x = getX() + dirX * d;
        double z = getZ() + dirZ * d;
        double y = getY();
        if (d > 0.0D) {
            int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(top - getY()) <= 5.0D) {
                y = top;
            }
        }
        return new Vec3(x, y, z);
    }

    @Override
    protected void serverTick(SpellContext ctx) {
        Spell spell = ctx.spell();
        Vec3 center = position();
        switch (getShape()) {
            case ERUPTION -> {
                if (tickCount == ERUPTION_DELAY) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        SpellDamage.impulse(target, 0.0D, 0.6D + spell.getKnockback() * 0.4D, 0.0D);
                    }
                    if (spell.modifiesTerrain()) {
                        TerrainShapes.pillars(ctx.level(), center, getRadius(), spell.getElement(), 120);
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
                }
            }
            case METEOR_SHOWER, METEOR_STORM -> {
                if (tickCount >= METEOR_START && (tickCount - METEOR_START) % METEOR_INTERVAL == 0) {
                    Vec3 point = meteorPoint(tickCount);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, point, 2.6D, 8)) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, this);
                        SpellDamage.knockbackFrom(target, point, spell.getKnockback());
                    }
                    // 0.10.0: every third meteor leaves a small crater
                    if (spell.modifiesTerrain() && (tickCount - METEOR_START) % (METEOR_INTERVAL * 3) == 0) {
                        TerrainShapes.crater(ctx.level(), point, 1.8F, spell.getElement());
                    }
                }
            }
            case TRAP -> {
                if (tickCount % 4 == 0 && !SpellTargeting.inSphere(ctx, center, getRadius() * 0.6D, 1).isEmpty()) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        target.addEffect(new MobEffectInstance(ElementalBGRegistries.ROOTED.get(), 40, 0), ctx.caster());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
                    discard();
                }
            }
            case HEAL_FIELD -> {
                if (tickCount % 20 == 0) {
                    for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        ally.heal(spell.getHeal());
                    }
                }
            }
            case TEMPEST -> {
                if (tickCount % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        SpellDamage.knockbackFrom(target, center, spell.getKnockback() * 0.3F);
                    }
                }
            }
            case VORTEX -> {
                if (tickCount % 4 == 0) {
                    List<LivingEntity> targets = SpellTargeting.inSphere(ctx, center, getRadius() * 1.5D, spell.getMaxTargets());
                    boolean damageTick = tickCount % 12 == 0;
                    for (LivingEntity target : targets) {
                        Vec3 pull = center.subtract(target.position());
                        double dist = pull.length();
                        if (dist > 0.6D) {
                            Vec3 v = pull.scale(0.35D / dist);
                            SpellDamage.impulse(target, v.x, 0.06D, v.z);
                        }
                        if (damageTick && dist <= getRadius() * 0.7D) {
                            SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        }
                    }
                }
            }
            case TIME_STOP -> {
                if (tickCount % 4 == 0) {
                    timeStopTick(ctx, center);
                }
            }
            case BLACK_HOLE -> {
                if (tickCount % 4 == 0) {
                    blackHoleTick(ctx, center);
                }
            }
            case GRAVITY_CRUSH -> {
                if (tickCount % 4 == 0) {
                    boolean damageTick = tickCount % 20 == 0;
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        Vec3 v = target.getDeltaMovement();
                        target.setDeltaMovement(v.x * 0.2D, Math.min(v.y, -1.2D), v.z * 0.2D);
                        target.hurtMarked = true;
                        target.addEffect(new MobEffectInstance(ElementalBGRegistries.ROOTED.get(), 8, 0, false, false), ctx.caster());
                        if (damageTick) {
                            SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        }
                    }
                }
            }
            case HOLY_RAIN -> {
                if (tickCount >= METEOR_START && (tickCount - METEOR_START) % METEOR_INTERVAL == 0) {
                    Vec3 point = meteorPoint(tickCount);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, point, 2.5D, 8)) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                    }
                }
                if (tickCount % 20 == 0 && spell.getHeal() > 0.0F) {
                    for (LivingEntity ally : SpellTargeting.alliesInSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        ally.heal(spell.getHeal());
                    }
                }
            }
            case TORNADO -> {
                if (tickCount % 4 == 0) {
                    tornadoTick(ctx);
                }
            }
            case TIDAL_WAVE -> {
                if (tickCount % 4 == 0 && tickCount <= waveTravel() + 4) {
                    waveTick(ctx);
                }
            }
            case WHIRLPOOL, MAELSTROM, CYCLONE, ROOT_BIND, SPORE_CLOUD, UPDRAFT, THUNDER_STRIKE, SPIKE_LINE, CONE_BLAST,
                    BUBBLE_PRISON, SURF, THORN_FOREST, WORLD_TREE, GIANT_METEOR, SUPERSTORM, THUNDER_GOD, TECTONIC_RIFT,
                    SONIC_CATACLYSM -> ZoneMechanics.tick(this, ctx);
            case LAVA_POOL, MAGMA_GEYSERS, BLIZZARD, CHARGED_VINES, HEAL_AURA, THERMAL_BURST, PRISM_MIRROR, SOUL_CHAIN,
                    ICE_PRISON, CRYSTAL_CAGE, ICE_SLIDE, LAVA_FLOOD, ICE_AGE, VINE_WEB, PLASMA_SWEEP, CRYSTAL_CATHEDRAL,
                    SOUL_LEGION -> ZoneMechanics2.tick(this, ctx);
            case GRAVITY_WELL, GRAVITY_PRESS, FLASH_BURST, DARK_FOG, SHADOW_PIT, PHANTOM_AMBUSH, SLOW_FIELD, HEALING_FLAME,
                    DRAGON_ROAR, CLAW_POUNCE, GRAVITY_METEOR, SKY_LANCES, ABYSS, NIGHTMARE_REALM, TIME_COLLAPSE,
                    PHOENIX_REBIRTH, DRAGON_FORM -> ZoneMechanics3.tick(this, ctx);
            case NULL_FIELD, VOID_RIFT, RAINBOW_FAN, SPACE_SLASH, DEATH_MARK, SCYTHE_SPIN, CHAOS_FIELD, AURORA_RIBBON,
                    TIMED_BOMB, MINEFIELD, GOO_POOL, PURIFY, BOUNCE_DOME, MISSILE_SALVO, TURRET, CORONA, VOID_GATE,
                    VOID_ERASURE, SPECTRUM_CASCADE, SINGULARITY, GRIM_REAPER, CHAOS_RAIN, AURORA_CURTAIN, NUKE,
                    MIRROR_MAZE, ACID_DELUGE, HEAVEN_PILLAR, GIANT_SLIME, ORBITAL_ARRAY, FORTRESS,
                    ARTIFICIAL_SUN -> ZoneMechanics4.tick(this, ctx);
            case THUNDERSTORM -> {
                if (tickCount >= 6 && tickCount % STORM_INTERVAL == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), 3)) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2, false, false), ctx.caster());
                        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_STRIKE, target.position(), 0.0F, 0.0F, -1, 0);
                    }
                }
            }
            case SUN_FALL -> {
                if (tickCount % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.1F, this);
                        target.setSecondsOnFire(3);
                    }
                }
            }
            case VOLCANO -> {
                if (tickCount >= METEOR_START && (tickCount - METEOR_START) % METEOR_INTERVAL == 0) {
                    Vec3 point = meteorPoint(tickCount);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, point, 2.6D, 8)) {
                        SpellDamage.hurt(ctx, target, spell.getDamage(), this);
                        SpellDamage.knockbackFrom(target, point, spell.getKnockback());
                        target.setSecondsOnFire(4);
                    }
                }
                if (tickCount % 10 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius() * 0.35D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.5F, this);
                        SpellDamage.impulse(target, 0.0D, 0.5D, 0.0D);
                        target.setSecondsOnFire(4);
                    }
                }
            }
            case QUAKE -> {
                // three growing pulses (client draws them at ticks 0 / 12 / 24 and they spread over 12 ticks)
                int pulse = tickCount == 6 ? 0 : tickCount == 18 ? 1 : tickCount == 30 ? 2 : -1;
                if (pulse >= 0) {
                    quakePulse(ctx, center, pulse);
                }
            }
            case SUPERNOVA -> {
                if (tickCount % 4 == 0) {
                    Vec3 core = center.add(0.0D, 4.0D, 0.0D);
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius() * 1.6D, spell.getMaxTargets())) {
                        Vec3 pull = core.subtract(target.position());
                        double dist = pull.length();
                        if (dist > 1.0D) {
                            Vec3 v = pull.scale(0.3D / dist);
                            SpellDamage.impulse(target, v.x, v.y * 0.3D + 0.03D, v.z);
                        }
                    }
                }
            }
            case ORBITAL_STRIKE -> {
                if (tickCount < ORBITAL_LOCK) {
                    if (tickCount % 4 == 0) {
                        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 3, false, false), ctx.caster());
                        }
                    }
                } else if (tickCount == ORBITAL_LOCK) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.7F, this);
                        SpellDamage.knockbackFrom(target, center, spell.getKnockback());
                        SpellDamage.impulse(target, 0.0D, 0.6D, 0.0D);
                    }
                    if (spell.modifiesTerrain()) {
                        TerrainShapes.crater(ctx.level(), center, getRadius() * 0.4F, spell.getElement());
                    }
                    SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, center);
                } else if ((tickCount - ORBITAL_LOCK) % 6 == 0) {
                    for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius() * 0.6D, spell.getMaxTargets())) {
                        SpellDamage.hurt(ctx, target, spell.getDamage() * 0.12F, this);
                    }
                }
            }
            default -> {
            }
        }
    }

    private void tornadoTick(SpellContext ctx) {
        Spell spell = ctx.spell();
        Vec3 core = front(tickCount);
        boolean damageTick = tickCount % 12 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, core, getRadius() * 1.3D, spell.getMaxTargets())) {
            double ox = target.getX() - core.x;
            double oz = target.getZ() - core.z;
            double dist = Math.sqrt(ox * ox + oz * oz);
            double px = 0.0D;
            double pz = 0.0D;
            if (dist > 0.4D) {
                // pull toward the axis + spin around it
                px = (-ox / dist) * 0.28D + (-oz / dist) * 0.3D;
                pz = (-oz / dist) * 0.28D + (ox / dist) * 0.3D;
            }
            double lift = target.getY() - core.y < 6.0D ? 0.22D : 0.0D;
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(v.x * 0.5D + px + dirX * TORNADO_SPEED, Math.max(v.y, lift), v.z * 0.5D + pz + dirZ * TORNADO_SPEED);
            target.hurtMarked = true;
            target.fallDistance = 0.0F;
            if (damageTick) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), this);
            }
        }
    }

    private void waveTick(SpellContext ctx) {
        Spell spell = ctx.spell();
        Vec3 crest = front(tickCount);
        double half = getRadius() * 1.2D;
        boolean damageTick = tickCount % 12 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, crest, half + 3.0D, spell.getMaxTargets())) {
            double ox = target.getX() - crest.x;
            double oz = target.getZ() - crest.z;
            double along = ox * dirX + oz * dirZ;
            double side = Math.abs(-ox * dirZ + oz * dirX);
            if (along < -3.0D || along > 2.5D || side > half) {
                continue;
            }
            Vec3 v = target.getDeltaMovement();
            target.setDeltaMovement(dirX * 0.75D + v.x * 0.3D, Math.max(v.y, 0.28D), dirZ * 0.75D + v.z * 0.3D);
            target.hurtMarked = true;
            if (damageTick) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), this);
            }
        }
    }

    private void quakePulse(SpellContext ctx, Vec3 center, int pulse) {
        Spell spell = ctx.spell();
        boolean sound = "sound".equals(spell.getElement().getId());
        double r = getRadius() * (0.5D + 0.25D * pulse);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, r, spell.getMaxTargets())) {
            if (!sound && !target.onGround() && target.getY() - center.y > 1.5D) {
                continue; // a quake can be jumped over
            }
            SpellDamage.hurt(ctx, target, spell.getDamage(), this);
            if (sound) {
                SpellDamage.knockbackFrom(target, center, spell.getKnockback());
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false), ctx.caster());
            } else {
                SpellDamage.impulse(target, 0.0D, 0.75D + pulse * 0.1D, 0.0D);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false), ctx.caster());
            }
        }
        if (!sound && pulse == 2 && spell.modifiesTerrain()) {
            TerrainShapes.crater(ctx.level(), center, getRadius() * 0.35F, spell.getElement());
        }
    }

    /** Freezes enemies (movement, AI path, attacks via the TIME_STOPPED effect) and nearby projectiles. */
    private void timeStopTick(SpellContext ctx, Vec3 center) {
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), ctx.spell().getMaxTargets())) {
            target.addEffect(new MobEffectInstance(ElementalBGRegistries.TIME_STOPPED.get(), 8, 0, false, false), ctx.caster());
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
        AABB box = new AABB(center, center).inflate(getRadius());
        List<Projectile> projectiles = level().getEntitiesOfClass(Projectile.class, box,
                p -> p.getOwner() != ctx.caster());
        for (int i = 0; i < Math.min(20, projectiles.size()); i++) {
            projectiles.get(i).setDeltaMovement(Vec3.ZERO);
            projectiles.get(i).hurtMarked = true;
        }
    }

    /** Strong pull of living entities and dropped items toward the core; damage near the core. */
    private void blackHoleTick(SpellContext ctx, Vec3 center) {
        Spell spell = ctx.spell();
        double reach = getRadius() * 2.0D;
        boolean damageTick = tickCount % 12 == 0;
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, reach, spell.getMaxTargets())) {
            Vec3 pull = center.subtract(target.position());
            double dist = pull.length();
            if (dist > 0.6D) {
                Vec3 v = pull.scale(0.55D / dist);
                SpellDamage.impulse(target, v.x, v.y * 0.5D + 0.04D, v.z);
            }
            if (damageTick && dist <= getRadius() * 0.5D) {
                SpellDamage.hurt(ctx, target, spell.getDamage(), this);
            }
        }
        AABB box = new AABB(center, center).inflate(reach);
        List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, box);
        for (int i = 0; i < Math.min(20, items.size()); i++) {
            ItemEntity item = items.get(i);
            Vec3 pull = center.subtract(item.position());
            double dist = pull.length();
            if (dist > 0.5D) {
                item.setDeltaMovement(item.getDeltaMovement().add(pull.scale(0.25D / dist)));
            }
        }
    }

    @Override
    protected void onExpire(SpellContext ctx) {
        // 0.14.0: ultimates end with a finale that breaks the ground according to the element's nature
        if (ctx.spell().getArchetype() == com.placeholder.modid.elementalbg.spell.SpellArchetype.ULTIMATE_CATASTROPHE
                && ctx.spell().modifiesTerrain()) {
            Vec3 center = isMoving() ? front(tickCount) : position();
            com.placeholder.modid.elementalbg.spell.terrain.SpellDestruction.finale(ctx.level(), ctx.spell(), center,
                    ctx.caster().position(), getRadius());
        }
        if (ZoneMechanics.expire(this, ctx) || ZoneMechanics2.expire(this, ctx) || ZoneMechanics3.expire(this, ctx)
                || ZoneMechanics4.expire(this, ctx)) {
            return;
        }
        switch (getShape()) {
            case TORNADO -> {
                Spell spell = ctx.spell();
                Vec3 core = front(tickCount);
                for (LivingEntity target : SpellTargeting.inSphere(ctx, core, getRadius() * 1.3D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * 2.0F, this);
                    SpellDamage.knockbackFrom(target, core, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.9D, 0.0D);
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, core);
                return;
            }
            case SUN_FALL, SUPERNOVA -> {
                Spell spell = ctx.spell();
                Vec3 center = position();
                boolean sun = getShape() == SpellShape.SUN_FALL;
                for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius() * 1.2D, spell.getMaxTargets())) {
                    SpellDamage.hurt(ctx, target, spell.getDamage() * (sun ? 0.8F : 1.0F), this);
                    SpellDamage.knockbackFrom(target, center, spell.getKnockback());
                    SpellDamage.impulse(target, 0.0D, 0.6D, 0.0D);
                    if (sun) {
                        target.setSecondsOnFire(6);
                    }
                }
                if (spell.modifiesTerrain()) {
                    TerrainShapes.crater(ctx.level(), center, getRadius() * 0.5F, spell.getElement());
                }
                SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, center);
                return;
            }
            default -> {
            }
        }
        if (getShape() == SpellShape.TIME_STOP) {
            Spell spell = ctx.spell();
            for (LivingEntity target : SpellTargeting.inSphere(ctx, position(), getRadius(), spell.getMaxTargets())) {
                target.removeEffect(ElementalBGRegistries.TIME_STOPPED.get());
                SpellDamage.hurt(ctx, target, spell.getDamage(), this);
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, position());
            return;
        }
        if (getShape() == SpellShape.VORTEX || getShape() == SpellShape.BLACK_HOLE) {
            Spell spell = ctx.spell();
            Vec3 center = position();
            for (LivingEntity target : SpellTargeting.inSphere(ctx, center, getRadius(), spell.getMaxTargets())) {
                SpellDamage.hurt(ctx, target, spell.getDamage() * 3.0F, this);
                SpellDamage.knockbackFrom(target, center, spell.getKnockback());
            }
            SpellFx.send(ctx, SpellFxPacket.FX_ULTIMATE_RELEASE, center);
        }
    }

    /** Deterministic pseudo-random meteor impact point (same result on client and server). */
    public Vec3 meteorPoint(int tick) {
        int h = getId() * 0x9E3779B1 + tick * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        int angleIndex = Math.floorMod(h, SpellVisuals.RING_POINTS);
        double dist = ((h >>> 8) & 0xFF) / 255.0D * getRadius();
        return position().add(SpellVisuals.COS[angleIndex] * dist, 0.0D, SpellVisuals.SIN[angleIndex] * dist);
    }

    @Override
    protected void clientTick() {
        Element element = getElement();
        if (element == null || !SpellVisuals.isNearViewer(getX(), getY(), getZ())) {
            return;
        }
        double r = getRadius();
        switch (getShape()) {
            case ERUPTION -> {
                if (tickCount % 3 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.1D, getZ(), r * tickCount / ERUPTION_DELAY, 8, tickCount, 0.0D);
                }
                if (tickCount == ERUPTION_DELAY) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.2D, getZ(), r * 0.5D, 12, 0, 0.35D);
                }
            }
            case METEOR_SHOWER, METEOR_STORM -> {
                if (tickCount >= METEOR_START - 4 && (tickCount - METEOR_START + 4) % METEOR_INTERVAL == 0) {
                    Vec3 p = meteorPoint(tickCount + 4);
                    int n = SpellVisuals.take(5);
                    for (int k = 0; k < n; k++) {
                        level().addParticle(SpellVisuals.dust(element, k == 0), p.x, p.y + 10.0D - k * 1.5D, p.z, 0.0D, -2.5D, 0.0D);
                    }
                }
                if (tickCount >= METEOR_START && (tickCount - METEOR_START) % METEOR_INTERVAL == 0) {
                    Vec3 p = meteorPoint(tickCount);
                    SpellVisuals.ring(level(), element, p.x, p.y + 0.1D, p.z, 1.5D, 8, tickCount, 0.08D);
                }
            }
            case TRAP -> {
                if (tickCount % 10 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.05D, getZ(), r * 0.6D, 6, tickCount, 0.0D);
                }
            }
            case HEAL_FIELD -> {
                if (tickCount % 4 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.1D, getZ(), r, 6, tickCount, 0.12D);
                }
            }
            case TEMPEST -> {
                if (tickCount % 2 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.5D + (tickCount % 20) * 0.15D, getZ(), r, 8, tickCount * 3, 0.0D);
                }
            }
            case VORTEX -> {
                double spiral = r * (1.0D - (tickCount % 20) / 20.0D);
                SpellVisuals.ring(level(), element, getX(), getY() + 0.8D, getZ(), Math.max(0.5D, spiral), 6, tickCount * 2, 0.0D);
            }
            case BLACK_HOLE -> {
                double spiral = r * 2.0D * (1.0D - (tickCount % 15) / 15.0D);
                SpellVisuals.ring(level(), element, getX(), getY() + 1.0D, getZ(), Math.max(0.6D, spiral), 8, tickCount * 3, 0.0D);
                SpellVisuals.ring(level(), element, getX(), getY() + 1.0D, getZ(), 0.6D, 4, tickCount * 5, 0.0D);
            }
            case TIME_STOP -> {
                if (tickCount % 5 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.1D, getZ(), r, 12, tickCount / 5, 0.0D);
                    SpellVisuals.ring(level(), element, getX(), getY() + 2.5D, getZ(), r * 0.4D, 6, tickCount / 5 + 2, 0.0D);
                }
            }
            case GRAVITY_CRUSH -> {
                if (tickCount % 3 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 3.0D - (tickCount % 12) * 0.25D, getZ(), r, 8, tickCount, -0.3D);
                }
            }
            case HOLY_RAIN -> {
                if (tickCount >= METEOR_START - 4 && (tickCount - METEOR_START + 4) % METEOR_INTERVAL == 0) {
                    Vec3 p = meteorPoint(tickCount + 4);
                    int n = SpellVisuals.take(6);
                    for (int k = 0; k < n; k++) {
                        level().addParticle(SpellVisuals.dust(element, true), p.x, p.y + 12.0D - k * 2.0D, p.z, 0.0D, -3.0D, 0.0D);
                    }
                }
                if (tickCount % 10 == 0) {
                    SpellVisuals.ring(level(), element, getX(), getY() + 0.1D, getZ(), r, 8, tickCount, 0.1D);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 0.10.0 accessors for ZoneMechanics

    int age() {
        return tickCount;
    }

    double getStartY() {
        return startY;
    }

    it.unimi.dsi.fastutil.ints.IntOpenHashSet hitIds() {
        return hitIds;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, 0);
    }

    /** 0.13.0: fixed lifetime of a batch-4 zone shape, or -1 when it uses the spell duration. */
    public static int ownLifetime(SpellShape shape) {
        return ZoneMechanics4.lifetime(shape);
    }

    /** 0.13.0: links two zones (void gate ends) both ways. */
    public static void link(SpellZoneEntity a, SpellZoneEntity b) {
        a.linkId = b.getId();
        b.linkId = a.getId();
    }

    /** 0.13.0: position of minefield mine {@code i} (client and server). */
    public Vec3 minePoint(int i) {
        return ZoneMechanics4.minePos(this, i);
    }

    public int zoneState() {
        return entityData.get(STATE);
    }

    void setZoneState(int value) {
        if (entityData.get(STATE) != value) {
            entityData.set(STATE, value);
        }
    }

    public int linkId() {
        return linkId;
    }

    public void setLinkId(int id) {
        linkId = id;
    }

    @Override
    protected double visualRadius() {
        double r = getRadius() * 1.5D + 1.0D;
        return switch (getShape()) {
            case SPIKE_LINE, TECTONIC_RIFT, CONE_BLAST -> Math.max(r, 36.0D);
            case SURF, ICE_SLIDE, PLASMA_SWEEP -> 40.0D;
            case MAGMA_GEYSERS -> 26.0D;
            case SOUL_CHAIN, HEAL_AURA -> Math.max(r, 18.0D);
            case PRISM_MIRROR -> 14.0D;
            case LAVA_FLOOD, ICE_AGE, VINE_WEB, CRYSTAL_CATHEDRAL, SOUL_LEGION, CHARGED_VINES -> Math.max(r, 20.0D);
            case GIANT_METEOR -> Math.max(r, 40.0D);
            case SUPERSTORM, MAELSTROM, THUNDER_GOD, THORN_FOREST, SONIC_CATACLYSM, WORLD_TREE -> Math.max(r, 20.0D);
            case METEOR_SHOWER, METEOR_STORM, HOLY_RAIN -> Math.max(r, 13.0D);
            case BLACK_HOLE -> getRadius() * 2.5D + 1.0D;
            case TEMPEST -> Math.max(r, 4.0D);
            case THUNDERSTORM, SUN_FALL, VOLCANO -> Math.max(r, 16.0D);
            case ORBITAL_STRIKE -> Math.max(r, 20.0D);
            case HEALING_FLAME, PHOENIX_REBIRTH, CLAW_POUNCE -> Math.max(r, 18.0D);
            case DRAGON_FORM -> 40.0D;
            case GRAVITY_METEOR -> Math.max(r, 36.0D);
            case SKY_LANCES, ABYSS, NIGHTMARE_REALM, TIME_COLLAPSE -> Math.max(r, 20.0D);
            default -> {
                double own = ZoneMechanics4.visualRadius(getShape(), getRadius());
                yield own > 0.0D ? own : r;
            }
        };
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = visualRadius();
        double ox = getX();
        double oy = getY();
        double oz = getZ();
        net.minecraft.world.entity.Entity anchor = getAnchor();
        if (anchor != null) {
            ox = anchor.getX();
            oy = anchor.getY();
            oz = anchor.getZ();
        }
        AABB box = new AABB(ox - r, oy - 1.0D, oz - r, ox + r, oy + r, oz + r);
        if (isMoving()) {
            double d = switch (getShape()) {
                case TORNADO -> TORNADO_SPEED * getLifetime();
                case CYCLONE -> CYCLONE_SPEED * getLifetime();
                default -> WAVE_SPEED * waveTravel();
            };
            box = box.expandTowards(dirX * d, 6.0D, dirZ * d);
        }
        if (com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.isSky(getShape())) {
            // 0.14.0: the sky aura hangs up to 140 blocks above the zone
            double sr = Math.max(14.0D, getRadius() * 1.8D);
            box = box.inflate(Math.max(0.0D, sr - r), 0.0D, Math.max(0.0D, sr - r)).expandTowards(0.0D, 145.0D, 0.0D);
        }
        return box;
    }
}
