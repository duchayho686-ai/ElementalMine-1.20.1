package com.placeholder.modid.elementalbg.client.fx.photon;

import com.lowdragmc.photon.client.fx.IEffect;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import com.lowdragmc.photon.client.gameobject.emitter.particle.ParticleEmitter;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 0.8.0: the element particle layer rendered by <b>Photon</b> (Low-Drag-MC). Each element gets glowing,
 * bloom-lit emitters for the three stages of every spell (charge, release, hit) plus projectile trails, zone
 * ambience and chain arcs. The emitter definitions live in {@link PhotonRecipes}; this class only plays them.
 * <p>
 * Everything here is client side. Budgets (project performance rules):
 * <ul>
 *     <li>every emitter emits at most 15 particles per tick (bursts and rates are capped in the recipes),</li>
 *     <li>nothing starts farther than {@link #MAX_DIST} (96) blocks from the camera,</li>
 *     <li>at most {@link #MAX_EMITTERS} live emitters and {@link #MAX_PARTICLES} live particles in total; new
 *     one-shot effects are skipped when the pool is full and the oldest emitter is dropped when the emitter
 *     cap is reached,</li>
 *     <li>anchored emitters (charge, trail, zone) stop by themselves when they are not refreshed for
 *     {@link #ANCHOR_TIMEOUT} ticks or after {@link #ANCHOR_MAX_AGE} ticks,</li>
 *     <li>{@link #clear()} drops everything (called on logout and when the level goes away).</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public final class PhotonFx {
    static final double MAX_DIST = 96.0D;
    static final int MAX_EMITTERS = 72;
    static final int MAX_PARTICLES = 900;
    static final int ANCHOR_TIMEOUT = 3;
    static final int ANCHOR_MAX_AGE = 20 * 30;

    /** All live emitters, oldest first. */
    private static final ArrayDeque<ParticleEmitter> LIVE = new ArrayDeque<>();
    /** Anchored effects by key ("charge:id", "trail:id", "zone:id"). */
    private static final Map<String, Anchor> ANCHORS = new HashMap<>();
    private static final List<ParticleEmitter> SPAWNED = new ArrayList<>(8);

    private static int liveParticles;

    private PhotonFx() {
    }

    /** 0.8.1: true while an Oculus/Iris shader pack is active (false without a shader mod). */
    public static boolean shaderPackInUse() {
        return PhotonRecipes.shaderPackInUse();
    }

    // ================================================================== stages

    /** Charge: motes converging into the caster's hands, a pulsing core, a ground rune ring for ultimates. */
    public static void charge(int casterId, ElementStyle st, double x, double y, double z, boolean ultimate) {
        anchor("charge:" + casterId, st, ultimate ? PhotonRecipes.Stage.CHARGE_ULT : PhotonRecipes.Stage.CHARGE, 0,
                x, y, z);
    }

    /** Release: a flash and a cone of streaking sparks along the aim; ultimates burst all around with a shockwave. */
    public static void release(ElementStyle st, double x, double y, double z, Vec3 look, boolean ultimate) {
        if (ultimate) {
            play(st, PhotonRecipes.Stage.RELEASE_ULT, x, y, z, null, 1.0F);
        } else {
            play(st, PhotonRecipes.Stage.RELEASE, x, y, z, aim(look), 1.0F);
        }
    }

    /** Impact: flash, falling sparks with trails, an expanding ground ring, element motes and smoke. */
    public static void impact(ElementStyle st, double x, double y, double z, float radius, boolean big) {
        float r = Mth.clamp(radius, 1.0F, 8.0F);
        if (big) {
            play(st, PhotonRecipes.Stage.IMPACT_BIG, x, y + 0.1D, z, null, 0.75F + r * 0.18F);
        } else {
            play(st, PhotonRecipes.Stage.IMPACT, x, y + 0.1D, z, null, 1.0F);
        }
    }

    /** Hit: a small burst from the struck body. */
    public static void hit(ElementStyle st, double x, double y, double z, float height) {
        play(st, PhotonRecipes.Stage.HIT, x, y, z, null, Mth.clamp(height / 1.8F, 0.5F, 2.5F));
    }

    /** Trail: an emitter riding the projectile, shedding glowing motes in world space. */
    public static void trail(int entityId, ElementStyle st, double x, double y, double z, boolean big) {
        anchor("trail:" + entityId, st, big ? PhotonRecipes.Stage.TRAIL_BIG : PhotonRecipes.Stage.TRAIL, 0, x, y, z);
    }

    /** Zone ambience: motes inside the area, moving the way the element moves. */
    public static void zone(int entityId, ElementStyle st, double x, double y, double z, float radius) {
        int r = Math.round(Mth.clamp(radius, 1.0F, 12.0F));
        anchor("zone:" + entityId, st, PhotonRecipes.Stage.ZONE, r, x, y, z);
    }

    /** Chain: bursts of sparks strung along the arc between two bodies (one emitter per arc). */
    public static void chain(ElementStyle st, double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.1D) {
            return;
        }
        Quaternionf rot = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) (dx / len), (float) (dy / len),
                (float) (dz / len));
        // the CHAIN recipe is a box along +Y as long as the arc (bucketed to whole blocks), centred on the arc
        int bucket = (int) Math.round(Mth.clamp(len, 1.0D, 24.0D));
        ClientLevel level = Minecraft.getInstance().level;
        double cx = ax + dx * 0.5D;
        double cy = ay + dy * 0.5D;
        double cz = az + dz * 0.5D;
        if (level == null || !nearCamera(cx, cy, cz) || !room()) {
            return;
        }
        spawn(PhotonRecipes.get(st, PhotonRecipes.Stage.CHAIN, bucket), new Point(level),
                new Vector3f((float) cx, (float) cy, (float) cz), rot, 1.0F);
    }

    // ================================================================== playback

    private static Quaternionf aim(Vec3 look) {
        double len = look.length();
        if (len < 1.0E-4D) {
            return null;
        }
        return new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) (look.x / len), (float) (look.y / len),
                (float) (look.z / len));
    }

    /** One-shot effect at a fixed point. */
    private static void play(ElementStyle st, PhotonRecipes.Stage stage, double x, double y, double z,
                             Quaternionf rotation, float scale) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !nearCamera(x, y, z) || !room()) {
            return;
        }
        Point effect = new Point(level);
        spawn(PhotonRecipes.get(st, stage), effect, new Vector3f((float) x, (float) y, (float) z), rotation, scale);
    }

    /**
     * Anchored effect: starts the emitters the first time the key is seen and just moves them on later calls.
     * The caller refreshes it every tick while the source lives.
     */
    private static void anchor(String key, ElementStyle st, PhotonRecipes.Stage stage, int variant, double x,
                               double y, double z) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Anchor anchor = ANCHORS.get(key);
        if (anchor != null && anchor.level == level && !anchor.stopped) {
            anchor.moveTo(x, y, z);
            anchor.lastSeen = level.getGameTime();
            return;
        }
        if (!nearCamera(x, y, z) || !room()) {
            return;
        }
        anchor = new Anchor(level, x, y, z);
        anchor.lastSeen = level.getGameTime();
        anchor.started = level.getGameTime();
        spawn(PhotonRecipes.get(st, stage, variant), anchor, new Vector3f((float) x, (float) y, (float) z), null, 1.0F);
        anchor.emitters.addAll(SPAWNED);
        ANCHORS.put(key, anchor);
    }

    private static void spawn(List<ParticleEmitter> templates, IEffect effect, Vector3f pos, Quaternionf rotation,
                              float scale) {
        SPAWNED.clear();
        Vector3f size = scale == 1.0F ? null : new Vector3f(scale, scale, scale);
        for (ParticleEmitter template : templates) {
            while (LIVE.size() >= MAX_EMITTERS) {
                ParticleEmitter oldest = LIVE.pollFirst();
                if (oldest != null) {
                    oldest.remove(true);
                }
            }
            ParticleEmitter emitter = template.shallowCopy();
            emitter.emmit(effect, new Vector3f(pos), rotation == null ? null : new Quaternionf(rotation), size);
            LIVE.addLast(emitter);
            SPAWNED.add(emitter);
        }
    }

    private static boolean room() {
        return LIVE.size() < MAX_EMITTERS || liveParticles < MAX_PARTICLES;
    }

    private static boolean nearCamera(double x, double y, double z) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        return camera.getPosition().distanceToSqr(x, y, z) <= MAX_DIST * MAX_DIST;
    }

    // ================================================================== lifecycle

    /** Client tick (end phase, not paused): prunes dead emitters and stops anchors that were not refreshed. */
    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        long now = level.getGameTime();
        Iterator<Map.Entry<String, Anchor>> it = ANCHORS.entrySet().iterator();
        while (it.hasNext()) {
            Anchor anchor = it.next().getValue();
            boolean expired = anchor.level != level || now - anchor.lastSeen > ANCHOR_TIMEOUT
                    || now - anchor.started > ANCHOR_MAX_AGE || !nearCamera(anchor.x, anchor.y, anchor.z);
            if (expired) {
                anchor.stop();
                it.remove();
            }
        }
        int particles = 0;
        Iterator<ParticleEmitter> live = LIVE.iterator();
        while (live.hasNext()) {
            ParticleEmitter emitter = live.next();
            if (!emitter.isAlive()) {
                live.remove();
            } else {
                particles += emitter.getParticleAmount();
            }
        }
        liveParticles = particles;
    }

    /** Drops every emitter at once (logout, level change). */
    public static void clear() {
        for (ParticleEmitter emitter : LIVE) {
            emitter.remove(true);
        }
        LIVE.clear();
        ANCHORS.clear();
        SPAWNED.clear();
        liveParticles = 0;
    }

    public static int liveEmitters() {
        return LIVE.size();
    }

    public static int liveParticles() {
        return liveParticles;
    }

    // ================================================================== effects

    /** Fixed point: Photon only needs the level. */
    private record Point(Level level) implements IEffect {
        @Override
        public Level getLevel() {
            return level;
        }
    }

    /** Follows a moving source; positions are interpolated per frame between the last two ticks. */
    private static final class Anchor implements IEffect {
        final Level level;
        final List<ParticleEmitter> emitters = new ArrayList<>(4);
        double x;
        double y;
        double z;
        double px;
        double py;
        double pz;
        long lastSeen;
        long started;
        long movedTick = Long.MIN_VALUE;
        boolean stopped;

        Anchor(Level level, double x, double y, double z) {
            this.level = level;
            this.x = this.px = x;
            this.y = this.py = y;
            this.z = this.pz = z;
        }

        void moveTo(double nx, double ny, double nz) {
            long now = level.getGameTime();
            if (now != movedTick) {
                px = x;
                py = y;
                pz = z;
                movedTick = now;
            }
            x = nx;
            y = ny;
            z = nz;
        }

        void stop() {
            if (stopped) {
                return;
            }
            stopped = true;
            for (ParticleEmitter emitter : emitters) {
                // stop emitting; already-emitted particles fade out on their own
                emitter.remove(false);
            }
            emitters.clear();
        }

        @Override
        public Level getLevel() {
            return level;
        }

        @Override
        public void updateFXObjectFrame(IFXObject fxObject, float partialTicks) {
            if (stopped) {
                return;
            }
            float t = Mth.clamp(partialTicks, 0.0F, 1.0F);
            fxObject.updatePos(new Vector3f((float) Mth.lerp(t, px, x), (float) Mth.lerp(t, py, y),
                    (float) Mth.lerp(t, pz, z)));
        }
    }

    static String tex(String name) {
        return ElementalBG.MODID + ":textures/photon/" + name + ".png";
    }
}
