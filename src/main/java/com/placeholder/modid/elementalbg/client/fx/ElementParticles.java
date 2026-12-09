package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.client.fx.photon.PhotonFx;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import net.minecraftforge.fml.ModList;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.RegistryObject;
import team.lodestar.lodestone.registry.common.particle.LodestoneParticleRegistry;
import team.lodestar.lodestone.systems.easing.Easing;
import team.lodestar.lodestone.systems.particle.builder.WorldParticleBuilder;
import team.lodestar.lodestone.systems.particle.data.GenericParticleData;
import team.lodestar.lodestone.systems.particle.data.color.ColorParticleData;
import team.lodestar.lodestone.systems.particle.data.spin.SpinParticleData;
import team.lodestar.lodestone.systems.particle.render_types.LodestoneWorldParticleRenderType;
import team.lodestar.lodestone.systems.particle.world.behaviors.components.SparkBehaviorComponent;
import team.lodestar.lodestone.systems.particle.world.type.LodestoneWorldParticleType;

/**
 * Glowing per-element particles through <b>Lodestone</b> (wisps, sparks, stars, twinkles, smoke), layered on
 * top of the in-house mesh VFX so every element has living motes in all three stages: charge, release and hit,
 * plus trails behind projectiles and ambience inside zones.
 * <p>
 * Each element's {@link ElementStyle} decides the look: its colours and its {@link ElementStyle.Motion}
 * (fire rises, water falls, leaves flutter, lightning crackles as sparks, stars orbit, shadows drift as dark
 * smoke, gravity and void collapse inward).
 * <p>
 * Budgets (client only, nothing here touches the server):
 * <ul>
 *     <li>at most {@link #MAX_PER_CALL} (15) particles per effect per tick,</li>
 *     <li>nothing spawns farther than {@link #MAX_DIST} (96) blocks from the camera,</li>
 *     <li>a global per-tick budget ({@link #TICK_BUDGET}) shared by all effects,</li>
 *     <li>vanilla particle settings ("Decreased"/"Minimal") still thin them out because spawns go through
 *     {@code level.addParticle} without forcing.</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public final class ElementParticles {
    static final int MAX_PER_CALL = 15;
    /** Global size multiplier: Lodestone sprites are soft and read small next to the mesh VFX. */
    private static final float SIZE = 1.5F;
    private static final double MAX_DIST = 96.0D;
    private static final int TICK_BUDGET = 120;
    private static final RandomSource RNG = RandomSource.create();

    private static int budget = TICK_BUDGET;
    private static long budgetTick = Long.MIN_VALUE;

    private ElementParticles() {
    }

    // ================================================================== 0.8.0: Photon switch

    private static Boolean photonLoaded;

    /**
     * True when the element particles go through Photon ({@link PhotonFx}) instead of the Lodestone code below.
     * Photon is a required client dependency since 0.8.0; the Lodestone path stays as a fallback
     * (config {@code vfx.usePhoton = false}).
     */
    static boolean photon() {
        if (photonLoaded == null) {
            photonLoaded = ModList.get().isLoaded("photon");
        }
        return photonLoaded && ElementalBGConfig.USE_PHOTON.get();
    }

    /** Charge with an owner id so Photon can keep one anchored emitter per caster. */
    static void charge(int casterId, ElementStyle st, double x, double y, double z, boolean ultimate, int age) {
        if (GravityParticles.is(st)) {
            GravityParticles.charge(x, y, z, ultimate, age);
            return;
        }
        if (photon()) {
            PhotonFx.charge(casterId, st, x, y, z, ultimate);
        } else {
            charge(st, x, y, z, ultimate, age);
        }
    }

    /** Trail with the projectile id (one anchored Photon emitter per projectile). */
    static void trail(int entityId, ElementStyle st, double x, double y, double z, Vec3 velocity, boolean big) {
        if (GravityParticles.is(st)) {
            ClientLevel lv = level();
            GravityParticles.trail(x, y, z, velocity, big, lv == null ? 0 : (int) lv.getGameTime());
            return;
        }
        if (photon()) {
            PhotonFx.trail(entityId, st, x, y, z, big);
        } else {
            trail(st, x, y, z, velocity, big);
        }
    }

    /** Zone ambience with the zone id (one anchored Photon emitter per zone). */
    static void zone(int entityId, ElementStyle st, double x, double y, double z, float radius) {
        if (photon()) {
            PhotonFx.zone(entityId, st, x, y, z, radius);
        } else {
            zone(st, x, y, z, radius);
        }
    }

    static void tick() {
        if (photonLoaded != null && photonLoaded) {
            PhotonFx.tick();
        }
    }

    static void clear() {
        GravityParticles.clear();
        if (photonLoaded != null && photonLoaded) {
            PhotonFx.clear();
        }
    }

    // ================================================================== stages

    /** Motes converging into the caster's hands while a spell charges. Called once per client tick. */
    static void charge(ElementStyle st, double x, double y, double z, boolean ultimate, int age) {
        if (!begin(x, y, z)) {
            return;
        }
        int n = ultimate ? 4 : 2;
        float radius = ultimate ? 2.6F : 1.4F;
        int life = ultimate ? 10 : 7;
        for (int i = 0; i < n && take(); i++) {
            float yaw = RNG.nextFloat() * Mth.TWO_PI;
            float pitch = (RNG.nextFloat() - 0.5F) * Mth.PI * 0.8F;
            float r = radius * (0.7F + RNG.nextFloat() * 0.3F);
            double ox = Mth.cos(yaw) * Mth.cos(pitch) * r;
            double oy = Mth.sin(pitch) * r;
            double oz = Mth.sin(yaw) * Mth.cos(pitch) * r;
            mote(st, true, 0.16F, 0.04F, 0.85F, life)
                    .setMotion(-ox / life, -oy / life, -oz / life)
                    .spawn(level(), x + ox, y + oy, z + oz);
        }
        if (age % (ultimate ? 2 : 4) == 0 && take()) {
            glow(st, st.core, st.main, ultimate ? 0.7F : 0.4F, 0.0F, 0.55F, 5).spawn(level(), x, y, z);
        }
        if (st.lightning && age % 2 == 0 && take()) {
            spark(st, 0.18F, 4).setMotion(RNG.nextGaussian() * 0.15D, RNG.nextGaussian() * 0.15D,
                    RNG.nextGaussian() * 0.15D).spawn(level(), x, y, z);
        }
    }

    /** Release: a cone of sparks along the aim plus a bright flash; ultimates burst all around. */
    static void release(ElementStyle st, double x, double y, double z, Vec3 look, boolean ultimate) {
        if (GravityParticles.is(st)) {
            GravityParticles.release(x, y, z, look, ultimate);
            return;
        }
        if (photon()) {
            PhotonFx.release(st, x, y, z, look, ultimate);
            return;
        }
        if (!begin(x, y, z)) {
            return;
        }
        if (take()) {
            glow(st, st.core, st.main, ultimate ? 2.4F : 0.9F, 0.0F, 0.9F, ultimate ? 8 : 5).spawn(level(), x, y, z);
        }
        int n = ultimate ? 12 : 9;
        for (int i = 0; i < n && take(); i++) {
            double vx;
            double vy;
            double vz;
            if (ultimate) {
                float yaw = (i / (float) n) * Mth.TWO_PI + RNG.nextFloat() * 0.3F;
                double sp = 0.55D + RNG.nextDouble() * 0.35D;
                vx = Mth.cos(yaw) * sp;
                vy = 0.08D + RNG.nextDouble() * 0.25D;
                vz = Mth.sin(yaw) * sp;
            } else {
                double sp = 0.45D + RNG.nextDouble() * 0.45D;
                vx = (look.x + RNG.nextGaussian() * 0.22D) * sp;
                vy = (look.y + RNG.nextGaussian() * 0.22D) * sp;
                vz = (look.z + RNG.nextGaussian() * 0.22D) * sp;
            }
            spark(st, ultimate ? 0.32F : 0.22F, ultimate ? 10 : 7).setMotion(vx, vy, vz).spawn(level(), x, y, z);
        }
        if (ultimate) {
            motes(st, x, y, z, 1.2F, 2);
        }
    }

    /** Impact: flash, radial sparks, an expanding ground ring and element motes. */
    static void impact(ElementStyle st, double x, double y, double z, float radius, boolean big) {
        if (GravityParticles.is(st)) {
            GravityParticles.impact(x, y, z, radius, big);
            return;
        }
        if (photon()) {
            PhotonFx.impact(st, x, y, z, radius, big);
            return;
        }
        if (!begin(x, y, z)) {
            return;
        }
        float r = Mth.clamp(radius, 1.0F, 8.0F);
        if (take()) {
            glow(st, st.core, st.main, big ? 1.4F + r * 0.35F : 1.0F, 0.0F, 0.95F, big ? 9 : 6)
                    .spawn(level(), x, y + 0.2D, z);
        }
        int sparks = big ? 6 : 5;
        for (int i = 0; i < sparks && take(); i++) {
            double sp = 0.35D + RNG.nextDouble() * 0.35D * (big ? 1.6D : 1.0D);
            float yaw = RNG.nextFloat() * Mth.TWO_PI;
            float up = 0.15F + RNG.nextFloat() * 0.7F;
            spark(st, big ? 0.3F : 0.22F, 8).setMotion(Mth.cos(yaw) * sp, up * sp, Mth.sin(yaw) * sp)
                    .setGravityStrength(0.6F).spawn(level(), x, y + 0.1D, z);
        }
        if (big) {
            int ring = 7;
            double sp = r * 0.11D;
            for (int i = 0; i < ring && take(); i++) {
                float yaw = (i / (float) ring) * Mth.TWO_PI;
                double cx = Mth.cos(yaw);
                double cz = Mth.sin(yaw);
                mote(st, false, 0.5F, 0.15F, 0.75F, 10).setMotion(cx * sp, 0.01D, cz * sp)
                        .setFrictionStrength(0.86F).spawn(level(), x + cx * 0.4D, y + 0.15D, z + cz * 0.4D);
            }
        } else {
            motes(st, x, y + 0.3D, z, 0.6F, 4);
        }
        if (st.smoke && take()) {
            smoke(st, big ? 1.6F : 0.9F, big ? 22 : 14).setMotion(0, 0.03D, 0).spawn(level(), x, y + 0.4D, z);
        }
    }

    /** Hit: a few motes bursting from the struck body. */
    static void hit(ElementStyle st, double x, double y, double z, float height) {
        if (GravityParticles.is(st)) {
            GravityParticles.hit(x, y, z, height);
            return;
        }
        if (photon()) {
            PhotonFx.hit(st, x, y, z, height);
            return;
        }
        if (!begin(x, y, z)) {
            return;
        }
        float h = Math.max(0.6F, height);
        for (int i = 0; i < 5 && take(); i++) {
            double oy = (RNG.nextDouble() - 0.5D) * h * 0.8D;
            mote(st, false, 0.2F, 0.03F, 0.9F, 8)
                    .setMotion(RNG.nextGaussian() * 0.12D, 0.06D + RNG.nextDouble() * 0.08D, RNG.nextGaussian() * 0.12D)
                    .spawn(level(), x, y + oy, z);
        }
    }

    /** Projectile trail: two motes per tick shed behind the projectile. */
    static void trail(ElementStyle st, double x, double y, double z, Vec3 velocity, boolean big) {
        if (!begin(x, y, z)) {
            return;
        }
        int n = big ? 3 : 2;
        for (int i = 0; i < n && take(); i++) {
            double t = RNG.nextDouble();
            double px = x - velocity.x * t;
            double py = y - velocity.y * t;
            double pz = z - velocity.z * t;
            mote(st, false, big ? 0.3F : 0.18F, 0.0F, 0.8F, big ? 14 : 10)
                    .setMotion(velocity.x * 0.05D + RNG.nextGaussian() * 0.02D,
                            velocity.y * 0.05D + RNG.nextGaussian() * 0.02D,
                            velocity.z * 0.05D + RNG.nextGaussian() * 0.02D)
                    .spawn(level(), px, py, pz);
        }
        if (st.lightning && take()) {
            spark(st, 0.2F, 4).setMotion(RNG.nextGaussian() * 0.2D, RNG.nextGaussian() * 0.2D,
                    RNG.nextGaussian() * 0.2D).spawn(level(), x, y, z);
        }
    }

    /** Zone ambience: motes rising/falling inside the area, collapsing inward for gravity and void. */
    static void zone(ElementStyle st, double x, double y, double z, float radius) {
        if (!begin(x, y, z)) {
            return;
        }
        float r = Mth.clamp(radius, 1.0F, 12.0F);
        int n = r > 5.0F ? 3 : 2;
        for (int i = 0; i < n && take(); i++) {
            float yaw = RNG.nextFloat() * Mth.TWO_PI;
            double d = Math.sqrt(RNG.nextDouble()) * r;
            double px = x + Mth.cos(yaw) * d;
            double pz = z + Mth.sin(yaw) * d;
            double py = y + 0.1D + RNG.nextDouble() * 0.6D;
            double vx = 0.0D;
            double vy = 0.04D;
            double vz = 0.0D;
            switch (st.motion) {
                case SINK -> {
                    vx = (x - px) * 0.06D;
                    vz = (z - pz) * 0.06D;
                    vy = 0.02D;
                }
                case SWIRL, ORBIT -> {
                    vx = -Mth.sin(yaw) * 0.12D;
                    vz = Mth.cos(yaw) * 0.12D;
                    vy = 0.05D;
                }
                case FALL -> {
                    py = y + 1.5D + RNG.nextDouble() * 2.0D;
                    vy = -0.05D;
                }
                case FLUTTER -> {
                    py = y + 1.0D + RNG.nextDouble() * 1.5D;
                    vy = -0.02D;
                    vx = RNG.nextGaussian() * 0.03D;
                    vz = RNG.nextGaussian() * 0.03D;
                }
                default -> {
                }
            }
            mote(st, false, 0.26F, 0.05F, 0.75F, 18).setMotion(vx, vy, vz).spawn(level(), px, py, pz);
        }
    }

    /** Chain arc: sparks strung along the line between two bodies. */
    static void chain(ElementStyle st, double ax, double ay, double az, double bx, double by, double bz) {
        if (GravityParticles.is(st)) {
            GravityParticles.chain(ax, ay, az, bx, by, bz);
            return;
        }
        if (photon()) {
            PhotonFx.chain(st, ax, ay, az, bx, by, bz);
            return;
        }
        if (!begin(ax, ay, az)) {
            return;
        }
        for (int i = 0; i < 6 && take(); i++) {
            double t = (i + RNG.nextDouble()) / 6.0D;
            spark(st, 0.2F, 5).setMotion(RNG.nextGaussian() * 0.12D, RNG.nextGaussian() * 0.12D,
                    RNG.nextGaussian() * 0.12D).spawn(level(), Mth.lerp(t, ax, bx), Mth.lerp(t, ay, by),
                    Mth.lerp(t, az, bz));
        }
    }

    // ================================================================== element motes

    /** Element-flavoured motes thrown out from a point. */
    private static void motes(ElementStyle st, double x, double y, double z, float spread, int n) {
        for (int i = 0; i < n && take(); i++) {
            mote(st, false, 0.28F, 0.04F, 0.85F, 14)
                    .setMotion(RNG.nextGaussian() * 0.08D * spread, 0.05D + RNG.nextDouble() * 0.1D,
                            RNG.nextGaussian() * 0.08D * spread)
                    .spawn(level(), x + RNG.nextGaussian() * 0.25D * spread, y, z + RNG.nextGaussian() * 0.25D * spread);
        }
    }

    /**
     * The element's signature mote: particle type, gravity and spin come from its motion style.
     * {@code plain} keeps the motion untouched (charge motes must reach the hands exactly).
     */
    private static WorldParticleBuilder mote(ElementStyle st, boolean plain, float s0, float s1, float alpha, int life) {
        RegistryObject<LodestoneWorldParticleType> type;
        float gravity = 0.0F;
        float friction = 0.96F;
        switch (st.motion) {
            case RISE -> {
                type = LodestoneParticleRegistry.WISP_PARTICLE;
                gravity = -0.18F;
            }
            case FALL -> {
                type = LodestoneParticleRegistry.SPARKLE_PARTICLE;
                gravity = 0.45F;
            }
            case FLUTTER -> {
                type = LodestoneParticleRegistry.TWINKLE_PARTICLE;
                gravity = 0.06F;
                friction = 0.9F;
            }
            case JITTER -> type = LodestoneParticleRegistry.TWINKLE_PARTICLE;
            case ORBIT -> type = LodestoneParticleRegistry.STAR_PARTICLE;
            case DRIFT -> type = st.dark ? LodestoneParticleRegistry.SMOKE_PARTICLE : LodestoneParticleRegistry.WISP_PARTICLE;
            case SINK, SWIRL -> type = LodestoneParticleRegistry.WISP_PARTICLE;
            default -> type = LodestoneParticleRegistry.WISP_PARTICLE;
        }
        int c0 = RNG.nextInt(3) == 0 ? st.accent : st.core;
        WorldParticleBuilder b = glow(st, c0, st.main, s0, s1, alpha, life + RNG.nextInt(Math.max(1, life / 3)), type);
        if (!plain) {
            b.setGravityStrength(gravity).setFrictionStrength(friction);
        }
        if (type == LodestoneParticleRegistry.STAR_PARTICLE || type == LodestoneParticleRegistry.TWINKLE_PARTICLE) {
            b.setSpinData(SpinParticleData.createRandomDirection(RNG, 0.2F, 0.0F).randomSpinOffset(RNG).build());
        }
        if (st.dark && type == LodestoneParticleRegistry.SMOKE_PARTICLE) {
            b.setRenderType(LodestoneWorldParticleRenderType.TRANSPARENT)
                    .setColorData(color(st.shadow, st.main, 1.0F));
        }
        return b;
    }

    private static WorldParticleBuilder glow(ElementStyle st, int c0, int c1, float s0, float s1, float alpha, int life) {
        return glow(st, c0, c1, s0, s1, alpha, life, LodestoneParticleRegistry.WISP_PARTICLE);
    }

    private static WorldParticleBuilder glow(ElementStyle st, int c0, int c1, float s0, float s1, float alpha, int life,
                                             RegistryObject<LodestoneWorldParticleType> type) {
        // bright styles wash out under additive blending in daylight: tone them with the style's glow factor
        float a = alpha * Mth.clamp(st.glow, 0.75F, 1.0F);
        return WorldParticleBuilder.create(type)
                .setColorData(color(c0, c1, 1.3F))
                .setScaleData(GenericParticleData.create(s0 * SIZE, s1 * SIZE).setEasing(Easing.SINE_OUT).build())
                .setTransparencyData(GenericParticleData.create(a, a * 0.7F, 0.0F)
                        .setEasing(Easing.SINE_IN, Easing.SINE_OUT).build())
                .setLifetime(Math.max(2, life))
                .enableNoClip();
    }

    private static WorldParticleBuilder spark(ElementStyle st, float rawSize, int life) {
        float size = rawSize * SIZE;
        int c0 = RNG.nextBoolean() ? st.core : st.accent;
        return WorldParticleBuilder.create(LodestoneParticleRegistry.SPARK_PARTICLE, new SparkBehaviorComponent(
                        GenericParticleData.create(size * 2.2F, 0.0F).setEasing(Easing.QUAD_IN).build()))
                .setColorData(color(c0, st.main, 1.0F))
                .setScaleData(GenericParticleData.create(size * 0.35F, 0.0F).setEasing(Easing.QUAD_IN).build())
                .setTransparencyData(GenericParticleData.create(0.95F, 0.0F).setEasing(Easing.QUAD_IN).build())
                .setLifetime(life + RNG.nextInt(3))
                .setFrictionStrength(0.86F)
                .enableNoClip();
    }

    private static WorldParticleBuilder smoke(ElementStyle st, float size, int life) {
        boolean dark = st.dark;
        WorldParticleBuilder b = WorldParticleBuilder.create(LodestoneParticleRegistry.SMOKE_PARTICLE)
                .setColorData(color(dark ? st.shadow : st.accent, dark ? 0x000000 : st.shadow, 1.0F))
                .setScaleData(GenericParticleData.create(size * 0.4F, size).setEasing(Easing.QUAD_OUT).build())
                .setTransparencyData(GenericParticleData.create(0.0F, dark ? 0.55F : 0.3F, 0.0F)
                        .setEasing(Easing.SINE_OUT, Easing.SINE_IN).build())
                .setSpinData(SpinParticleData.createRandomDirection(RNG, 0.04F, 0.0F).randomSpinOffset(RNG).build())
                .setLifetime(life)
                .enableNoClip();
        return dark ? b.setRenderType(LodestoneWorldParticleRenderType.TRANSPARENT) : b;
    }

    private static ColorParticleData color(int c0, int c1, float coefficient) {
        return ColorParticleData.create(r(c0), g(c0), b(c0), r(c1), g(c1), b(c1))
                .setCoefficient(coefficient).setEasing(Easing.SINE_IN_OUT).build();
    }

    private static float r(int rgb) {
        return ((rgb >> 16) & 0xFF) / 255.0F;
    }

    private static float g(int rgb) {
        return ((rgb >> 8) & 0xFF) / 255.0F;
    }

    private static float b(int rgb) {
        return (rgb & 0xFF) / 255.0F;
    }

    // ================================================================== budget

    private static int callLeft;

    /** Starts one effect: distance check and the per-call cap. */
    private static boolean begin(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return false;
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        if (camera.getPosition().distanceToSqr(x, y, z) > MAX_DIST * MAX_DIST) {
            return false;
        }
        long now = level.getGameTime();
        if (now != budgetTick) {
            budgetTick = now;
            budget = TICK_BUDGET;
        }
        callLeft = MAX_PER_CALL;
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

    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }
}
