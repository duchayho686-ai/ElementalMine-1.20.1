package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.client.vfx.DoomsdayMeteorForms;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import com.placeholder.modid.elementalbg.client.vfx.GravityForms;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.ZoneTimings3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import team.lodestar.lodestone.registry.common.particle.LodestoneParticleRegistry;
import team.lodestar.lodestone.systems.easing.Easing;
import team.lodestar.lodestone.systems.particle.builder.WorldParticleBuilder;
import team.lodestar.lodestone.systems.particle.data.GenericParticleData;
import team.lodestar.lodestone.systems.particle.data.color.ColorParticleData;
import team.lodestar.lodestone.systems.particle.data.spin.SpinParticleData;
import team.lodestar.lodestone.systems.particle.render_types.LodestoneWorldParticleRenderType;
import team.lodestar.lodestone.systems.particle.world.behaviors.components.SparkBehaviorComponent;
import team.lodestar.lodestone.systems.particle.world.options.LodestoneTerrainParticleOptions;

/**
 * 0.27.1: the Lodestone layer of the Gravity VFX (Dark Gravity Sphere look), drawn on top of {@link GravityForms}.
 * GravityForms paints the fixed shapes (circle, sphere, crater); this class adds what moves on its own: ink smoke
 * (dark, alpha blended), violet dust spiralling into the sphere, white and magenta sparks, embers rising up the
 * pillars and real block debris torn from the ground.
 * <p>
 * Gravity always uses this layer, Photon or not. Client only. Budgets: at most {@link #PER_CALL} particles per
 * effect per tick, {@link #TICK_BUDGET} per tick for all gravity effects, nothing past 48 blocks from the camera.
 * Lodestone particles also obey the vanilla particle setting (no forced spawn).
 */
@OnlyIn(Dist.CLIENT)
public final class GravityParticles {
    private static final int PER_CALL = 15;
    private static final int TICK_BUDGET = 110;
    private static final double MAX_DIST = 48.0D;
    private static final RandomSource RNG = RandomSource.create();

    private static final int PRIMARY = 0x8828F0;
    private static final int RIM = 0xFF1FD4;
    private static final int CORE = 0xF8ECFF;
    private static final int COOL = 0x5E1AFF;
    private static final int WARM = 0xFF1464;
    private static final int VOID = 0x040108;
    private static final int INK = 0x1A0A2E;

    private static int budget = TICK_BUDGET;
    private static long budgetTick = Long.MIN_VALUE;
    private static int callLeft;

    /** One-shot bursts (implosion, slam, landing) keyed by entity id; a small ring, no per-player data. */
    private static final int[] ONCE_ID = new int[32];
    private static final int[] ONCE_MASK = new int[32];
    private static int onceNext;

    private GravityParticles() {
    }

    public static boolean is(ElementStyle st) {
        return st != null && "gravity".equals(st.id);
    }

    // ================================================================== stages

    /** Charging in the hands: violet dust spirals in, a wisp of ink, crackling sparks. */
    static void charge(double x, double y, double z, boolean ultimate, int age) {
        if (!begin(x, y, z)) {
            return;
        }
        int n = ultimate ? 4 : 2;
        float radius = ultimate ? 2.4F : 1.3F;
        for (int i = 0; i < n && take(); i++) {
            spiralIn(x, y, z, radius * (0.7F + RNG.nextFloat() * 0.3F), (RNG.nextFloat() - 0.5F) * radius, 9,
                    0.16F, RNG.nextInt(3) == 0 ? RIM : PRIMARY);
        }
        if (age % 3 == 0 && take()) {
            ink(0.5F, 0.2F, 10, 0.45F).setMotion(0, 0.01D, 0).spawn(level(), x, y, z);
        }
        if (age % 2 == 0 && take()) {
            spark(0.16F, 4, CORE).setMotion(RNG.nextGaussian() * 0.16D, RNG.nextGaussian() * 0.16D,
                    RNG.nextGaussian() * 0.16D).spawn(level(), x, y, z);
        }
        if (ultimate && age % 4 == 0 && take()) {
            twinkle(0.3F, 6, CORE).spawn(level(), x, y, z);
        }
    }

    /** Release: a magenta flash, a cone (or ring) of sparks and a puff of ink. */
    static void release(double x, double y, double z, Vec3 look, boolean ultimate) {
        if (!begin(x, y, z)) {
            return;
        }
        if (take()) {
            wisp(ultimate ? 2.2F : 0.9F, 0.0F, ultimate ? 8 : 5, RIM, PRIMARY, 0.85F).spawn(level(), x, y, z);
        }
        int n = ultimate ? 14 : 9;
        for (int i = 0; i < n && take(); i++) {
            double vx;
            double vy;
            double vz;
            if (ultimate) {
                float yaw = i / (float) n * Mth.TWO_PI + RNG.nextFloat() * 0.3F;
                double sp = 0.5D + RNG.nextDouble() * 0.4D;
                vx = Mth.cos(yaw) * sp;
                vy = 0.05D + RNG.nextDouble() * 0.2D;
                vz = Mth.sin(yaw) * sp;
            } else {
                double sp = 0.45D + RNG.nextDouble() * 0.45D;
                vx = (look.x + RNG.nextGaussian() * 0.2D) * sp;
                vy = (look.y + RNG.nextGaussian() * 0.2D) * sp;
                vz = (look.z + RNG.nextGaussian() * 0.2D) * sp;
            }
            spark(ultimate ? 0.3F : 0.22F, ultimate ? 9 : 6, i % 3 == 0 ? CORE : RIM).setMotion(vx, vy, vz)
                    .spawn(level(), x, y, z);
        }
        for (int i = 0; i < (ultimate ? 5 : 2) && take(); i++) {
            ink(ultimate ? 1.6F : 0.8F, 0.4F, 16, 0.5F)
                    .setMotion(RNG.nextGaussian() * 0.05D, 0.02D, RNG.nextGaussian() * 0.05D)
                    .spawn(level(), x, y, z);
        }
    }

    /** Projectile trail: ink smoke left behind, violet dust orbiting the orb, a crackle now and then. */
    static void trail(double x, double y, double z, Vec3 v, boolean big, int age) {
        if (!begin(x, y, z)) {
            return;
        }
        for (int i = 0; i < (big ? 3 : 2) && take(); i++) {
            double t = RNG.nextDouble();
            ink(big ? 0.9F : 0.55F, 0.25F, big ? 18 : 12, 0.5F)
                    .setMotion(RNG.nextGaussian() * 0.01D, 0.012D, RNG.nextGaussian() * 0.01D)
                    .spawn(level(), x - v.x * t, y - v.y * t, z - v.z * t);
        }
        // two motes riding a ring around the flight axis
        double len = Math.max(1.0E-4D, v.length());
        Vec3 d = v.scale(1.0D / len);
        Vec3 side = Math.abs(d.y) < 0.95D ? d.cross(new Vec3(0, 1, 0)).normalize() : new Vec3(1, 0, 0);
        Vec3 up = side.cross(d);
        float ang = age * 0.9F;
        for (int k = 0; k < 2 && take(); k++) {
            double c = Mth.cos(ang + k * Mth.PI) * 0.55D;
            double s = Mth.sin(ang + k * Mth.PI) * 0.55D;
            double ox = side.x * c + up.x * s;
            double oy = side.y * c + up.y * s;
            double oz = side.z * c + up.z * s;
            wisp(big ? 0.3F : 0.2F, 0.0F, 8, k == 0 ? RIM : COOL, PRIMARY, 0.8F)
                    .setMotion(-ox * 0.08D, -oy * 0.08D, -oz * 0.08D)
                    .spawn(level(), x + ox, y + oy, z + oz);
        }
        if (age % 2 == 0 && take()) {
            spark(0.18F, 4, CORE).setMotion(RNG.nextGaussian() * 0.18D, RNG.nextGaussian() * 0.18D,
                    RNG.nextGaussian() * 0.18D).spawn(level(), x, y, z);
        }
    }

    /** Impact: flash, radial sparks, a ring of ink rolling out, block debris thrown up, embers. */
    static void impact(double x, double y, double z, float radius, boolean big) {
        if (!begin(x, y, z)) {
            return;
        }
        float r = Mth.clamp(radius, 1.0F, 9.0F);
        burst(x, y, z, r, big ? 1.0F : 0.55F);
    }

    /** Hit on a body: a few sparks and a pinch of ink. */
    static void hit(double x, double y, double z, float height) {
        if (!begin(x, y, z)) {
            return;
        }
        float h = Math.max(0.6F, height);
        for (int i = 0; i < 5 && take(); i++) {
            spark(0.18F, 5, i % 2 == 0 ? CORE : RIM)
                    .setMotion(RNG.nextGaussian() * 0.2D, 0.05D + RNG.nextDouble() * 0.15D, RNG.nextGaussian() * 0.2D)
                    .spawn(level(), x, y + (RNG.nextDouble() - 0.5D) * h * 0.6D, z);
        }
        if (take()) {
            ink(0.7F, 0.3F, 12, 0.45F).spawn(level(), x, y, z);
        }
    }

    /** Lightning arc between two bodies: sparks strung along the line. */
    static void chain(double ax, double ay, double az, double bx, double by, double bz) {
        if (!begin(ax, ay, az)) {
            return;
        }
        for (int i = 0; i < 7 && take(); i++) {
            double t = (i + RNG.nextDouble()) / 7.0D;
            spark(0.2F, 5, i % 2 == 0 ? CORE : RIM)
                    .setMotion(RNG.nextGaussian() * 0.12D, RNG.nextGaussian() * 0.12D, RNG.nextGaussian() * 0.12D)
                    .spawn(level(), Mth.lerp(t, ax, bx), Mth.lerp(t, ay, by), Mth.lerp(t, az, bz));
        }
    }

    /**
     * Zones, timed like {@link GravityForms}: the well gathers then implodes, the press slams, the crush storm
     * swirls under its sphere, the meteor falls and lands.
     */
    static void zone(int id, SpellShape shape, double x, double y, double z, float radius, int age, int life) {
        if (!begin(x, y, z)) {
            return;
        }
        float r = Mth.clamp(radius, 1.0F, 12.0F);
        double gy = y + 0.05D;
        if (shape == SpellShape.GRAVITY_WELL) {
            int implode = life - ZoneTimings3.WELL_IMPLODE_BEFORE;
            double oy = y + 1.4D;
            if (age < implode) {
                gather(x, gy, z, oy, r * 1.2F, 3, age);
                if (age % 3 == 0 && take()) {
                    orbitInk(x, oy, z, 1.4F, age);
                }
            } else if (once(id, 1)) {
                implode(x, gy, z, oy, r);
            }
        } else if (shape == SpellShape.GRAVITY_PRESS) {
            if (age < ZoneTimings3.PRESS_SLAM) {
                for (int i = 0; i < 4 && take(); i++) {
                    double a = RNG.nextDouble() * Mth.TWO_PI;
                    double d = Math.sqrt(RNG.nextDouble()) * r;
                    wisp(0.2F, 0.05F, 6, CORE, RIM, 0.8F).setMotion(0, -0.6D, 0)
                            .spawn(level(), x + Math.cos(a) * d, gy + 3.0D + RNG.nextDouble() * 2.0D, z + Math.sin(a) * d);
                }
            } else if (once(id, 1)) {
                burst(x, gy, z, r, 0.85F);
            } else if (age % 4 == 0) {
                // dust sinking onto the pressed circle
                for (int i = 0; i < 2 && take(); i++) {
                    double a = RNG.nextDouble() * Mth.TWO_PI;
                    double d = Math.sqrt(RNG.nextDouble()) * r;
                    wisp(0.25F, 0.05F, 14, PRIMARY, COOL, 0.6F).setMotion(0, -0.05D, 0)
                            .spawn(level(), x + Math.cos(a) * d, gy + 1.5D, z + Math.sin(a) * d);
                }
            }
        } else if (shape == SpellShape.GRAVITY_CRUSH) {
            double oy = y + 8.0D;
            float R = 1.2F + r * 0.1F;
            if (age < 6) {
                return;
            }
            gather(x, gy, z, oy, r, 3, age);
            // the ink storm: big dark plumes sweeping round under the sphere
            if (take()) {
                float ang = age * 0.21F + RNG.nextFloat() * 0.6F;
                double d = R * (1.8D + RNG.nextDouble() * 1.2D);
                ink(R * 1.6F, R * 0.7F, 26, 0.6F)
                        .setMotion(-Math.sin(ang) * 0.12D, -0.03D, Math.cos(ang) * 0.12D)
                        .spawn(level(), x + Math.cos(ang) * d, oy - R * 0.5D, z + Math.sin(ang) * d);
            }
            if (age % 2 == 0 && take()) {
                spark(0.3F, 5, CORE).setMotion(RNG.nextGaussian() * 0.25D, RNG.nextGaussian() * 0.25D,
                        RNG.nextGaussian() * 0.25D).spawn(level(), x, oy, z);
            }
            pillarEmbers(x, gy, z, r, age, 2);
        } else if (shape == SpellShape.GRAVITY_METEOR) {
            meteor(id, x, gy, z, r, age);
        } else {
            gather(x, gy, z, gy + 1.0D, r, 2, age);
        }
    }

    // ================================================================== 0.27.1: doomsday meteor (skill 6)

    private static final int M_HOT = DoomsdayMeteorForms.HOT;
    private static final int M_MID = DoomsdayMeteorForms.MID;
    private static final int M_DEEP = DoomsdayMeteorForms.DEEP;
    private static final int M_CLOUD = DoomsdayMeteorForms.CLOUD;
    private static final int M_DUST = DoomsdayMeteorForms.DUST;

    /** Timed like {@link DoomsdayMeteorForms}: clouds and vortex, fiery fall, landing, detonation, smoking crater. */
    private static void meteor(int id, double x, double gy, double z, float r, int age) {
        int land = ZoneTimings3.METEOR_LAND;
        int det = land + DoomsdayMeteorForms.DETONATE_AFTER;
        float size = DoomsdayMeteorForms.boulderRadius(r);
        if (age < land) {
            double my = gy + ZoneTimings3.meteorHeight(age);
            // storm clouds churning around the boulder
            if (age % 2 == 0 && take()) {
                double a = RNG.nextDouble() * Mth.TWO_PI;
                double d = r * (0.4D + RNG.nextDouble() * 1.1D);
                smoke(5.0F + RNG.nextFloat() * 3.0F, 2.5F, 40, 0.55F, M_CLOUD, 0x0C0E1C)
                        .setMotion(-Math.sin(a) * 0.05D, 0.0D, Math.cos(a) * 0.05D)
                        .spawn(level(), x + Math.cos(a) * d, gy + 22.0D + RNG.nextDouble() * 4.0D, z + Math.sin(a) * d);
            }
            // wind dust swirling in over the ground vortex
            for (int i = 0; i < 2 && take(); i++) {
                spiralIn(x, gy + 0.3D, z, r * (0.9F + RNG.nextFloat() * 0.4F), 0.0F, 22, 0.3F, 0xFFFFFF, 0xC8C8D8, 0.45F);
            }
            if (age >= ZoneTimings3.METEOR_FALL_START) {
                // fire streaming off the underside and up past the rock, sparks and a smoke wake
                for (int i = 0; i < 4 && take(); i++) {
                    double a = RNG.nextDouble() * Mth.TWO_PI;
                    wisp(size * (0.45F + RNG.nextFloat() * 0.35F), size * 0.15F, 9, i % 2 == 0 ? M_HOT : M_MID, M_DEEP, 0.6F)
                            .setMotion(Math.cos(a) * 0.08D, 0.9D, Math.sin(a) * 0.08D)
                            .spawn(level(), x + Math.cos(a) * size * 0.8D, my - size * 0.4D, z + Math.sin(a) * size * 0.8D);
                }
                for (int i = 0; i < 3 && take(); i++) {
                    spark(0.4F, 7, M_HOT, M_MID).setMotion(RNG.nextGaussian() * 0.2D, 0.9D, RNG.nextGaussian() * 0.2D)
                            .spawn(level(), x + RNG.nextGaussian() * size * 0.5D, my, z + RNG.nextGaussian() * size * 0.5D);
                }
                if (take()) {
                    smoke(size * 1.6F, size * 0.6F, 22, 0.6F, 0x241A18, 0x0A0808).setMotion(0, 0.25D, 0)
                            .spawn(level(), x + RNG.nextGaussian() * size * 0.4D, my + size * 1.5D, z + RNG.nextGaussian() * size * 0.4D);
                }
            } else if (age % 2 == 0 && take()) {
                // embers dripping from the hovering rock
                ember(0.22F, 26, M_MID, M_DEEP).setMotion(RNG.nextGaussian() * 0.03D, -0.15D, RNG.nextGaussian() * 0.03D)
                        .setGravityStrength(0.3F)
                        .spawn(level(), x + RNG.nextGaussian() * size * 0.5D, my - size * 0.7D, z + RNG.nextGaussian() * size * 0.5D);
            }
        } else if (age < det) {
            if (once(id, 1)) {
                // landing: dust wall rolling out, sparks, real ground slabs thrown up
                for (int i = 0; i < 12 && take(); i++) {
                    float yaw = i / 12.0F * Mth.TWO_PI + RNG.nextFloat() * 0.3F;
                    smoke(2.5F + r * 0.15F, 1.0F, 30, 0.7F, M_DUST, 0x120C0A)
                            .setMotion(Mth.cos(yaw) * r * 0.08D, 0.04D, Mth.sin(yaw) * r * 0.08D).setFrictionStrength(0.9F)
                            .spawn(level(), x + Mth.cos(yaw) * 1.5D, gy + 0.8D, z + Mth.sin(yaw) * 1.5D);
                }
                for (int i = 0; i < 12 && take(); i++) {
                    float yaw = RNG.nextFloat() * Mth.TWO_PI;
                    double sp = 0.5D + RNG.nextDouble() * 0.5D;
                    spark(0.35F, 10, M_HOT, M_MID).setMotion(Mth.cos(yaw) * sp, 0.3D + RNG.nextDouble() * 0.5D, Mth.sin(yaw) * sp)
                            .setGravityStrength(0.6F).spawn(level(), x, gy + 0.5D, z);
                }
                for (int i = 0; i < 10 && take(); i++) {
                    float yaw = RNG.nextFloat() * Mth.TWO_PI;
                    double d = RNG.nextDouble() * r * 0.5D;
                    double px = x + Mth.cos(yaw) * d;
                    double pz = z + Mth.sin(yaw) * d;
                    debris(px, gy, pz, 0.3F + RNG.nextFloat() * 0.25F, 34, 1.0F)
                            .setMotion(Mth.cos(yaw) * 0.25D, 0.6D + RNG.nextDouble() * 0.4D, Mth.sin(yaw) * 0.25D)
                            .spawn(level(), px, gy + 0.4D, pz);
                }
            }
            // the buried rock heats up: embers leaking from the cracks
            for (int i = 0; i < 2 && take(); i++) {
                double a = RNG.nextDouble() * Mth.TWO_PI;
                double d = Math.sqrt(RNG.nextDouble()) * r * 0.7D;
                ember(0.2F, 20, M_HOT, M_MID).setMotion(0, 0.08D + RNG.nextDouble() * 0.06D, 0)
                        .spawn(level(), x + Math.cos(a) * d, gy + 0.15D, z + Math.sin(a) * d);
            }
        } else if (once(id, 2)) {
            // detonation: a fireball of hot wisps blooming out, embers and rock flung up
            for (int i = 0; i < 16 && take(); i++) {
                float yaw = RNG.nextFloat() * Mth.TWO_PI;
                float el = RNG.nextFloat() * 1.3F;
                double sp = r * 0.07D;
                wisp(1.6F + r * 0.14F, 0.8F, 16, i % 4 == 0 ? M_HOT : M_MID, M_DEEP, 0.5F)
                        .setMotion(Mth.cos(yaw) * Mth.cos(el) * sp, Mth.sin(el) * sp + 0.1D, Mth.sin(yaw) * Mth.cos(el) * sp)
                        .setFrictionStrength(0.85F).spawn(level(), x, gy + 1.5D, z);
            }
            for (int i = 0; i < 4 && take(); i++) {
                float yaw = RNG.nextFloat() * Mth.TWO_PI;
                double sp = 0.6D + RNG.nextDouble() * 0.5D;
                spark(0.45F, 12, M_HOT, M_MID).setMotion(Mth.cos(yaw) * sp, 0.4D + RNG.nextDouble() * 0.6D, Mth.sin(yaw) * sp)
                        .setGravityStrength(0.5F).spawn(level(), x, gy + 1.0D, z);
            }
            burstEmbers(x, gy, z, 4);
        } else if (age < det + 36) {
            // aftermath: red smoke columns and embers over the crater
            if (age % 2 == 0 && take()) {
                double a = RNG.nextDouble() * Mth.TWO_PI;
                double d = r * (0.3D + RNG.nextDouble() * 0.6D);
                smoke(3.5F, 1.5F, 34, 0.75F, M_DEEP, 0x2A0808).setMotion(0, 0.12D, 0)
                        .spawn(level(), x + Math.cos(a) * d, gy + 1.0D, z + Math.sin(a) * d);
            }
            for (int i = 0; i < 2 && take(); i++) {
                double a = RNG.nextDouble() * Mth.TWO_PI;
                double d = Math.sqrt(RNG.nextDouble()) * r * 0.8D;
                ember(0.2F, 26, i == 0 ? M_HOT : M_MID, M_DEEP).setMotion(0, 0.06D + RNG.nextDouble() * 0.06D, 0)
                        .spawn(level(), x + Math.cos(a) * d, gy + 0.1D, z + Math.sin(a) * d);
            }
        }
    }

    private static void burstEmbers(double x, double gy, double z, int n) {
        for (int i = 0; i < n && take(); i++) {
            ember(0.3F, 26, M_HOT, M_MID)
                    .setMotion(RNG.nextGaussian() * 0.08D, 0.5D + RNG.nextDouble() * 0.4D, RNG.nextGaussian() * 0.08D)
                    .spawn(level(), x, gy + 1.0D, z);
        }
    }

    // ================================================================== motifs

    /** Dust and debris pulled from a ring on the ground up into the sphere at {@code oy}. */
    private static void gather(double x, double gy, double z, double oy, float r, int n, int age) {
        for (int i = 0; i < n && take(); i++) {
            double a = RNG.nextDouble() * Mth.TWO_PI;
            double d = r * (0.6D + RNG.nextDouble() * 0.4D);
            double px = x + Math.cos(a) * d;
            double pz = z + Math.sin(a) * d;
            int life = 18;
            // inward + a tangential twist, ending at the sphere
            double tx = -Math.sin(a) * d * 0.5D;
            double tz = Math.cos(a) * d * 0.5D;
            wisp(0.24F, 0.05F, life, i % 3 == 0 ? RIM : PRIMARY, COOL, 0.8F)
                    .setMotion((x - px + tx) / life, (oy - gy) / life, (z - pz + tz) / life)
                    .setFrictionStrength(1.0F)
                    .spawn(level(), px, gy + 0.1D, pz);
        }
        if (age % 3 == 0 && take()) {
            double a = RNG.nextDouble() * Mth.TWO_PI;
            double d = r * (0.4D + RNG.nextDouble() * 0.5D);
            double px = x + Math.cos(a) * d;
            double pz = z + Math.sin(a) * d;
            int life = 22;
            debris(px, gy, pz, 0.18F + RNG.nextFloat() * 0.12F, life, 0.0F)
                    .setMotion((x - px) / life, (oy - gy) / life, (z - pz) / life)
                    .setFrictionStrength(1.0F)
                    .spawn(level(), px, gy + 0.2D, pz);
        }
    }

    /** Ink puff riding around a sphere. */
    private static void orbitInk(double x, double y, double z, float d, int age) {
        float ang = age * 0.3F + RNG.nextFloat();
        ink(d * 0.9F, d * 0.4F, 16, 0.5F)
                .setMotion(-Math.sin(ang) * 0.1D, 0.0D, Math.cos(ang) * 0.1D)
                .spawn(level(), x + Math.cos(ang) * d, y + (RNG.nextDouble() - 0.5D) * d * 0.5D, z + Math.sin(ang) * d);
    }

    /** Magenta embers climbing the light pillars of the circle (same count and radius as the sigil). */
    private static void pillarEmbers(double x, double gy, double z, float r, int age, int n) {
        int pillars = r > 4.0F ? 10 : 6;
        for (int i = 0; i < n && take(); i++) {
            int k = RNG.nextInt(pillars);
            double a = k * Mth.TWO_PI / pillars + age * 0.012D;
            double d = r * 0.92D;
            ember(0.16F, 20, k % 2 == 0 ? RIM : PRIMARY).setMotion(0, 0.12D + RNG.nextDouble() * 0.06D, 0)
                    .spawn(level(), x + Math.cos(a) * d, gy + 0.2D, z + Math.sin(a) * d);
        }
    }

    /** Implosion of the well: everything snaps into the core, then a column of embers. */
    private static void implode(double x, double gy, double z, double oy, float r) {
        for (int i = 0; i < 12 && take(); i++) {
            double a = i / 12.0D * Mth.TWO_PI;
            double d = r * 0.9D;
            double px = x + Math.cos(a) * d;
            double pz = z + Math.sin(a) * d;
            spark(0.35F, 6, i % 2 == 0 ? CORE : RIM).setMotion((x - px) * 0.25D, (oy - gy) * 0.25D, (z - pz) * 0.25D)
                    .spawn(level(), px, gy + 0.3D, pz);
        }
        for (int i = 0; i < 6 && take(); i++) {
            ember(0.25F, 18, i % 2 == 0 ? RIM : CORE).setMotion(RNG.nextGaussian() * 0.03D, 0.5D + RNG.nextDouble() * 0.4D,
                    RNG.nextGaussian() * 0.03D).spawn(level(), x, oy, z);
        }
        burst(x, gy, z, r * 0.7F, 0.6F);
    }

    /**
     * The landing / collapse burst of the reference: flash, sparks flung out, an ink ring rolling over the ground,
     * slabs of the real ground thrown up and a column of embers. {@code power} 0.5..1.5 scales the counts.
     */
    private static void burst(double x, double gy, double z, float r, float power) {
        if (take()) {
            wisp(1.2F + r * 0.35F * power, 0.0F, 8, CORE, RIM, 0.9F).spawn(level(), x, gy + 1.0D, z);
        }
        int sparks = (int) (10 * power) + 2;
        for (int i = 0; i < sparks && take(); i++) {
            double sp = 0.4D + RNG.nextDouble() * 0.4D * power;
            float yaw = RNG.nextFloat() * Mth.TWO_PI;
            float up = 0.2F + RNG.nextFloat() * 0.8F;
            spark(0.3F, 9, i % 3 == 0 ? CORE : RIM).setMotion(Mth.cos(yaw) * sp, up * sp, Mth.sin(yaw) * sp)
                    .setGravityStrength(0.6F).spawn(level(), x, gy + 0.3D, z);
        }
        int ring = (int) (8 * power) + 2;
        double out = r * 0.09D;
        for (int i = 0; i < ring && take(); i++) {
            float yaw = i / (float) ring * Mth.TWO_PI + RNG.nextFloat() * 0.3F;
            double cx = Mth.cos(yaw);
            double cz = Mth.sin(yaw);
            ink(1.0F + r * 0.12F, 0.6F, 24, 0.6F).setMotion(cx * out, 0.02D, cz * out).setFrictionStrength(0.9F)
                    .spawn(level(), x + cx * r * 0.3D, gy + 0.4D, z + cz * r * 0.3D);
        }
        int chunks = (int) (8 * power) + 2;
        for (int i = 0; i < chunks && take(); i++) {
            float yaw = RNG.nextFloat() * Mth.TWO_PI;
            double d = RNG.nextDouble() * r * 0.6D;
            double sp = 0.15D + RNG.nextDouble() * 0.25D;
            double px = x + Mth.cos(yaw) * d;
            double pz = z + Mth.sin(yaw) * d;
            debris(px, gy, pz, 0.25F + RNG.nextFloat() * 0.2F, 30, 1.0F)
                    .setMotion(Mth.cos(yaw) * sp, 0.45D + RNG.nextDouble() * 0.35D * power, Mth.sin(yaw) * sp)
                    .spawn(level(), px, gy + 0.3D, pz);
        }
        for (int i = 0; i < (int) (5 * power) + 1 && take(); i++) {
            ember(0.22F, 22, i % 2 == 0 ? RIM : WARM)
                    .setMotion(RNG.nextGaussian() * 0.04D, 0.35D + RNG.nextDouble() * 0.35D, RNG.nextGaussian() * 0.04D)
                    .spawn(level(), x + RNG.nextGaussian() * 0.3D, gy + 0.3D, z + RNG.nextGaussian() * 0.3D);
        }
    }

    private static void spiralIn(double x, double y, double z, float d, float dy, int life, float size, int c0, int c1,
                                 float alpha) {
        double a = RNG.nextDouble() * Mth.TWO_PI;
        double ox = Math.cos(a) * d;
        double oz = Math.sin(a) * d;
        wisp(size, 0.05F, life, c0, c1, alpha)
                .setMotion((-ox - Math.sin(a) * d * 0.8D) / life, -dy / life, (-oz + Math.cos(a) * d * 0.8D) / life)
                .setFrictionStrength(1.0F)
                .spawn(level(), x + ox, y + dy, z + oz);
    }

    /** One mote spiralling into a point over {@code life} ticks. */
    private static void spiralIn(double x, double y, double z, float d, float dy, int life, float size, int c) {
        double a = RNG.nextDouble() * Mth.TWO_PI;
        double ox = Math.cos(a) * d;
        double oz = Math.sin(a) * d;
        double tx = -Math.sin(a) * d * 0.6D;
        double tz = Math.cos(a) * d * 0.6D;
        wisp(size, 0.03F, life, c, COOL, 0.85F)
                .setMotion((-ox + tx) / life, -dy / life, (-oz + tz) / life)
                .setFrictionStrength(1.0F)
                .spawn(level(), x + ox, y + dy, z + oz);
    }

    // ================================================================== particle recipes

    /** Additive soft glow. */
    private static WorldParticleBuilder wisp(float s0, float s1, int life, int c0, int c1, float alpha) {
        return WorldParticleBuilder.create(LodestoneParticleRegistry.WISP_PARTICLE)
                .setColorData(color(c0, c1, 1.2F))
                .setScaleData(GenericParticleData.create(s0 * 1.5F, s1 * 1.5F).setEasing(Easing.SINE_OUT).build())
                .setTransparencyData(GenericParticleData.create(alpha, alpha * 0.7F, 0.0F)
                        .setEasing(Easing.SINE_IN, Easing.SINE_OUT).build())
                .setLifetime(Math.max(2, life + RNG.nextInt(Math.max(1, life / 4))))
                .enableNoClip();
    }

    /** Alpha-blended smoke in any colour (clouds, dust, red smoke). */
    private static WorldParticleBuilder smoke(float s0, float s1, int life, float alpha, int c0, int c1) {
        return WorldParticleBuilder.create(LodestoneParticleRegistry.SMOKE_PARTICLE)
                .setRenderType(LodestoneWorldParticleRenderType.TRANSPARENT)
                .setColorData(color(c0, c1, 1.0F))
                .setScaleData(GenericParticleData.create(s1, s0, s0 * 1.15F).setEasing(Easing.QUAD_OUT, Easing.SINE_IN).build())
                .setTransparencyData(GenericParticleData.create(0.0F, alpha, 0.0F)
                        .setEasing(Easing.SINE_OUT, Easing.SINE_IN).build())
                .setSpinData(SpinParticleData.createRandomDirection(RNG, 0.03F, 0.0F).randomSpinOffset(RNG).build())
                .setLifetime(life + RNG.nextInt(Math.max(1, life / 3)))
                .enableNoClip();
    }

    /** Dark ink smoke (alpha blended, so it darkens instead of glowing). */
    private static WorldParticleBuilder ink(float s0, float s1, int life, float alpha) {
        return WorldParticleBuilder.create(LodestoneParticleRegistry.SMOKE_PARTICLE)
                .setRenderType(LodestoneWorldParticleRenderType.TRANSPARENT)
                .setColorData(color(INK, VOID, 1.0F))
                .setScaleData(GenericParticleData.create(s1, s0, s0 * 1.2F).setEasing(Easing.QUAD_OUT, Easing.SINE_IN).build())
                .setTransparencyData(GenericParticleData.create(0.0F, alpha, 0.0F)
                        .setEasing(Easing.SINE_OUT, Easing.SINE_IN).build())
                .setSpinData(SpinParticleData.createRandomDirection(RNG, 0.05F, 0.0F).randomSpinOffset(RNG).build())
                .setLifetime(life + RNG.nextInt(Math.max(1, life / 3)))
                .enableNoClip();
    }

    /** Stretched spark that points along its motion. */
    private static WorldParticleBuilder spark(float size, int life, int c0) {
        return spark(size, life, c0, RIM);
    }

    private static WorldParticleBuilder spark(float size, int life, int c0, int c1) {
        float s = size * 1.5F;
        return WorldParticleBuilder.create(LodestoneParticleRegistry.SPARK_PARTICLE, new SparkBehaviorComponent(
                        GenericParticleData.create(s * 2.4F, 0.0F).setEasing(Easing.QUAD_IN).build()))
                .setColorData(color(c0, c1, 1.0F))
                .setScaleData(GenericParticleData.create(s * 0.35F, 0.0F).setEasing(Easing.QUAD_IN).build())
                .setTransparencyData(GenericParticleData.create(0.95F, 0.0F).setEasing(Easing.QUAD_IN).build())
                .setLifetime(life + RNG.nextInt(3))
                .setFrictionStrength(0.87F)
                .enableNoClip();
    }

    /** Small rising sparkle. */
    private static WorldParticleBuilder ember(float size, int life, int c0) {
        return ember(size, life, c0, PRIMARY);
    }

    private static WorldParticleBuilder ember(float size, int life, int c0, int c1) {
        return WorldParticleBuilder.create(LodestoneParticleRegistry.SPARKLE_PARTICLE)
                .setColorData(color(c0, c1, 1.0F))
                .setScaleData(GenericParticleData.create(size * 1.5F, 0.0F).setEasing(Easing.SINE_IN).build())
                .setTransparencyData(GenericParticleData.create(0.95F, 0.6F, 0.0F)
                        .setEasing(Easing.SINE_IN, Easing.SINE_OUT).build())
                .setLifetime(life + RNG.nextInt(Math.max(1, life / 3)))
                .setFrictionStrength(0.97F)
                .enableNoClip();
    }

    private static WorldParticleBuilder twinkle(float size, int life, int c0) {
        return WorldParticleBuilder.create(LodestoneParticleRegistry.TWINKLE_PARTICLE)
                .setColorData(color(c0, RIM, 1.0F))
                .setScaleData(GenericParticleData.create(size * 1.5F, 0.0F).setEasing(Easing.SINE_IN).build())
                .setTransparencyData(GenericParticleData.create(1.0F, 0.0F).build())
                .setSpinData(SpinParticleData.createRandomDirection(RNG, 0.2F, 0.0F).build())
                .setLifetime(life)
                .enableNoClip();
    }

    /** A chunk of the actual ground block (falls back to blackstone), tinted toward violet. */
    private static WorldParticleBuilder debris(double x, double gy, double z, float size, int life, float gravity) {
        ClientLevel level = level();
        BlockPos pos = BlockPos.containing(x, gy - 0.2D, z);
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) {
            state = Blocks.BLACKSTONE.defaultBlockState();
        }
        return WorldParticleBuilder.create(new LodestoneTerrainParticleOptions(LodestoneParticleRegistry.TERRAIN_PARTICLE,
                        state, pos))
                .setColorData(color(0xB8A8C8, 0x8070A0, 1.0F))
                .setScaleData(GenericParticleData.create(size, size * 0.8F).build())
                .setTransparencyData(GenericParticleData.create(1.0F, 1.0F, 0.0F)
                        .setEasing(Easing.LINEAR, Easing.QUAD_IN).build())
                .setSpinData(SpinParticleData.createRandomDirection(RNG, 0.25F, 0.05F).randomSpinOffset(RNG).build())
                .setLifetime(life + RNG.nextInt(8))
                .setGravityStrength(gravity)
                .enableNoClip();
    }

    private static ColorParticleData color(int c0, int c1, float coefficient) {
        return ColorParticleData.create(((c0 >> 16) & 0xFF) / 255.0F, ((c0 >> 8) & 0xFF) / 255.0F, (c0 & 0xFF) / 255.0F,
                        ((c1 >> 16) & 0xFF) / 255.0F, ((c1 >> 8) & 0xFF) / 255.0F, (c1 & 0xFF) / 255.0F)
                .setCoefficient(coefficient).setEasing(Easing.SINE_IN_OUT).build();
    }

    // ================================================================== budget

    private static boolean begin(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return false;
        }
        if (mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z) > MAX_DIST * MAX_DIST) {
            return false;
        }
        long now = level.getGameTime();
        if (now != budgetTick) {
            budgetTick = now;
            budget = TICK_BUDGET;
        }
        callLeft = PER_CALL;
        return budget > 0;
    }

    private static boolean take() {
        if (callLeft <= 0 || budget <= 0) {
            return false;
        }
        callLeft--;
        budget--;
        return true;
    }

    /** True the first time it is asked for this entity and bit. */
    private static boolean once(int id, int bit) {
        for (int i = 0; i < ONCE_ID.length; i++) {
            if (ONCE_ID[i] == id) {
                if ((ONCE_MASK[i] & bit) != 0) {
                    return false;
                }
                ONCE_MASK[i] |= bit;
                return true;
            }
        }
        ONCE_ID[onceNext] = id;
        ONCE_MASK[onceNext] = bit;
        onceNext = (onceNext + 1) % ONCE_ID.length;
        return true;
    }

    static void clear() {
        java.util.Arrays.fill(ONCE_ID, 0);
        java.util.Arrays.fill(ONCE_MASK, 0);
    }

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }
}
