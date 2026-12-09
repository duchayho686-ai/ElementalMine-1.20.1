package com.placeholder.modid.elementalbg.client.fx.photon;

import com.lowdragmc.lowdraglib.utils.GradientColor;
import com.lowdragmc.photon.client.gameobject.emitter.data.EmissionSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.RendererSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.VelocityOverLifetimeSetting;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.BlendMode;
import com.lowdragmc.photon.client.gameobject.emitter.data.material.TextureMaterial;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.NumberFunction3;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.RandomConstant;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.color.Gradient;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.curve.Curve;
import com.lowdragmc.photon.client.gameobject.emitter.data.number.curve.ECBCurves;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Box;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Circle;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Cone;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Dot;
import com.lowdragmc.photon.client.gameobject.emitter.data.shape.Sphere;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleConfig;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.mojang.blaze3d.platform.GlStateManager;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the Photon emitter templates for each element and stage, in code (no editor .fx files needed), and
 * caches them. {@link PhotonFx} plays a template by {@code shallowCopy()}, which shares the configuration, so a
 * cast costs a few small objects and no rebuilding.
 * <p>
 * Every element reads its colours (core, main, accent, shadow) and its motion from {@link ElementStyle}, so
 * fire embers rise, water drops fall, leaves flutter in noise, lightning sparks jitter as stars, spirits and
 * stars orbit, shadows drift as dark smoke and gravity / void motes collapse inward.
 * <p>
 * Particle caps: every burst and every per-tick emission rate stays at 15 or below, and every template has a
 * small {@code maxParticles} so a single emitter can never grow unbounded.
 */
@OnlyIn(Dist.CLIENT)
final class PhotonRecipes {
    enum Stage {
        CHARGE, CHARGE_ULT, RELEASE, RELEASE_ULT, IMPACT, IMPACT_BIG, HIT, TRAIL, TRAIL_BIG, ZONE, CHAIN
    }

    private static final Map<String, List<ParticleEmitter>> CACHE = new HashMap<>();

    private PhotonRecipes() {
    }

    static List<ParticleEmitter> get(ElementStyle st, Stage stage) {
        return get(st, stage, 0);
    }

    /**
     * {@code variant} is a size bucket for stages whose shape depends on the source: the zone radius in whole
     * blocks (1..12) or the chain length in whole blocks (1..24). Scaling the emitter instead would also blow up
     * the particle sprites.
     */
    static List<ParticleEmitter> get(ElementStyle st, Stage stage, int variant) {
        boolean shaders = shaderPackInUse();
        if (shaders != lastShaderPack) {
            // 0.8.1: a shader pack was switched on or off (Oculus): rebuild templates with/without bloom
            lastShaderPack = shaders;
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(st.id + "/" + stage.name() + "/" + variant, k -> build(st, stage, variant));
    }

    private static boolean lastShaderPack;

    /** True while Oculus/Iris renders with a shader pack. Never throws, false without a shader mod. */
    static boolean shaderPackInUse() {
        try {
            return com.lowdragmc.photon.Photon.isUsingShaderPack();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 0.8.1: Photon's bloom pass is skipped while a shader pack is active. Under Oculus + a shader pack
     * (tested with Complementary Reimagined) the bloom composite washed the whole screen white whenever
     * a spell was on screen; shader packs add their own bloom anyway.
     */
    static boolean bloomEnabled() {
        return ElementalBGConfig.PHOTON_BLOOM.get() && !shaderPackInUse();
    }

    /** Called when the bloom option changes so templates are rebuilt with the new setting. */
    static void invalidate() {
        CACHE.clear();
    }

    private static List<ParticleEmitter> build(ElementStyle st, Stage stage, int variant) {
        List<ParticleEmitter> out = new ArrayList<>(4);
        switch (stage) {
            case CHARGE -> charge(out, st, false);
            case CHARGE_ULT -> charge(out, st, true);
            case RELEASE -> release(out, st);
            case RELEASE_ULT -> releaseUltimate(out, st);
            case IMPACT -> impact(out, st, false);
            case IMPACT_BIG -> impact(out, st, true);
            case HIT -> hit(out, st);
            case TRAIL -> trail(out, st, false);
            case TRAIL_BIG -> trail(out, st, true);
            case ZONE -> zone(out, st, Math.max(1, variant));
            case CHAIN -> chain(out, st, Math.max(1, variant));
        }
        return out;
    }

    // ================================================================== stages

    private static void charge(List<ParticleEmitter> out, ElementStyle st, boolean ult) {
        float radius = ult ? 2.6F : 1.4F;
        int life = ult ? 12 : 8;
        // motes pulled in from a shell around the hands (local space: they follow the caster)
        ParticleEmitter motes = emitter(st, moteTexture(st), additiveMotes(st), true, 60);
        ParticleConfig c = motes.config;
        loop(c);
        Sphere shell = new Sphere();
        shell.setRadius(radius);
        shell.setRadiusThickness(0.2F);
        c.shape.setShape(shell);
        c.setStartLifetime(constant(life));
        // shape velocity is 0.05 * speed blocks/tick outward; negative speed pulls inward to reach the centre
        c.setStartSpeed(constant(-(radius / life) / 0.05F));
        c.setStartSize(size(ult ? 0.16F : 0.12F, ult ? 0.26F : 0.2F));
        rate(c, ult ? 6.0F : 3.0F);
        fadeColor(c, st.core, st.main, st.accent);
        sizeCurve(c, 0.4F, 1.0F, 0.2F);
        out.add(motes);

        // pulsing core glow in the hands
        ParticleEmitter core = emitter(st, PhotonFx.tex("glow"), true, true, 6);
        c = core.config;
        loop(c);
        c.shape.setShape(new Dot());
        c.setStartLifetime(constant(6));
        c.setStartSpeed(constant(0));
        c.setStartSize(size(ult ? 0.9F : 0.5F, ult ? 1.05F : 0.6F));
        rate(c, 0.5F);
        fadeColor(c, hot(st), st.core, st.main);
        sizeCurve(c, 0.6F, 1.0F, 0.0F);
        out.add(core);

        if (ult) {
            // rune ring flat on the ground under the caster (anchor sits at hand height, about 1.2 above feet)
            ParticleEmitter ring = emitter(st, PhotonFx.tex("ring"), true, true, 4);
            c = ring.config;
            loop(c);
            c.shape.setShape(new Dot());
            c.shape.setPosition(new NumberFunction3(0, -1.15F, 0));
            c.renderer.setRenderMode(RendererSetting.Particle.Mode.Horizontal);
            c.setStartLifetime(constant(10));
            c.setStartSpeed(constant(0));
            c.setStartSize(size(2.4F, 2.4F));
            rate(c, 0.34F);
            fadeColor(c, st.main, st.core, st.accent);
            sizeCurve(c, 0.85F, 1.25F, 1.4F);
            out.add(ring);
        }
        if (st.lightning) {
            ParticleEmitter sparks = emitter(st, PhotonFx.tex("star"), true, true, 12);
            c = sparks.config;
            loop(c);
            Sphere s = new Sphere();
            s.setRadius(0.35F);
            c.shape.setShape(s);
            c.setStartLifetime(random(3, 5));
            c.setStartSpeed(random(4.0F, 9.0F));
            c.setStartSize(size(0.15F, 0.28F));
            rate(c, 1.0F);
            fadeColor(c, hot(st), st.core, st.accent);
            out.add(sparks);
        }
    }

    private static void release(List<ParticleEmitter> out, ElementStyle st) {
        out.add(flash(st, 0.9F, 5));
        // cone of streaking sparks along the aim (+Y is rotated to the look vector by PhotonFx)
        ParticleEmitter sparks = emitter(st, PhotonFx.tex("spark"), true, true, 20);
        ParticleConfig c = sparks.config;
        once(c, 4);
        world(c);
        Cone cone = new Cone();
        cone.setAngle(18.0F);
        cone.setRadius(0.12F);
        c.shape.setShape(cone);
        c.setStartLifetime(random(6, 9));
        c.setStartSpeed(random(9.0F, 17.0F));
        c.setStartSize(size(0.08F, 0.14F));
        burst(c, 7);
        drag(c, 0.86F, 0.0F);
        fadeColor(c, hot(st), st.core, st.main);
        sizeCurve(c, 1.0F, 0.8F, 0.0F);
        trails(c, st, 0.5F);
        out.add(sparks);
        out.add(motes(st, 5, 0.35F, 10, 14, 0.18F, 0.28F));
    }

    private static void releaseUltimate(List<ParticleEmitter> out, ElementStyle st) {
        out.add(flash(st, 2.4F, 8));
        // horizontal ring of streaks bursting outward
        ParticleEmitter burst = emitter(st, PhotonFx.tex("spark"), true, true, 30);
        ParticleConfig c = burst.config;
        once(c, 4);
        world(c);
        Circle circle = new Circle();
        circle.setRadius(0.4F);
        circle.setRadiusThickness(0.0F);
        c.shape.setShape(circle);
        c.setStartLifetime(random(9, 12));
        c.setStartSpeed(random(12.0F, 18.0F));
        c.setStartSize(size(0.12F, 0.2F));
        burst(c, 14);
        drag(c, 0.9F, 0.0F);
        fadeColor(c, hot(st), st.core, st.main);
        sizeCurve(c, 1.0F, 0.9F, 0.0F);
        trails(c, st, 0.45F);
        out.add(burst);
        out.add(shockwave(st, 0.6F, 7.0F, 14));
        out.add(motes(st, 10, 1.2F, 14, 22, 0.25F, 0.4F));
        if (st.smoke) {
            out.add(smoke(st, 4, 1.4F, 2.6F, 26));
        }
    }

    private static void impact(List<ParticleEmitter> out, ElementStyle st, boolean big) {
        out.add(flash(st, big ? 1.8F : 1.0F, big ? 9 : 6));
        ParticleEmitter sparks = emitter(st, PhotonFx.tex("spark"), true, true, 30);
        ParticleConfig c = sparks.config;
        once(c, 4);
        world(c);
        Sphere hemi = new Sphere();
        hemi.setRadius(0.25F);
        c.shape.setShape(hemi);
        c.setStartLifetime(random(8, 12));
        c.setStartSpeed(random(6.0F, big ? 16.0F : 11.0F));
        c.setStartSize(size(0.08F, big ? 0.16F : 0.12F));
        burst(c, big ? 7 : 5);
        drag(c, 0.9F, 0.55F);
        fadeColor(c, hot(st), st.core, st.main);
        sizeCurve(c, 1.0F, 0.8F, 0.0F);
        trails(c, st, 0.5F);
        out.add(sparks);
        out.add(shockwave(st, big ? 0.6F : 0.3F, big ? 4.5F : 1.8F, big ? 12 : 7));
        out.add(motes(st, big ? 9 : 5, big ? 0.8F : 0.45F, 14, 22, 0.2F, 0.34F));
        if (st.smoke) {
            out.add(smoke(st, big ? 4 : 2, big ? 1.0F : 0.6F, big ? 2.0F : 1.2F, big ? 24 : 16));
        }
    }

    private static void hit(List<ParticleEmitter> out, ElementStyle st) {
        out.add(flash(st, 0.45F, 4));
        out.add(motes(st, 6, 0.35F, 8, 12, 0.14F, 0.22F));
    }

    private static void trail(List<ParticleEmitter> out, ElementStyle st, boolean big) {
        ParticleEmitter motes = emitter(st, moteTexture(st), additiveMotes(st), true, big ? 50 : 34);
        ParticleConfig c = motes.config;
        loop(c);
        world(c);
        Sphere s = new Sphere();
        s.setRadius(big ? 0.35F : 0.15F);
        c.shape.setShape(s);
        c.setStartLifetime(random(big ? 12 : 8, big ? 16 : 12));
        c.setStartSpeed(random(0.5F, 2.0F));
        c.setStartSize(size(big ? 0.2F : 0.12F, big ? 0.32F : 0.2F));
        rate(c, big ? 3.0F : 2.0F);
        fadeColor(c, st.core, st.main, st.accent);
        sizeCurve(c, 1.0F, 0.7F, 0.0F);
        motion(c, st, 0.5F);
        out.add(motes);
        if (st.lightning) {
            ParticleEmitter sparks = emitter(st, PhotonFx.tex("star"), true, true, 8);
            c = sparks.config;
            loop(c);
            world(c);
            c.shape.setShape(new Dot());
            c.setStartLifetime(random(3, 5));
            c.setStartSpeed(constant(0));
            c.setStartSize(size(0.2F, 0.35F));
            rate(c, 0.5F);
            fadeColor(c, hot(st), st.core, st.accent);
            out.add(sparks);
        }
    }

    private static void zone(List<ParticleEmitter> out, ElementStyle st, int radius) {
        ParticleEmitter motes = emitter(st, moteTexture(st), additiveMotes(st), true, 60);
        ParticleConfig c = motes.config;
        loop(c);
        world(c);
        Circle circle = new Circle();
        circle.setRadius(radius);
        circle.setRadiusThickness(1.0F);
        c.shape.setShape(circle);
        c.shape.setPosition(new NumberFunction3(0, 0.15F, 0));
        c.setStartLifetime(random(16, 22));
        c.setStartSpeed(st.motion == ElementStyle.Motion.SINK ? random(-3.0F, -1.5F) : constant(0));
        c.setStartSize(size(0.2F, 0.34F));
        rate(c, radius > 5 ? 4.0F : 3.0F);
        fadeColor(c, st.core, st.main, st.accent);
        sizeCurve(c, 0.6F, 1.0F, 0.0F);
        motion(c, st, 1.0F);
        out.add(motes);
    }

    private static void chain(List<ParticleEmitter> out, ElementStyle st, int length) {
        // sparks along a segment on +Y (PhotonFx rotates +Y onto the arc and centres it)
        ParticleEmitter sparks = emitter(st, PhotonFx.tex("star"), true, true, 20);
        ParticleConfig c = sparks.config;
        once(c, 4);
        world(c);
        Box box = new Box();
        c.shape.setShape(box);
        c.shape.setScale(new NumberFunction3(0.05F, length, 0.05F));
        c.setStartLifetime(random(4, 7));
        c.setStartSpeed(random(1.0F, 4.0F));
        c.setStartSize(size(0.14F, 0.26F));
        burst(c, 8);
        fadeColor(c, hot(st), st.core, st.accent);
        out.add(sparks);
    }

    // ================================================================== building blocks

    /** Bright flash sprite at the effect centre. */
    private static ParticleEmitter flash(ElementStyle st, float size, int life) {
        ParticleEmitter flash = emitter(st, PhotonFx.tex("glow"), true, true, 2);
        ParticleConfig c = flash.config;
        once(c, 2);
        world(c);
        c.shape.setShape(new Dot());
        c.setStartLifetime(constant(life));
        c.setStartSpeed(constant(0));
        c.setStartSize(size(size, size));
        burst(c, 1);
        fadeColor(c, hot(st), st.core, st.main);
        sizeCurve(c, 0.5F, 1.0F, 0.2F);
        return flash;
    }

    /** Ring lying flat on the ground that grows from {@code from} to {@code to} blocks. */
    private static ParticleEmitter shockwave(ElementStyle st, float from, float to, int life) {
        ParticleEmitter ring = emitter(st, PhotonFx.tex("ring"), true, true, 2);
        ParticleConfig c = ring.config;
        once(c, 2);
        world(c);
        c.shape.setShape(new Dot());
        c.renderer.setRenderMode(RendererSetting.Particle.Mode.Horizontal);
        c.setStartLifetime(constant(life));
        c.setStartSpeed(constant(0));
        c.setStartSize(size(to, to));
        burst(c, 1);
        fadeColor(c, st.core, st.main, st.accent);
        sizeCurve(c, from / to, 0.8F, 1.0F);
        return ring;
    }

    /** Element motes thrown from a point, moving the element's way. */
    private static ParticleEmitter motes(ElementStyle st, int count, float spread, int lifeMin, int lifeMax,
                                         float sizeMin, float sizeMax) {
        ParticleEmitter motes = emitter(st, moteTexture(st), additiveMotes(st), true, count + 2);
        ParticleConfig c = motes.config;
        once(c, 2);
        world(c);
        Sphere s = new Sphere();
        s.setRadius(Math.max(0.1F, spread));
        c.shape.setShape(s);
        c.setStartLifetime(random(lifeMin, lifeMax));
        c.setStartSpeed(random(1.5F, 4.0F));
        c.setStartSize(size(sizeMin, sizeMax));
        burst(c, Math.min(15, count));
        fadeColor(c, st.core, st.main, st.accent);
        sizeCurve(c, 0.6F, 1.0F, 0.0F);
        motion(c, st, 1.0F);
        return motes;
    }

    /** Soft smoke puffs; dark elements use normal blending so the smoke actually darkens the scene. */
    private static ParticleEmitter smoke(ElementStyle st, int count, float sizeMin, float sizeMax, int life) {
        boolean dark = st.dark;
        ParticleEmitter smoke = emitter(st, "photon:textures/particle/smoke.png", !dark, false, count + 1);
        ParticleConfig c = smoke.config;
        once(c, 2);
        world(c);
        Sphere s = new Sphere();
        s.setRadius(0.5F);
        c.shape.setShape(s);
        c.setStartLifetime(random(life - 4, life + 4));
        c.setStartSpeed(random(0.6F, 1.4F));
        c.setStartSize(size(sizeMin, sizeMax));
        burst(c, Math.min(15, count));
        drag(c, 0.96F, -0.08F);
        int a = dark ? 0x90 : 0x55;
        int base = dark ? st.shadow : st.accent;
        int end = dark ? 0x000000 : st.shadow;
        c.colorOverLifetime.setEnable(true);
        c.colorOverLifetime.setColor(gradient(argb(0, base), argb(a, base), argb(a * 2 / 3, end), argb(0, end)));
        sizeCurve(c, 0.5F, 1.0F, 1.2F);
        return smoke;
    }

    /** Applies the element's motion to a mote emitter. {@code k} scales the strength. */
    private static void motion(ParticleConfig c, ElementStyle st, float k) {
        switch (st.motion) {
            case RISE -> drag(c, 0.94F, -0.16F * k);
            case FALL -> drag(c, 0.98F, 0.5F * k);
            case FLUTTER -> {
                drag(c, 0.9F, 0.08F * k);
                c.noise.setEnable(true);
                c.noise.setFrequency(1.5F);
                c.noise.setPosition(new NumberFunction3(0.25F, 0.1F, 0.25F));
            }
            case SWIRL, ORBIT -> {
                drag(c, 0.95F, st.motion == ElementStyle.Motion.SWIRL ? -0.05F * k : 0.0F);
                c.velocityOverLifetime.setEnable(true);
                c.velocityOverLifetime.setOrbitalMode(VelocityOverLifetimeSetting.OrbitalMode.AngularVelocity);
                c.velocityOverLifetime.setOrbital(new NumberFunction3(0, 3.0F * k, 0));
            }
            case JITTER -> {
                drag(c, 0.85F, 0.0F);
                c.noise.setEnable(true);
                c.noise.setFrequency(6.0F);
                c.noise.setPosition(new NumberFunction3(0.18F, 0.18F, 0.18F));
            }
            case DRIFT -> drag(c, 0.95F, -0.04F * k);
            case SINK -> drag(c, 0.97F, 0.0F);
        }
    }

    /** Leaves and dark smoke keep their colour with normal blending; glowing motes add light. */
    private static boolean additiveMotes(ElementStyle st) {
        return st.motion != ElementStyle.Motion.FLUTTER && !(st.dark && st.motion == ElementStyle.Motion.DRIFT);
    }

    private static String moteTexture(ElementStyle st) {
        return switch (st.motion) {
            case FALL -> st.chunk != ElementStyle.Chunk.NONE ? PhotonFx.tex("shard") : PhotonFx.tex("drop");
            case FLUTTER -> PhotonFx.tex("leaf");
            case JITTER, ORBIT -> PhotonFx.tex("star");
            case DRIFT -> st.dark ? "photon:textures/particle/smoke.png" : PhotonFx.tex("glow");
            default -> st.chunk == ElementStyle.Chunk.OCTA ? PhotonFx.tex("shard") : PhotonFx.tex("spark");
        };
    }

    // ================================================================== config helpers

    private static ParticleEmitter emitter(ElementStyle st, String texture, boolean additive, boolean glow,
                                           int maxParticles) {
        ParticleEmitter emitter = new ParticleEmitter();
        ParticleConfig c = emitter.config;
        c.setMaxParticles(maxParticles);
        c.material.setMaterial(new TextureMaterial(new ResourceLocation(texture)));
        if (additive) {
            c.material.getBlendMode().setSrcColorFactor(GlStateManager.SourceFactor.SRC_ALPHA);
            c.material.getBlendMode().setDstColorFactor(GlStateManager.DestFactor.ONE);
            c.material.getBlendMode().setSrcAlphaFactor(GlStateManager.SourceFactor.ONE);
            c.material.getBlendMode().setDstAlphaFactor(GlStateManager.DestFactor.ONE);
        }
        c.material.setCull(false);
        c.material.setDepthMask(false);
        c.renderer.setBloomEffect(glow && bloomEnabled());
        if (glow) {
            c.renderer.setBloomColor(0xFF000000 | st.core);
        }
        c.lights.setEnable(true);
        c.setSimulationSpace(ParticleConfig.Space.Local);
        return emitter;
    }

    private static void loop(ParticleConfig c) {
        c.setDuration(20);
        c.setLooping(true);
    }

    private static void once(ParticleConfig c, int duration) {
        c.setDuration(duration);
        c.setLooping(false);
    }

    private static void world(ParticleConfig c) {
        c.setSimulationSpace(ParticleConfig.Space.World);
    }

    /** Constant per-tick emission, never above 15. */
    private static void rate(ParticleConfig c, float perTick) {
        c.emission.setEmissionRate(constant(Math.min(15.0F, perTick)));
    }

    /** One burst on the first tick, never above 15. */
    private static void burst(ParticleConfig c, int count) {
        c.emission.setEmissionRate(constant(0));
        EmissionSetting.Burst b = new EmissionSetting.Burst();
        b.time = 0;
        b.cycles = 1;
        b.interval = 1;
        b.probability = 1.0F;
        b.setCount(constant(Math.min(15, count)));
        c.emission.getBursts().add(b);
    }

    /** Friction (per-tick velocity multiplier) and gravity (positive falls). No block collision: cheaper. */
    private static void drag(ParticleConfig c, float friction, float gravity) {
        c.physics.setEnable(true);
        c.physics.setHasCollision(false);
        c.physics.setFriction(constant(friction));
        c.physics.setGravity(constant(gravity));
    }

    /** Streak trails behind particles; {@code length} is a fraction of the particle lifetime. */
    private static void trails(ParticleConfig c, ElementStyle st, float length) {
        c.trails.setEnable(true);
        c.trails.setLifetime(constant(length));
        c.trails.setInheritParticleColor(true);
        c.trails.setSizeAffectsWidth(true);
        c.trails.config.setWidthOverTrail(curve(1.0F, 0.35F, 0.0F));
        c.trails.config.material.setMaterial(new TextureMaterial(new ResourceLocation(PhotonFx.tex("streak"))));
        c.trails.config.material.getBlendMode().setSrcColorFactor(GlStateManager.SourceFactor.SRC_ALPHA);
        c.trails.config.material.getBlendMode().setDstColorFactor(GlStateManager.DestFactor.ONE);
        c.trails.config.material.setCull(false);
        c.trails.config.material.setDepthMask(false);
        c.trails.config.renderer.setBloomEffect(bloomEnabled());
        c.trails.config.renderer.setBloomColor(0xFF000000 | st.core);
        c.trails.config.lights.setEnable(true);
    }

    /** Colour over lifetime: fade in to c0, then c1, end at c2 while fading out. */
    private static void fadeColor(ParticleConfig c, int c0, int c1, int c2) {
        c.colorOverLifetime.setEnable(true);
        c.colorOverLifetime.setColor(gradient(argb(0, c0), argb(225, c0), argb(190, c1), argb(0, c2)));
    }

    /** Size multiplier over lifetime through three keys (start, middle, end). */
    private static void sizeCurve(ParticleConfig c, float a, float b, float e) {
        c.sizeOverLifetime.setEnable(true);
        NumberFunction f = curve(a, b, e);
        c.sizeOverLifetime.setSize(new NumberFunction3(f, f, f));
    }

    private static NumberFunction curve(float a, float b, float e) {
        float upper = Math.max(1.0E-3F, Math.max(a, Math.max(b, e)));
        float ya = a / upper;
        float yb = b / upper;
        float ye = e / upper;
        Curve curve = new Curve(0.0F, upper, 0.0F, upper, a, "life", "value");
        // two cubic segments: start -> middle at t=0.35, middle -> end at t=1
        curve.setCurves(new ECBCurves(
                0.0F, ya, 0.12F, ya + (yb - ya) * 0.8F, 0.25F, yb, 0.35F, yb,
                0.35F, yb, 0.6F, yb, 0.8F, ye + (yb - ye) * 0.3F, 1.0F, ye));
        return curve;
    }

    private static Gradient gradient(int... argbColors) {
        Gradient g = new Gradient();
        g.deserializeNBT(new GradientColor(argbColors).serializeNBT());
        return g;
    }

    /** The element's core colour pushed halfway to white: hot centres without washing the hue out. */
    private static int hot(ElementStyle st) {
        int c = st.core;
        int r = (((c >> 16) & 0xFF) + 255) / 2;
        int g = (((c >> 8) & 0xFF) + 255) / 2;
        int b = ((c & 0xFF) + 255) / 2;
        return (r << 16) | (g << 8) | b;
    }

    private static int argb(int alpha, int rgb) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }

    private static NumberFunction constant(float v) {
        return NumberFunction.constant(v);
    }

    private static NumberFunction random(float a, float b) {
        return new RandomConstant(a, b, true);
    }

    private static NumberFunction random(int a, int b) {
        return new RandomConstant(a, b, false);
    }

    /** Global sprite scale: Photon sprites read small next to the mesh VFX at the default sizes. */
    private static final float SIZE = 1.3F;

    private static NumberFunction3 size(float a, float b) {
        NumberFunction f = a == b ? constant(a * SIZE) : random(a * SIZE, b * SIZE);
        return new NumberFunction3(f, f, f);
    }
}
