package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyles;
import com.placeholder.modid.elementalbg.client.vfx.VfxPainter;
import com.placeholder.modid.elementalbg.client.vfx.VfxSpec;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.entity.AbstractSpellEntity;
import com.placeholder.modid.elementalbg.entity.SpellBeamEntity;
import com.placeholder.modid.elementalbg.entity.SpellConstructEntity;
import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.network.SpellHitPacket;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;

import javax.annotation.Nullable;

/**
 * Client spell VFX: every spell plays three stages, all built from one server packet each.
 * <ol>
 *     <li><b>Charge</b> ({@link SpellFxPacket#FX_CHARGE}): gathered power glued to the caster's hands
 *     (or a column of runes above the caster for ultimates) for the server wind-up time.</li>
 *     <li><b>Release</b> ({@link SpellFxPacket#FX_CAST} / {@code FX_ULTIMATE_RELEASE}): muzzle flash, then the
 *     spell body drawn by the spell entity (projectile, beam, zone, shield...).</li>
 *     <li><b>Hit</b> ({@link SpellFxPacket#FX_IMPACT} + {@link SpellHitPacket}): explosion at the impact point and
 *     a flash on every damaged entity.</li>
 * </ol>
 * Rules kept here: capped instance pool (oldest replaced), lifetimes counted in client ticks,
 * nothing spawned beyond {@value #SPAWN_DISTANCE} blocks, everything drawn in one batched pass in
 * {@link RenderLevelStageEvent.Stage#AFTER_WEATHER}, cleared on logout.
 */
@OnlyIn(Dist.CLIENT)
public final class VfxManager {
    private static final int MAX_FX = 160;
    private static final int MAX_QUEUED_ENTITIES = 128;
    private static final double SPAWN_DISTANCE = 160.0D;
    private static final double SPAWN_DISTANCE_SQ = SPAWN_DISTANCE * SPAWN_DISTANCE;

    static final int CHARGE = 0;
    static final int MUZZLE = 1;
    static final int IMPACT = 2;
    static final int HIT = 3;
    static final int RELEASE = 4;
    static final int DASH = 5;
    static final int CHAIN = 6;
    static final int STRIKE = 7;
    static final int AFFLICT = 8;
    /** 0.14.0: trail of a held movement skill, glued to the caster until FX_CHANNEL_END. */
    static final int CHANNEL = 9;
    /** 0.20.0: aftermath of a hit (4th stage), a summon's shot / pulse / blessing, a resonance burst. */
    static final int AFTERMATH = 10;
    static final int SUMMON_BOLT = 11;
    static final int SUMMON_PULSE = 12;
    static final int SUMMON_SUPPORT = 13;
    static final int RESONANCE = 14;
    /** 0.22.0: combat mode power-up + element aura scene, slash on melee, grass fire. */
    static final int AURA = 15;
    static final int SLASH = 16;
    static final int GRASS_FIRE = 17;
    private static final int MAX_FIRE_CELLS = 48;
    private static final int CHANNEL_POINTS = 26;
    private static final int CHANNEL_MAX_LIFE = 1400;
    /** At most this many entities carry a status VFX at once (oldest replaced). */
    private static final int MAX_AFFLICT = 48;
    private static final double AFFLICT_DISTANCE_SQ = 80.0D * 80.0D;

    private static final Fx[] FX = new Fx[MAX_FX];
    private static int fxCount;
    private static final AbstractSpellEntity[] QUEUE = new AbstractSpellEntity[MAX_QUEUED_ENTITIES];
    private static int queueCount;
    private static final McVfxSink SINK = new McVfxSink();
    private static final double[] TRAIL = new double[SpellProjectileEntity.TRAIL_MAX * 3];
    private static SpellZoneEntity pointZone;
    private static SpellConstructEntity pointConstruct;
    private static final VfxPainter.PointSource ZONE_POINTS = (tick, out) -> {
        Vec3 p = pointZone.meteorPoint(tick);
        out[0] = p.x;
        out[1] = p.y;
        out[2] = p.z;
    };
    /** 0.11.0: up to 8 living entities near a zone (vines, chains, prism beams...), body centre + height. */
    private static final int MAX_TARGET_POINTS = 8;
    private static final double[] TARGETS = new double[MAX_TARGET_POINTS * 4];
    private static int targetCount;
    private static final VfxPainter.PointSource TARGET_POINTS = (i, out) -> {
        if (i < 0 || i >= targetCount) {
            out[0] = Double.NaN;
            out[1] = Double.NaN;
            out[2] = Double.NaN;
            return;
        }
        out[0] = TARGETS[i * 4];
        out[1] = TARGETS[i * 4 + 1];
        out[2] = TARGETS[i * 4 + 2];
    };
    /** 0.13.0: nearby bodies, or (index >= RANDOM_POINT) the zone's pseudo-random point of a tick. */
    private static final VfxPainter.PointSource TARGET_OR_RANDOM_POINTS = (i, out) -> {
        if (i >= com.placeholder.modid.elementalbg.client.vfx.Batch4Forms.RANDOM_POINT) {
            Vec3 p = pointZone.meteorPoint(i - com.placeholder.modid.elementalbg.client.vfx.Batch4Forms.RANDOM_POINT);
            out[0] = p.x;
            out[1] = p.y;
            out[2] = p.z;
            return;
        }
        TARGET_POINTS.point(i, out);
    };
    /** 0.13.0: minefield mines (NaN height = already went off; the zone's synced state is the mask). */
    private static final VfxPainter.PointSource MINE_POINTS = (i, out) -> {
        Vec3 p = pointZone.minePoint(i);
        out[0] = p.x;
        out[1] = (pointZone.zoneState() & (1 << i)) != 0 ? Double.NaN : p.y;
        out[2] = p.z;
    };
    private static final VfxPainter.PointSource CLONE_POINTS = (i, out) -> {
        Vec3 p = pointConstruct.clonePos(i);
        out[0] = p.x;
        out[1] = p.y;
        out[2] = p.z;
    };
    private static final double[] HANDS = new double[3];
    private static final double[] SKY_TMP = new double[3];
    /** 0.21.0: shots and beams are drawn thicker and denser through this wrapper. */
    private static final com.placeholder.modid.elementalbg.client.vfx.ThickSink THICK =
            new com.placeholder.modid.elementalbg.client.vfx.ThickSink();
    private static final com.placeholder.modid.elementalbg.client.vfx.TiltSink TILT =
            new com.placeholder.modid.elementalbg.client.vfx.TiltSink();
    private static final double[] TICK_HANDS = new double[3];
    /** Lodestone particles for queued spell entities are emitted once per game tick, not once per frame. */
    private static long lastEmitTick = Long.MIN_VALUE;
    private static boolean emitThisFrame;
    private static int emitted;
    private static final int MAX_EMITTING_ENTITIES = 12;
    /** Demo only: skip the painter for beast projectiles so the GeckoLib model can be inspected alone. */
    static boolean hideBeastPaint;
    private static boolean loggedError;
    private static int seedCounter;

    static {
        for (int i = 0; i < MAX_FX; i++) {
            FX[i] = new Fx();
        }
    }

    private VfxManager() {
    }

    // ================================================================== packets

    public static void onSpellFx(SpellFxPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != null && msg.fxType() == SpellFxPacket.FX_CHANNEL_END) {
            endChannel(msg.casterId());
            return;
        }
        if (level == null || !nearCamera(mc, msg.x(), msg.y(), msg.z())) {
            return;
        }
        Element element = ElementRegistry.byIndex(msg.elementIndex());
        Spell spell = element == null ? null : SpellRegistry.get(element, msg.spellIndex());
        if (spell == null) {
            return;
        }
        ElementStyle style = style(element);
        VfxSpec spec = spec(spell);
        Vec3 look = Vec3.directionFromRotation(msg.pitch(), msg.yaw());
        Entity caster = msg.casterId() >= 0 ? level.getEntity(msg.casterId()) : null;
        switch (msg.fxType()) {
            case SpellFxPacket.FX_CHARGE -> {
                killCharge(msg.casterId());
                int ticks = Math.max(2, msg.param());
                Fx fx = add(CHARGE, style, spec, msg.x(), msg.y(), msg.z(), look, ticks + 2);
                fx.entityId = msg.casterId();
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.chargeTicks = ticks;
                CasterPoses.set(msg.casterId(), spec.ultimate ? CasterPoses.OVERHEAD : CasterPoses.AIM, ticks + 1);
                if (spell.isUltimate()) {
                    ultimateCinematic(mc, caster, spell, msg);
                }
            }
            case SpellFxPacket.FX_CAST -> {
                killCharge(msg.casterId());
                double x = msg.x();
                double y = msg.y();
                double z = msg.z();
                if (caster != null && caster == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
                    // keep the muzzle flash out of the player's own face in first person
                    x += look.x * 0.9D;
                    y += look.y * 0.9D - 0.15D;
                    z += look.z * 0.9D;
                }
                add(MUZZLE, style, spec, x, y, z, look, VfxPainter.LIFE_MUZZLE);
                ElementParticles.release(style, x, y, z, look, false);
                if (spec.archetype() == SpellArchetype.MOBILITY_DASH) {
                    Vec3 start = caster != null ? bodyCenter(caster, 1.0F) : new Vec3(msg.x(), msg.y(), msg.z());
                    int dashLife = spec.shape == SpellShape.FLIGHT
                            ? Math.max(VfxPainter.LIFE_DASH, Math.min(spec.duration, 200)) : VfxPainter.LIFE_DASH;
                    Fx dash = add(DASH, style, spec, start.x, start.y, start.z, look, dashLife);
                    dash.entityId = msg.casterId();
                    dash.sx = start.x;
                    dash.sy = start.y;
                    dash.sz = start.z;
                }
                if (!channelActive(msg.casterId())) {
                    // a held movement sends its cast flash after the hold started: keep the held pose
                    CasterPoses.set(msg.casterId(), castPose(spec), castPoseTicks(spec));
                }
            }
            case SpellFxPacket.FX_IMPACT -> {
                boolean big = VfxPainter.isBigImpact(spec);
                add(IMPACT, style, spec, msg.x(), msg.y(), msg.z(), look,
                        big ? VfxPainter.LIFE_IMPACT_BIG : VfxPainter.LIFE_IMPACT);
                ElementParticles.impact(style, msg.x(), msg.y(), msg.z(), spec.radius, big);
                if (big) {
                    CameraShake.add(msg.x(), msg.y(), msg.z(), 0.5F, 10);
                }
            }
            case SpellFxPacket.FX_CHAIN -> {
                Fx fx = add(CHAIN, style, spec, msg.x(), msg.y(), msg.z(), look, VfxPainter.LIFE_CHAIN);
                fx.entityId = msg.casterId();
                fx.targetId = msg.param();
                Entity to = level.getEntity(msg.param());
                if (to != null) {
                    Vec3 c = bodyCenter(to, 1.0F);
                    fx.sx = c.x;
                    fx.sy = c.y;
                    fx.sz = c.z;
                } else {
                    fx.sx = msg.x();
                    fx.sy = msg.y();
                    fx.sz = msg.z();
                }
                Vec3 from = caster != null ? bodyCenter(caster, 1.0F) : new Vec3(msg.x(), msg.y(), msg.z());
                ElementParticles.chain(style, from.x, from.y, from.z, fx.sx, fx.sy, fx.sz);
            }
            case SpellFxPacket.FX_STRIKE -> {
                boolean big = msg.param() == 1;
                Fx strike = add(STRIKE, style, spec, msg.x(), msg.y(), msg.z(), look, VfxPainter.LIFE_STRIKE);
                strike.height = big ? 1.0F : 0.0F;
                ElementParticles.impact(style, msg.x(), msg.y(), msg.z(), big ? 4.0F : 1.5F, big);
                CameraShake.add(msg.x(), msg.y(), msg.z(), big ? 1.2F : 0.35F, big ? 16 : 6);
            }
            case SpellFxPacket.FX_CHANNEL -> {
                endChannel(msg.casterId());
                Fx fx = add(CHANNEL, style, spec, msg.x(), msg.y(), msg.z(), look, CHANNEL_MAX_LIFE);
                fx.entityId = msg.casterId();
                fx.targetId = msg.param();
                int pose = channelPose(spec);
                CasterPoses.set(msg.casterId(), pose, CasterPoses.held(pose) ? CHANNEL_MAX_LIFE : 20);
            }
            case SpellFxPacket.FX_CHANNEL_END -> endChannel(msg.casterId());
            case SpellFxPacket.FX_ULTIMATE_RELEASE -> {
                killCharge(msg.casterId());
                add(RELEASE, style, spec, msg.x(), msg.y(), msg.z(), look, VfxPainter.LIFE_RELEASE);
                ElementParticles.release(style, msg.x(), msg.y() + 0.2D, msg.z(), look, true);
                boolean skyUlt = com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.isSky(spec.shape);
                CasterPoses.set(msg.casterId(), skyUlt ? CasterPoses.SKY : CasterPoses.SLAM, skyUlt ? 24 : 18);
                CameraShake.add(msg.x(), msg.y(), msg.z(), 1.0F, 16);
            }
            case SpellFxPacket.FX_REACTION -> reaction(msg, style, spell);
            case SpellFxPacket.FX_AFTERMATH -> {
                int life = Math.max(10, msg.param() & 0xFFF);
                Fx fx = add(AFTERMATH, style, spec, msg.x(), msg.y(), msg.z(), look, life);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.radius = Math.max(0.8F, ((msg.param() >> 12) & 0xFF) / 8.0F);
            }
            case SpellFxPacket.FX_SUMMON_BOLT -> {
                Fx fx = add(SUMMON_BOLT, style, spec, msg.x(), msg.y(), msg.z(), look, 9);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.entityId = msg.casterId();
                fx.targetId = msg.param();
                Entity to = level.getEntity(msg.param());
                Vec3 c = to != null ? bodyCenter(to, 1.0F) : new Vec3(msg.x(), msg.y(), msg.z());
                fx.sx = c.x;
                fx.sy = c.y;
                fx.sz = c.z;
            }
            case SpellFxPacket.FX_SUMMON_PULSE -> {
                Fx fx = add(SUMMON_PULSE, style, spec, msg.x(), msg.y(), msg.z(), look, 14);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.radius = Math.max(1.0F, msg.param() / 4.0F);
                ElementParticles.impact(style, msg.x(), msg.y() + 0.3D, msg.z(), fx.radius * 0.5F, false);
            }
            case SpellFxPacket.FX_SUMMON_SUPPORT -> {
                Fx fx = add(SUMMON_SUPPORT, style, spec, msg.x(), msg.y(), msg.z(), look, 20);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.entityId = msg.casterId();
                fx.targetId = msg.param();
            }
            case SpellFxPacket.FX_AURA_SCENE -> {
                if (!com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.get(
                        com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.POWER_UP_SCENE, Boolean.TRUE)) {
                    return;
                }
                Vec3 face = Vec3.directionFromRotation(0.0F, msg.yaw());
                Fx fx = add(AURA, style, spec, msg.x(), msg.y(), msg.z(), face,
                        com.placeholder.modid.elementalbg.client.vfx.AuraScenes.LIFE);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.entityId = msg.casterId();
                CasterPoses.set(msg.casterId(), CasterPoses.OVERHEAD,
                        com.placeholder.modid.elementalbg.client.vfx.AuraScenes.GATHER + 2);
                CameraShake.add(msg.x(), msg.y(), msg.z(), 0.3F, 8);
            }
            case SpellFxPacket.FX_SLASH -> {
                Fx fx = add(SLASH, style, spec, msg.x(), msg.y(), msg.z(), look,
                        com.placeholder.modid.elementalbg.client.vfx.FlairPainter.SLASH_LIFE);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.entityId = msg.casterId();
                fx.chargeTicks = msg.param();
            }
            case SpellFxPacket.FX_GRASS_FIRE -> {
                int life = Math.max(20, msg.param() & 0xFFF);
                Fx fx = add(GRASS_FIRE, style, spec, msg.x(), msg.y(), msg.z(), look, life);
                fx.radius = Math.max(2, (msg.param() >> 12) & 0xFF);
                scanGrass(level, fx);
            }
            case SpellFxPacket.FX_RESONANCE -> {
                Fx fx = add(RESONANCE, style, spec, msg.x(), msg.y(), msg.z(), look, 30);
                fx.nature = com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId());
                fx.entityId = msg.casterId();
                fx.chargeTicks = msg.param();
                ElementParticles.release(style, msg.x(), msg.y() + 0.5D, msg.z(), look, true);
            }
            default -> {
            }
        }
    }

    /** 0.17.0: element reaction: a burst in the hitting element and one in the mark's element, plus a label. */
    private static void reaction(SpellFxPacket msg, ElementStyle hitStyle, Spell spell) {
        com.placeholder.modid.elementalbg.spell.ElementReactions.Reaction r =
                com.placeholder.modid.elementalbg.spell.ElementReactions.Reaction.byId(msg.param() & 0xFF);
        if (r == null) {
            return;
        }
        com.placeholder.modid.elementalbg.spell.ElementReactions.Essence mark =
                com.placeholder.modid.elementalbg.spell.ElementReactions.Essence.byId((msg.param() >> 8) & 0xFF);
        Element markElement = ElementRegistry.get(mark.styleElement);
        float r1 = 2.2F;
        VfxSpec burst = new VfxSpec(SpellShape.ORB, spell.getIndex(), false, r1, 0.0F, 0, 1);
        add(IMPACT, hitStyle, burst, msg.x(), msg.y(), msg.z(), Vec3.ZERO, VfxPainter.LIFE_IMPACT);
        ElementParticles.impact(hitStyle, msg.x(), msg.y(), msg.z(), r1, false);
        if (markElement != null) {
            ElementStyle markStyle = style(markElement);
            VfxSpec ring = new VfxSpec(SpellShape.ORB, 0, false, r1 * 1.4F, 0.0F, 0, 1);
            add(IMPACT, markStyle, ring, msg.x(), msg.y(), msg.z(), Vec3.ZERO, VfxPainter.LIFE_IMPACT);
            ElementParticles.impact(markStyle, msg.x(), msg.y(), msg.z(), r1 * 1.4F, false);
        }
        ReactionLabels.add(msg.casterId(), msg.x(), msg.y(), msg.z(), r);
        CameraShake.add(msg.x(), msg.y(), msg.z(), 0.35F, 6);
    }

    /** 0.15.0: the release animation follows what the spell does. */
    private static int castPose(VfxSpec spec) {
        if (spec.shape != null && com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.isSky(spec.shape)) {
            return CasterPoses.SKY;
        }
        return switch (spec.archetype()) {
            case MOBILITY_DASH -> CasterPoses.DASH;
            case PROJECTILE_BARRAGE -> CasterPoses.THROW;
            case BEAM_RAY -> CasterPoses.BEAM;
            case AOE_ZONE -> CasterPoses.GROUND;
            case SHIELD_COUNTER -> CasterPoses.GUARD;
            default -> CasterPoses.THRUST;
        };
    }

    private static int castPoseTicks(VfxSpec spec) {
        return switch (castPose(spec)) {
            case CasterPoses.BEAM -> 30;
            case CasterPoses.SKY -> 24;
            case CasterPoses.GROUND, CasterPoses.GUARD -> 22;
            default -> 16;
        };
    }

    /** 0.15.0: held movement poses: flying, riding a slide, tucked in a leap; teleports keep the short dash. */
    private static int channelPose(VfxSpec spec) {
        if (spec.shape == null) {
            return CasterPoses.DASH;
        }
        if (spec.shape == SpellShape.BLOCK_RIDE) {
            return CasterPoses.RIDE;
        }
        return switch (com.placeholder.modid.elementalbg.spell.MobilityChannel.kind(spec.shape)) {
            case FLY -> CasterPoses.FLY;
            case SURF -> CasterPoses.SURF;
            case LEAP -> CasterPoses.LEAP;
            case BLINK -> CasterPoses.DASH;
        };
    }

    public static void onSpellHit(SpellHitPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        Element element = ElementRegistry.byIndex(msg.elementIndex());
        Spell spell = element == null ? null : SpellRegistry.get(element, msg.spellIndex());
        if (spell == null) {
            return;
        }
        ElementStyle style = style(element);
        VfxSpec spec = null;
        int bursts = 0;
        for (int id : msg.targetIds()) {
            Entity target = level.getEntity(id);
            if (!(target instanceof LivingEntity) || !nearCamera(mc, target.getX(), target.getY(), target.getZ())) {
                continue;
            }
            if (spec == null) {
                spec = spec(spell);
            }
            Vec3 c = bodyCenter(target, 1.0F);
            Fx fx = add(HIT, style, spec, c.x, c.y, c.z, Vec3.ZERO, VfxPainter.LIFE_HIT);
            fx.entityId = id;
            fx.height = target.getBbHeight();
            ElementParticles.hit(style, c.x, c.y, c.z, target.getBbHeight());
            afflict(style, spec, target, spell.getStatusTicks());
            if (bursts < MAX_BURSTS_PER_PACKET && burstReady(id, level.getGameTime())) {
                // 0.14.0: every hit also bursts in the element's own explosion (the server deals its splash)
                bursts++;
                float r = com.placeholder.modid.elementalbg.spell.HitBurst.radius(spell);
                VfxSpec burst = new VfxSpec(SpellShape.ORB, spell.getIndex(), false, r, 0.0F, 0, 1);
                add(IMPACT, style, burst, c.x, c.y, c.z, Vec3.ZERO, VfxPainter.LIFE_IMPACT);
                ElementParticles.impact(style, c.x, c.y, c.z, r, false);
            }
        }
    }

    private static final int MAX_BURSTS_PER_PACKET = 6;
    private static final int BURST_MEMORY = 32;
    private static final int[] BURST_IDS = new int[BURST_MEMORY];
    private static final long[] BURST_TIMES = new long[BURST_MEMORY];
    private static int burstCursor;

    /** At most one hit explosion per entity every 8 ticks (beams and zones hit many times a second). */
    private static boolean burstReady(int id, long now) {
        for (int i = 0; i < BURST_MEMORY; i++) {
            if (BURST_IDS[i] == id && now - BURST_TIMES[i] < 8L && now >= BURST_TIMES[i]) {
                return false;
            }
        }
        BURST_IDS[burstCursor] = id;
        BURST_TIMES[burstCursor] = now;
        burstCursor = (burstCursor + 1) % BURST_MEMORY;
        return true;
    }

    /** Light element signature riding on a hit entity for the spell's status time (one per entity, refreshed). */
    private static void afflict(ElementStyle style, VfxSpec spec, Entity target, int statusTicks) {
        int life = statusTicks > 0 ? Math.min(160, Math.max(30, statusTicks)) : 30;
        int count = 0;
        int oldest = -1;
        for (int i = 0; i < fxCount; i++) {
            Fx f = FX[i];
            if (f.kind != AFFLICT) {
                continue;
            }
            if (f.entityId == target.getId()) {
                f.style = style;
                f.spec = spec;
                f.life = Math.max(f.life - f.age, life) + f.age;
                return;
            }
            count++;
            if (oldest < 0 || f.age > FX[oldest].age) {
                oldest = i;
            }
        }
        if (count >= MAX_AFFLICT && oldest >= 0) {
            removeAt(oldest);
        }
        Fx fx = add(AFFLICT, style, spec, target.getX(), target.getY(), target.getZ(), Vec3.ZERO, life);
        fx.entityId = target.getId();
        fx.height = target.getBbHeight();
        fx.sx = target.getBbWidth();
    }

    // ================================================================== lifecycle

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        CameraShake.tick();
        CasterPoses.tick();
        ElementParticles.tick();
        for (int i = 0; i < fxCount; ) {
            Fx fx = FX[i];
            fx.age++;
            if (fx.age >= fx.life) {
                removeAt(i);
                continue;
            }
            if (fx.kind == CHANNEL) {
                tickChannel(mc, fx);
                i++;
                continue;
            }
            if (fx.entityId >= 0) {
                Entity e = mc.level.getEntity(fx.entityId);
                if (e == null || !e.isAlive()) {
                    if (fx.kind == CHARGE || fx.kind == DASH || fx.kind == AFFLICT) {
                        removeAt(i);
                        continue;
                    }
                    fx.entityId = -1;
                } else if (fx.kind == CHARGE && fx.style != null && fx.spec != null) {
                    hands(mc, e, 1.0F, TICK_HANDS);
                    ElementParticles.charge(fx.entityId, fx.style, TICK_HANDS[0], TICK_HANDS[1], TICK_HANDS[2],
                            fx.spec.ultimate, fx.age);
                }
            } else if (fx.kind == CHARGE && fx.style != null && fx.spec != null) {
                ElementParticles.charge(-1 - i, fx.style, fx.x, fx.y + 1.2D, fx.z, fx.spec.ultimate, fx.age);
            }
            i++;
        }
    }

    public static void clear() {
        for (int i = 0; i < fxCount; i++) {
            FX[i].reset();
        }
        fxCount = 0;
        for (int i = 0; i < queueCount; i++) {
            QUEUE[i] = null;
        }
        queueCount = 0;
        pointZone = null;
        pointConstruct = null;
        CameraShake.clear();
        CasterPoses.clear();
        ElementParticles.clear();
    }

    /**
     * 0.15.0: spell entities are picked here every frame instead of by their entity renderer. Vanilla (and
     * Embeddium / Entity Culling) decide entity visibility from the entity's own spot and a 64-96 block range,
     * so a sky aura vanished when looking up at it and every spell vanished when a free camera moved away.
     * Here the test is the spell's whole visual box (sky aura included) against the camera frustum, within the
     * player's render distance.
     */
    private static void collectSpellEntities(Minecraft mc, ClientLevel level,
                                             @Nullable net.minecraft.client.renderer.culling.Frustum frustum, Vec3 cam) {
        queueCount = 0;
        double range = Mth.clamp(mc.options.getEffectiveRenderDistance() * 16.0D, 128.0D, 512.0D);
        double rangeSq = range * range;
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof AbstractSpellEntity spell) || spell.isRemoved()) {
                continue;
            }
            net.minecraft.world.phys.AABB box = spell.getBoundingBoxForCulling();
            double dx = Math.max(0.0D, Math.max(box.minX - cam.x, cam.x - box.maxX));
            double dy = Math.max(0.0D, Math.max(box.minY - cam.y, cam.y - box.maxY));
            double dz = Math.max(0.0D, Math.max(box.minZ - cam.z, cam.z - box.maxZ));
            if (dx * dx + dy * dy + dz * dz > rangeSq) {
                continue;
            }
            if (frustum != null && !frustum.isVisible(box.inflate(1.0D))) {
                continue;
            }
            QUEUE[queueCount++] = spell;
            if (queueCount >= MAX_QUEUED_ENTITIES) {
                return;
            }
        }
    }

    private static final org.joml.Matrix4f IDENTITY_POSE = new org.joml.Matrix4f();

    public static void onRenderLevel(RenderLevelStageEvent event) {
        // 0.27.2: drawn after the weather stage, which in 1.20.1 comes after the vanilla clouds, so clouds no longer
        // paint over the effects (clouds still write depth, so an effect really behind a cloud stays hidden). In that
        // stage vanilla has already multiplied the camera rotation into RenderSystem's model-view stack, so the
        // vertices are given in camera-relative world space (identity pose) instead of through the event's pose.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            if (fxCount > 0 || queueCount > 0) {
                clear();
            }
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        collectSpellEntities(mc, level, event.getFrustum(), cam);
        int auraElement = resonanceAuraElement(mc);
        if (fxCount == 0 && queueCount == 0 && auraElement < 0) {
            return;
        }
        float pt = event.getPartialTick();
        long gameTime = level.getGameTime();
        emitThisFrame = gameTime != lastEmitTick && !mc.isPaused();
        if (emitThisFrame) {
            lastEmitTick = gameTime;
        }
        emitted = 0;
        try {
            drawRideBlocks(mc, level, event, cam, pt);
        } catch (RuntimeException ex) {
            if (!loggedError) {
                loggedError = true;
                ElementalBG.LOGGER.error("ElementalMine ride block draw failed (further errors suppressed)", ex);
            }
        }
        SINK.beginFrame(IDENTITY_POSE, cam.x, cam.y, cam.z, camera.getLeftVector(),
                camera.getUpVector());
        try {
            for (int i = 0; i < fxCount; i++) {
                drawFx(mc, level, FX[i], pt);
            }
            if (auraElement >= 0) {
                drawResonanceAura(mc, auraElement, pt);
            }
            for (int i = 0; i < queueCount; i++) {
                AbstractSpellEntity entity = QUEUE[i];
                if (entity != null && !entity.isRemoved()) {
                    drawEntity(mc, entity, pt);
                }
            }
            SINK.endFrame();
        } catch (RuntimeException ex) {
            SINK.abortFrame();
            if (!loggedError) {
                loggedError = true;
                ElementalBG.LOGGER.error("ElementalMine VFX frame failed (further errors suppressed)", ex);
            }
        } finally {
            for (int i = 0; i < queueCount; i++) {
                QUEUE[i] = null;
            }
            queueCount = 0;
            pointZone = null;
            pointConstruct = null;
        }
    }

    // ================================================================== drawing

    private static void drawFx(Minecraft mc, ClientLevel level, Fx fx, float pt) {
        float a = fx.age + pt;
        Entity e = fx.entityId >= 0 ? level.getEntity(fx.entityId) : null;
        switch (fx.kind) {
            case CHARGE -> {
                double fx0 = fx.x;
                double fy0 = fx.y;
                double fz0 = fx.z;
                double hx = fx.x;
                double hy = fx.y + 1.2D;
                double hz = fx.z;
                Vec3 look = fx.look;
                if (e != null) {
                    fx0 = Mth.lerp(pt, e.xo, e.getX());
                    fy0 = Mth.lerp(pt, e.yo, e.getY());
                    fz0 = Mth.lerp(pt, e.zo, e.getZ());
                    look = e.getViewVector(pt);
                    hands(mc, e, pt, HANDS);
                    hx = HANDS[0];
                    hy = HANDS[1];
                    hz = HANDS[2];
                }
                VfxPainter.charge(SINK, fx.style, fx.spec, hx, hy, hz, (float) look.x, (float) look.y, (float) look.z,
                        fx0, fy0, fz0, a, fx.chargeTicks, fx.seed);
                // 0.20.0: stage 1 also shows the element's nature on the ground under the caster
                if (fx.nature != null) {
                    float frac = Math.min(1.0F, a / Math.max(1, fx.chargeTicks));
                    com.placeholder.modid.elementalbg.client.vfx.NaturePainter.chargeGround(SINK, fx.style, fx.nature,
                            fx0, fy0, fz0, fx.spec.ultimate ? 3.2F : 1.4F, frac, a, fx.seed);
                }
            }
            case MUZZLE -> VfxPainter.muzzle(SINK, fx.style, fx.spec, fx.x, fx.y, fx.z, (float) fx.look.x,
                    (float) fx.look.y, (float) fx.look.z, a, fx.seed);
            case IMPACT -> VfxPainter.impact(SINK, fx.style, fx.spec, fx.x, fx.y, fx.z, a, fx.life, fx.seed);
            case HIT -> {
                double cx = fx.x;
                double cy = fx.y;
                double cz = fx.z;
                if (e != null) {
                    Vec3 c = bodyCenter(e, pt);
                    cx = c.x;
                    cy = c.y;
                    cz = c.z;
                }
                VfxPainter.hit(SINK, fx.style, cx, cy, cz, fx.height, a, fx.seed);
            }
            case RELEASE -> VfxPainter.release(SINK, fx.style, fx.spec, fx.x, fx.y, fx.z, (float) fx.look.x,
                    (float) fx.look.z, a, fx.seed);
            case CHAIN -> {
                double ax = fx.x;
                double ay = fx.y;
                double az = fx.z;
                if (e != null) {
                    Vec3 c = bodyCenter(e, pt);
                    ax = c.x;
                    ay = c.y;
                    az = c.z;
                }
                Entity to = fx.targetId >= 0 ? level.getEntity(fx.targetId) : null;
                if (to != null) {
                    Vec3 c = bodyCenter(to, pt);
                    fx.sx = c.x;
                    fx.sy = c.y;
                    fx.sz = c.z;
                }
                VfxPainter.chain(SINK, fx.style, ax, ay, az, fx.sx, fx.sy, fx.sz, a, fx.seed);
            }
            case DASH -> {
                double cx = fx.x;
                double cy = fx.y;
                double cz = fx.z;
                if (e != null) {
                    Vec3 c = bodyCenter(e, pt);
                    cx = c.x;
                    cy = c.y;
                    cz = c.z;
                    fx.x = cx;
                    fx.y = cy;
                    fx.z = cz;
                }
                VfxPainter.dash(SINK, fx.style, fx.spec, fx.sx, fx.sy, fx.sz, cx, cy, cz, a, fx.life, fx.seed);
            }
            case STRIKE -> {
                // 0.14.0: bolts fall from cloud height, thicker and brighter
                float sky = (float) (com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.auraHeight(fx.y,
                        level.effects().getCloudHeight()) - fx.y);
                VfxPainter.strike(SINK, fx.style, fx.x, fx.y, fx.z, a, fx.seed, sky);
                if (fx.height > 0.5F) {
                    VfxPainter.strike(SINK, fx.style, fx.x + 0.6D, fx.y, fx.z - 0.4D, a + 1.0F, fx.seed + 7, sky);
                    VfxPainter.strike(SINK, fx.style, fx.x - 0.5D, fx.y, fx.z + 0.5D, a + 2.0F, fx.seed + 13, sky);
                }
            }
            case CHANNEL -> {
                Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
                boolean firstPerson = e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
                double hx = fx.x;
                double hy = fx.y;
                double hz = fx.z;
                if (e != null && !fx.ended) {
                    Vec3 c = bodyCenter(e, pt);
                    hx = c.x;
                    hy = c.y - 0.2D;
                    hz = c.z;
                }
                float alpha = fx.ended ? Math.max(0.0F, 1.0F - (a - fx.endAge) / 10.0F) : Math.min(1.0F, a / 3.0F);
                com.placeholder.modid.elementalbg.client.vfx.ChannelTrail.paint(SINK, fx.style, fx.hist, fx.histN, hx, hy, hz,
                        a, alpha, fx.seed, firstPerson ? 3 : 0, fx.spec != null && fx.spec.shape == SpellShape.BLOCK_RIDE,
                        camPos.x, camPos.y, camPos.z);
            }
            case AFTERMATH -> com.placeholder.modid.elementalbg.client.vfx.NaturePainter.aftermath(SINK, fx.style, fx.nature,
                    fx.x, fx.y, fx.z, fx.radius, a, fx.life, fx.seed);
            case SUMMON_BOLT -> {
                double ax = fx.x;
                double ay = fx.y;
                double az = fx.z;
                if (e instanceof com.placeholder.modid.elementalbg.entity.SpellSummonEntity summon) {
                    Vec3 p = summonPos(summon, pt);
                    if (p != null) {
                        ax = p.x;
                        ay = p.y;
                        az = p.z;
                    }
                }
                Entity to = fx.targetId >= 0 ? level.getEntity(fx.targetId) : null;
                if (to != null && to.isAlive()) {
                    Vec3 c = bodyCenter(to, pt);
                    fx.sx = c.x;
                    fx.sy = c.y;
                    fx.sz = c.z;
                }
                com.placeholder.modid.elementalbg.client.vfx.NaturePainter.summonBolt(SINK, fx.style, fx.nature, ax, ay, az,
                        fx.sx, fx.sy, fx.sz, a, fx.life, fx.seed);
            }
            case SUMMON_PULSE -> com.placeholder.modid.elementalbg.client.vfx.NaturePainter.summonPulse(SINK, fx.style,
                    fx.nature, fx.x, fx.y, fx.z, fx.radius, a, fx.life, fx.seed);
            case SUMMON_SUPPORT -> {
                Entity to = fx.targetId >= 0 ? level.getEntity(fx.targetId) : null;
                double tx = fx.x;
                double ty = fx.y;
                double tz = fx.z;
                if (to != null) {
                    tx = Mth.lerp(pt, to.xo, to.getX());
                    ty = Mth.lerp(pt, to.yo, to.getY());
                    tz = Mth.lerp(pt, to.zo, to.getZ());
                }
                double fx0 = tx;
                double fy0 = ty + 1.5D;
                double fz0 = tz;
                if (e instanceof com.placeholder.modid.elementalbg.entity.SpellSummonEntity summon) {
                    Vec3 p = summonPos(summon, pt);
                    if (p != null) {
                        fx0 = p.x;
                        fy0 = p.y;
                        fz0 = p.z;
                    }
                }
                com.placeholder.modid.elementalbg.client.vfx.NaturePainter.summonSupport(SINK, fx.style, fx.nature, fx0, fy0,
                        fz0, tx, ty, tz, a, fx.life, fx.seed);
            }
            case AURA -> {
                double px = fx.x;
                double py = fx.y;
                double pz = fx.z;
                if (e != null) {
                    px = Mth.lerp(pt, e.xo, e.getX());
                    py = Mth.lerp(pt, e.yo, e.getY());
                    pz = Mth.lerp(pt, e.zo, e.getZ());
                }
                com.placeholder.modid.elementalbg.client.vfx.AuraScenes.paint(SINK, fx.style, fx.nature, fx.x, fx.y, fx.z,
                        px, py, pz, (float) fx.look.x, (float) fx.look.z, a, fx.seed);
            }
            case SLASH -> {
                double sx = fx.x;
                double sy = fx.y;
                double sz = fx.z;
                Vec3 look = fx.look;
                if (e != null) {
                    sx = Mth.lerp(pt, e.xo, e.getX());
                    sy = Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.62D;
                    sz = Mth.lerp(pt, e.zo, e.getZ());
                    look = e.getViewVector(pt);
                }
                com.placeholder.modid.elementalbg.client.vfx.FlairPainter.slash(SINK, fx.style, fx.nature, sx, sy, sz,
                        (float) look.x, (float) look.y, (float) look.z, a, fx.chargeTicks, fx.seed);
            }
            case GRASS_FIRE -> {
                if (fx.cells != null && fx.cellN > 0) {
                    com.placeholder.modid.elementalbg.client.vfx.FlairPainter.grassFire(SINK, fx.style, fx.x, fx.y, fx.z,
                            fx.cells, fx.cellN, fx.radius, a, fx.life, fx.seed);
                }
            }
            case RESONANCE -> {
                double rx = fx.x;
                double ry = fx.y;
                double rz = fx.z;
                if (e != null) {
                    rx = Mth.lerp(pt, e.xo, e.getX());
                    ry = Mth.lerp(pt, e.yo, e.getY());
                    rz = Mth.lerp(pt, e.zo, e.getZ());
                }
                com.placeholder.modid.elementalbg.client.vfx.NaturePainter.resonanceBurst(SINK, fx.style, fx.nature, rx, ry, rz,
                        fx.chargeTicks, a, fx.life, fx.seed);
            }
            case AFFLICT -> {
                if (e == null || e.isInvisible() || (e == mc.player && mc.options.getCameraType().isFirstPerson())) {
                    return;
                }
                double ex = Mth.lerp(pt, e.xo, e.getX());
                double ey = Mth.lerp(pt, e.yo, e.getY());
                double ez = Mth.lerp(pt, e.zo, e.getZ());
                Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
                if (cam.distanceToSqr(ex, ey, ez) > AFFLICT_DISTANCE_SQ) {
                    return;
                }
                com.placeholder.modid.elementalbg.client.vfx.Batch1Forms.afflict(SINK, fx.style, ex, ey, ez, fx.height,
                        (float) fx.sx, a, a / fx.life, fx.seed);
            }
            default -> {
            }
        }
    }

    private static void drawEntity(Minecraft mc, AbstractSpellEntity entity, float pt) {
        Element element = entity.getElement();
        Spell spell = entity.getSpell();
        if (element == null || spell == null) {
            return;
        }
        ElementStyle style = style(element);
        VfxSpec spec = spec(spell);
        float a = entity.tickCount + pt;
        double x = Mth.lerp(pt, entity.xo, entity.getX());
        double y = Mth.lerp(pt, entity.yo, entity.getY());
        double z = Mth.lerp(pt, entity.zo, entity.getZ());
        int seed = entity.getId() * 7919;
        if (entity instanceof SpellProjectileEntity projectile) {
            Vec3 v = projectile.getDeltaMovement();
            double len = v.length();
            float dx = len > 1.0E-4D ? (float) (v.x / len) : 0.0F;
            float dy = len > 1.0E-4D ? (float) (v.y / len) : 0.0F;
            float dz = len > 1.0E-4D ? (float) (v.z / len) : 1.0F;
            int n = projectile.getTrailSize();
            System.arraycopy(projectile.getTrail(), 0, TRAIL, 0, n * 3);
            if (!(hideBeastPaint && projectile.isBeast())) {
                VfxPainter.projectile(THICK.set(SINK, projectile.isBeast() ? 1.15F : 1.4F, 0.22F), style, spec, x, y, z,
                        dx, dy, dz, TRAIL, n, a, projectile.getVisualCount(), seed);
            }
            if (emit()) {
                ElementParticles.trail(projectile.getId(), style, projectile.getX(), projectile.getY(),
                        projectile.getZ(), v,
                        projectile.isBeast() || spec.ultimate);
            }
        } else if (entity instanceof SpellBeamEntity beam) {
            Entity owner = beam.getOwnerEntity();
            Vec3 dir;
            double sx;
            double sy;
            double sz;
            if (owner != null) {
                dir = owner.getViewVector(pt);
                boolean firstPerson = owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
                double start = firstPerson ? 0.9D : 0.55D;
                sx = Mth.lerp(pt, owner.xo, owner.getX()) + dir.x * start;
                sy = Mth.lerp(pt, owner.yo, owner.getY()) + owner.getEyeHeight() - (firstPerson ? 0.35D : 0.25D)
                        + dir.y * start;
                sz = Mth.lerp(pt, owner.zo, owner.getZ()) + dir.z * start;
            } else {
                dir = Vec3.directionFromRotation(beam.getXRot(), beam.getYRot());
                sx = x;
                sy = y;
                sz = z;
            }
            float len = Math.max(0.5F, beam.getLength() - 0.5F);
            VfxPainter.beamBody(THICK.set(SINK, 1.55F, 0.2F), style, spec, sx, sy, sz, (float) dir.x, (float) dir.y,
                    (float) dir.z, len, a, beam.getLifetime(), seed);
        } else if (entity instanceof SpellZoneEntity zone) {
            pointZone = zone;
            float dirX = zone.getDirX();
            float dirZ = zone.getDirZ();
            Entity anchor = zone.isAnchored() ? zone.getAnchor() : null;
            if (anchor != null) {
                x = Mth.lerp(pt, anchor.xo, anchor.getX());
                y = Mth.lerp(pt, anchor.yo, anchor.getY());
                z = Mth.lerp(pt, anchor.zo, anchor.getZ());
                SpellShape shape = spell.getShape();
                if (shape == SpellShape.BUBBLE_PRISON || shape == SpellShape.ICE_PRISON || shape == SpellShape.CRYSTAL_CAGE) {
                    y += anchor.getBbHeight() * 0.5D;
                } else if (shape == SpellShape.SURF || shape == SpellShape.ICE_SLIDE || shape == SpellShape.DRAGON_FORM
                        || shape == SpellShape.CLAW_POUNCE || shape == SpellShape.PHOENIX_REBIRTH
                        || shape == SpellShape.GRIM_REAPER) {
                    Vec3 look = anchor.getViewVector(pt);
                    double l = Math.sqrt(look.x * look.x + look.z * look.z);
                    if (l > 1.0E-3D) {
                        dirX = (float) (look.x / l);
                        dirZ = (float) (look.z / l);
                    }
                }
            } else if (zone.isMoving()) {
                Vec3 f = zone.front(a);
                x = f.x;
                y = f.y;
                z = f.z;
            }
            VfxPainter.PointSource points = ZONE_POINTS;
            if (needsTargets(spell.getShape())) {
                gatherTargets(mc, zone, anchor, x, y, z, zone.getRadius() * 1.3D + 2.0D);
                points = TARGET_POINTS;
            } else if (needsTargetsOrRandom(spell.getShape())) {
                gatherTargets(mc, zone, anchor, x, y, z, zone.getRadius() * 1.4D + 2.0D);
                points = TARGET_OR_RANDOM_POINTS;
            } else if (spell.getShape() == SpellShape.MINEFIELD) {
                points = MINE_POINTS;
            }
            com.placeholder.modid.elementalbg.client.vfx.VfxSink sink = SINK;
            float pitch = zone.getPitch();
            if (Math.abs(pitch) > 0.02F) {
                // 0.14.0: aimed zones tilt with the caster's aim (pivot at chest height)
                float hx = zone.getDirX();
                float hz = zone.getDirZ();
                sink = TILT.set(SINK, x, y + 1.2D, z, hx, hz, pitch);
            }
            VfxPainter.zone(sink, style, spec, x, y, z, a, zone.getLifetime(), zone.getRadius(), seed, points,
                    dirX, dirZ);
            if (com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.isSky(spell.getShape()) && !zone.isAnchored()
                    && !(spell.getShape() == SpellShape.GRAVITY_METEOR && GravityParticles.is(style))) {
                // 0.14.0: sky strikes come down from a huge aura at cloud height
                pointZone = zone;
                double sky = com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.auraHeight(zone.getY(),
                        mc.level.effects().getCloudHeight());
                com.placeholder.modid.elementalbg.client.vfx.SkyStrikes.paint(SINK, style, zone.getX(), zone.getY(),
                        zone.getZ(), sky, zone.getRadius(), a, zone.getLifetime(), seed, ZONE_POINTS, SKY_TMP);
            }
            if (emit()) {
                if (GravityParticles.is(style)) {
                    // 0.27.1: gravity zones get their timed Lodestone layer (gather, implode, slam, storm, landing)
                    GravityParticles.zone(zone.getId(), spell.getShape(), zone.getX(), zone.getY(), zone.getZ(),
                            zone.getRadius(), zone.tickCount, zone.getLifetime());
                } else {
                    ElementParticles.zone(zone.getId(), style, zone.getX(), zone.getY(), zone.getZ(), zone.getRadius());
                }
            }
        } else if (entity instanceof com.placeholder.modid.elementalbg.entity.SpellSummonEntity summon) {
            Vec3 p = summonPos(summon, pt);
            Entity owner = summon.getOwnerEntity();
            if (p != null) {
                x = p.x;
                y = p.y;
                z = p.z;
            }
            if (owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson() && !summon.isAvatar()
                    && owner != null && owner.getEyePosition(pt).distanceToSqr(x, y, z) < 1.2D) {
                return;
            }
            Vec3 look = owner != null ? owner.getViewVector(pt) : Vec3.directionFromRotation(0.0F, summon.getYRot());
            double l = Math.sqrt(look.x * look.x + look.z * look.z);
            float lx = l > 1.0E-3D ? (float) (look.x / l) : 0.0F;
            float lz = l > 1.0E-3D ? (float) (look.z / l) : 1.0F;
            com.placeholder.modid.elementalbg.client.vfx.NaturePainter.summon(SINK, style,
                    com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId()), summon.getRole(), x, y, z,
                    lx, lz, a, summon.getLifetime(), seed, summonFade(mc, x, y, z, summon.isAvatar()));
            if (emit()) {
                ElementParticles.trail(summon.getId(), style, x, y, z, Vec3.ZERO, summon.isAvatar());
            }
        } else if (entity instanceof SpellConstructEntity construct) {
            if (spell.getShape() == SpellShape.SPHERE_SHIELD) {
                Entity owner = construct.getOwnerEntity();
                if (owner != null) {
                    x = Mth.lerp(pt, owner.xo, owner.getX());
                    y = Mth.lerp(pt, owner.yo, owner.getY());
                    z = Mth.lerp(pt, owner.zo, owner.getZ());
                }
            }
            pointConstruct = construct;
            VfxPainter.construct(SINK, style, spec, x, y, z, a, construct.getLifetime(), construct.getCloneCount(), seed,
                    construct.isDecoyLike() ? CLONE_POINTS : null);
        }
    }

    // ================================================================== helpers

    private static final double[] SUMMON_OFF = new double[3];

    /** 0.20.0: summons fade out when the camera gets very close, so they never cover the screen. */
    /**
     * 0.21.0: a summon fades when it is close to the camera or when it sits in the middle of the view (within about
     * 14 degrees of the crosshair) in front of what the player looks at, so it never hides the target.
     */
    private static float summonFade(Minecraft mc, double x, double y, double z, boolean avatar) {
        net.minecraft.client.Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        double dx = x - cam.x;
        double dy = y - cam.y;
        double dz = z - cam.z;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double near = avatar ? 2.5D : 1.2D;
        float fade = (float) Mth.clamp((d - near) / near, 0.0D, 1.0D);
        if (d > 1.0E-3D) {
            org.joml.Vector3f f = camera.getLookVector();
            double cos = (dx * f.x() + dy * f.y() + dz * f.z()) / d;
            if (cos > 0.94D && d < 8.0D) {
                fade = Math.min(fade, (float) Mth.clamp(0.25D + (0.97D - cos) * 25.0D, 0.25D, 1.0D));
            }
        }
        return fade;
    }
    private static int auraLevel;

    /** 0.20.0: element (network index) of the local player's strongest terrain resonance, or -1. */
    private static int resonanceAuraElement(Minecraft mc) {
        if (mc.player == null || (mc.player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) {
            return -1;
        }
        com.placeholder.modid.elementalbg.capability.ElementalProgression data =
                com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(mc.player).orElse(null);
        if (data == null) {
            return -1;
        }
        int best = -1;
        auraLevel = 0;
        for (int i = 0; i < ElementRegistry.size(); i++) {
            int lv = data.getResonance(i);
            if (lv > auraLevel) {
                auraLevel = lv;
                best = i;
            }
        }
        return best;
    }

    private static void drawResonanceAura(Minecraft mc, int elementIndex, float pt) {
        Element element = ElementRegistry.byIndex(elementIndex);
        Entity p = mc.player;
        if (element == null || p == null) {
            return;
        }
        com.placeholder.modid.elementalbg.client.vfx.NaturePainter.resonanceAura(SINK, style(element),
                com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId()),
                Mth.lerp(pt, p.xo, p.getX()), Mth.lerp(pt, p.yo, p.getY()), Mth.lerp(pt, p.zo, p.getZ()), auraLevel,
                p.tickCount + pt, p.getId() * 31);
    }

    /** 0.20.0: a summon is drawn glued to its caster (same orbit math as the server), not at its synced spot. */
    @Nullable
    private static Vec3 summonPos(com.placeholder.modid.elementalbg.entity.SpellSummonEntity summon, float pt) {
        Entity owner = summon.getOwnerEntity();
        if (owner == null) {
            return null;
        }
        float yaw = owner instanceof LivingEntity living ? Mth.rotLerp(pt, living.yHeadRotO, living.yHeadRot) : owner.getYRot();
        com.placeholder.modid.elementalbg.entity.SpellSummonEntity.offset(summon.getRole(), summon.getSlot(),
                summon.tickCount + pt, yaw, SUMMON_OFF);
        return new Vec3(Mth.lerp(pt, owner.xo, owner.getX()) + SUMMON_OFF[0], Mth.lerp(pt, owner.yo, owner.getY()) + SUMMON_OFF[1],
                Mth.lerp(pt, owner.zo, owner.getZ()) + SUMMON_OFF[2]);
    }

    /** Where gathered power sits in front of the caster's hands (first person: further out and to the side). */
    private static void hands(Minecraft mc, Entity e, float pt, double[] out) {
        double x = Mth.lerp(pt, e.xo, e.getX());
        double y = Mth.lerp(pt, e.yo, e.getY());
        double z = Mth.lerp(pt, e.zo, e.getZ());
        Vec3 look = e.getViewVector(pt);
        boolean firstPerson = e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        double reach = firstPerson ? 1.25D : 0.62D;
        double drop = firstPerson ? 0.42D : 0.38D;
        float yaw = e instanceof LivingEntity living ? Mth.rotLerp(pt, living.yBodyRotO, living.yBodyRot)
                : e.getViewYRot(pt);
        float rad = yaw * Mth.DEG_TO_RAD;
        double side = firstPerson ? 0.32D : 0.06D;
        out[0] = x + look.x * reach - Mth.cos(rad) * side;
        out[1] = y + e.getEyeHeight() - drop + look.y * reach;
        out[2] = z + look.z * reach - Mth.sin(rad) * side;
    }

    private static boolean emit() {
        if (!emitThisFrame || emitted >= MAX_EMITTING_ENTITIES) {
            return false;
        }
        emitted++;
        return true;
    }

    private static boolean nearCamera(Minecraft mc, double x, double y, double z) {
        Entity cam = mc.getCameraEntity();
        return cam != null && cam.distanceToSqr(x, y, z) <= SPAWN_DISTANCE_SQ;
    }

    private static boolean needsTargets(SpellShape shape) {
        return switch (shape) {
            case CHARGED_VINES, VINE_WEB, PRISM_MIRROR, SOUL_CHAIN, SOUL_LEGION, ICE_AGE, CRYSTAL_CATHEDRAL,
                    GRAVITY_METEOR, ABYSS, PHANTOM_AMBUSH, NIGHTMARE_REALM, TIME_COLLAPSE -> true;
            default -> false;
        };
    }

    /** 0.13.0 batch 4 zones that read nearby bodies and fall back to the zone's random points. */
    private static boolean needsTargetsOrRandom(SpellShape shape) {
        return switch (shape) {
            case DEATH_MARK, MIRROR_MAZE, PURIFY, MISSILE_SALVO, ORBITAL_ARRAY, TURRET, FORTRESS -> true;
            default -> false;
        };
    }

    /** Nearest living entities around a zone, skipping its caster and its anchor (visual only, capped at 8). */
    private static void gatherTargets(Minecraft mc, SpellZoneEntity zone, @Nullable Entity anchor, double x, double y, double z,
                                      double r) {
        targetCount = 0;
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        Entity owner = zone.getOwnerEntity();
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(x - r, y - 4.0D, z - r, x + r, y + r, z + r);
        float pt = mc.getFrameTime();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != owner && e != anchor
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !e.isInvisible())) {
            if (targetCount >= MAX_TARGET_POINTS) {
                break;
            }
            int k = targetCount * 4;
            TARGETS[k] = Mth.lerp(pt, e.xo, e.getX());
            TARGETS[k + 1] = Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.5D;
            TARGETS[k + 2] = Mth.lerp(pt, e.zo, e.getZ());
            TARGETS[k + 3] = e.getBbHeight();
            targetCount++;
        }
    }

    static Vec3 bodyCenter(Entity e, float pt) {
        return new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.5D,
                Mth.lerp(pt, e.zo, e.getZ()));
    }

    static ElementStyle style(Element element) {
        return ElementStyles.getOrCreate(element.getId(), element.getPrimaryColor(), element.getSecondaryColor());
    }

    static VfxSpec spec(Spell spell) {
        return new VfxSpec(spell.getShape(), spell.getIndex(), spell.getArchetype().requiresCharge(), spell.getRadius(),
                spell.getRange(), spell.getDurationTicks(), spell.getCount());
    }

    private static Fx add(int kind, ElementStyle style, VfxSpec spec, double x, double y, double z, Vec3 look, int life) {
        Fx fx;
        if (fxCount < MAX_FX) {
            fx = FX[fxCount++];
        } else {
            // pool full: recycle the effect closest to its end
            int best = 0;
            float bestT = -1.0F;
            for (int i = 0; i < MAX_FX; i++) {
                float t = FX[i].age / (float) Math.max(1, FX[i].life);
                if (t > bestT) {
                    bestT = t;
                    best = i;
                }
            }
            fx = FX[best];
        }
        fx.reset();
        fx.kind = kind;
        fx.style = style;
        fx.spec = spec;
        fx.x = x;
        fx.y = y;
        fx.z = z;
        fx.look = look;
        fx.life = Math.max(1, life);
        fx.seed = (++seedCounter) * 0x9E3779B1;
        return fx;
    }

    /** Samples the caster's path once per tick and sheds the element's particles along it. */
    private static void tickChannel(Minecraft mc, Fx fx) {
        if (fx.ended) {
            if (fx.age - fx.endAge > 10) {
                fx.life = fx.age;
            }
            return;
        }
        Entity e = fx.entityId >= 0 ? mc.level.getEntity(fx.entityId) : null;
        if (e == null || !e.isAlive()) {
            fx.ended = true;
            fx.endAge = fx.age;
            return;
        }
        Vec3 c = bodyCenter(e, 1.0F);
        fx.x = c.x;
        fx.y = c.y - 0.2D;
        fx.z = c.z;
        int keep = Math.min(fx.histN, CHANNEL_POINTS - 1);
        System.arraycopy(fx.hist, 0, fx.hist, 3, keep * 3);
        fx.hist[0] = fx.x;
        fx.hist[1] = fx.y;
        fx.hist[2] = fx.z;
        fx.histN = keep + 1;
        if (fx.style != null && nearCamera(mc, fx.x, fx.y, fx.z)) {
            ElementParticles.trail(fx.entityId, fx.style, fx.x, fx.y, fx.z, e.getDeltaMovement(), true);
        }
    }

    private static boolean channelActive(int casterId) {
        for (int i = 0; i < fxCount; i++) {
            Fx f = FX[i];
            if (f.kind == CHANNEL && f.entityId == casterId && !f.ended) {
                return true;
            }
        }
        return false;
    }

    private static void endChannel(int casterId) {
        if (casterId < 0) {
            return;
        }
        CasterPoses.end(casterId);
        for (int i = 0; i < fxCount; i++) {
            Fx f = FX[i];
            if (f.kind == CHANNEL && f.entityId == casterId && !f.ended) {
                f.ended = true;
                f.endAge = f.age;
            }
        }
    }

    /** 0.14.0: block lifted by a gravity ride, drawn under its rider (vanilla block model, one draw per rider). */
    private static void drawRideBlocks(Minecraft mc, ClientLevel level, RenderLevelStageEvent event, Vec3 cam, float pt) {
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = null;
        for (int i = 0; i < fxCount; i++) {
            Fx fx = FX[i];
            if (fx.kind != CHANNEL || fx.ended || fx.targetId <= 0 || fx.entityId < 0) {
                continue;
            }
            Entity e = level.getEntity(fx.entityId);
            if (e == null) {
                continue;
            }
            net.minecraft.world.level.block.state.BlockState state = net.minecraft.world.level.block.Block.stateById(fx.targetId);
            if (state.isAir()) {
                continue;
            }
            if (buffers == null) {
                buffers = mc.renderBuffers().bufferSource();
            }
            double x = Mth.lerp(pt, e.xo, e.getX());
            double y = Mth.lerp(pt, e.yo, e.getY());
            double z = Mth.lerp(pt, e.zo, e.getZ());
            // 0.27.2: identity pose, the camera rotation is already on the model-view stack at AFTER_WEATHER
            com.mojang.blaze3d.vertex.PoseStack pose = new com.mojang.blaze3d.vertex.PoseStack();
            pose.pushPose();
            pose.translate(x - cam.x, y - cam.y - 1.02D, z - cam.z);
            float wobble = Mth.sin((fx.age + pt) * 0.25F) * 4.0F;
            pose.translate(0.0D, 0.5D, 0.0D);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(e.getViewYRot(pt)));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(wobble));
            pose.translate(-0.5D, -0.5D, -0.5D);
            int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, net.minecraft.core.BlockPos.containing(x, y, z));
            mc.getBlockRenderer().renderSingleBlock(state, pose, buffers, light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        if (buffers != null) {
            buffers.endBatch();
        }
    }

    /**
     * 0.22.0: an Ultimate / Ultra wind-up. The caster gets the screen darken and a camera shake (and the Ultra banner
     * with the spell name and their face); players close by get a lighter darken.
     */
    private static void ultimateCinematic(Minecraft mc, @Nullable Entity caster, Spell spell, SpellFxPacket msg) {
        boolean dimOn = com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.get(
                com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.ULTIMATE_DIM, Boolean.TRUE);
        if (caster != null && caster == mc.player) {
            if (spell.isUltra()) {
                if (com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.get(
                        com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.ULTRA_BANNER, Boolean.TRUE)) {
                    com.placeholder.modid.elementalbg.client.hud.CinematicHud.ultraBanner(spell, mc.player);
                }
                if (dimOn) {
                    com.placeholder.modid.elementalbg.client.hud.CinematicHud.dim(0.55F, 44);
                    CameraShake.add(msg.x(), msg.y(), msg.z(), 1.3F, 22);
                }
            } else {
                if (dimOn) {
                    com.placeholder.modid.elementalbg.client.hud.CinematicHud.dim(0.4F, 28);
                    CameraShake.add(msg.x(), msg.y(), msg.z(), 0.8F, 14);
                }
            }
        } else if (dimOn && mc.player != null && mc.player.distanceToSqr(msg.x(), msg.y(), msg.z()) < 20.0D * 20.0D) {
            com.placeholder.modid.elementalbg.client.hud.CinematicHud.dim(spell.isUltra() ? 0.25F : 0.15F, 22);
        }
    }

    /** Grass fire: finds the grass block tops around the fire once, the painter lights them as the front passes. */
    private static void scanGrass(ClientLevel level, Fx fx) {
        if (fx.cells == null) {
            fx.cells = new double[MAX_FIRE_CELLS * 3];
        }
        fx.cellN = 0;
        int r = (int) fx.radius;
        int cx = Mth.floor(fx.x);
        int cy = Mth.floor(fx.y);
        int cz = Mth.floor(fx.z);
        net.minecraft.core.BlockPos.MutableBlockPos m = new net.minecraft.core.BlockPos.MutableBlockPos();
        // a ring-by-ring walk so a capped list still covers the whole disc evenly enough
        int step = r > 5 ? 2 : 1;
        for (int dx = -r; dx <= r; dx += step) {
            for (int dz = -r; dz <= r; dz += step) {
                if (dx * dx + dz * dz > r * r || fx.cellN >= MAX_FIRE_CELLS) {
                    continue;
                }
                for (int dy = 1; dy >= -3; dy--) {
                    m.set(cx + dx, cy + dy - 1, cz + dz);
                    net.minecraft.world.level.block.state.BlockState st = level.getBlockState(m);
                    if (st.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
                        int i = fx.cellN++ * 3;
                        fx.cells[i] = m.getX() + 0.5D;
                        fx.cells[i + 1] = m.getY() + 1.0D;
                        fx.cells[i + 2] = m.getZ() + 0.5D;
                        break;
                    }
                    if (!st.isAir() && !st.canBeReplaced()) {
                        break;
                    }
                }
            }
        }
    }

    private static void killCharge(int casterId) {
        if (casterId < 0) {
            return;
        }
        for (int i = 0; i < fxCount; ) {
            if (FX[i].kind == CHARGE && FX[i].entityId == casterId) {
                removeAt(i);
            } else {
                i++;
            }
        }
    }

    private static void removeAt(int i) {
        Fx dead = FX[i];
        dead.reset();
        int last = --fxCount;
        FX[i] = FX[last];
        FX[last] = dead;
    }

    /** One active effect (pooled, never allocated after startup). */
    private static final class Fx {
        int kind;
        @Nullable
        ElementStyle style;
        @Nullable
        VfxSpec spec;
        int age;
        int life;
        int seed;
        int entityId = -1;
        int targetId = -1;
        int chargeTicks;
        float height = 1.8F;
        double x;
        double y;
        double z;
        double sx;
        double sy;
        double sz;
        Vec3 look = Vec3.ZERO;
        final double[] hist = new double[CHANNEL_POINTS * 3];
        int histN;
        @Nullable
        com.placeholder.modid.elementalbg.spell.ElementNature nature;
        float radius;
        boolean ended;
        int endAge;
        /** 0.22.0: grass fire cells (x, y, z), allocated on first use. */
        @Nullable
        double[] cells;
        int cellN;

        void reset() {
            histN = 0;
            cellN = 0;
            nature = null;
            radius = 0.0F;
            ended = false;
            endAge = 0;
            style = null;
            spec = null;
            age = 0;
            life = 1;
            entityId = -1;
            targetId = -1;
            chargeTicks = 0;
            height = 1.8F;
            look = Vec3.ZERO;
        }
    }
}
