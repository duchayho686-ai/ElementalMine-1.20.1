package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Client-side particle helper used by the spell entities' client ticks. Lives in common code
 * but touches no client class: it only calls {@link Level#addParticle}.
 * <ul>
 *     <li>Unit circle lookup table (no sin/cos per tick).</li>
 *     <li>Global per-tick particle budget shared by every spell entity, reset each client tick.</li>
 *     <li>No particles farther than 48 blocks from the viewer.</li>
 *     <li>Dust options cached per element (no allocation per particle).</li>
 * </ul>
 */
public final class SpellVisuals {
    public static final int RING_POINTS = 24;
    public static final float[] COS = new float[RING_POINTS];
    public static final float[] SIN = new float[RING_POINTS];
    public static final int MAX_PER_TICK = 60;
    private static final double MAX_DIST_SQR = 48.0D * 48.0D;

    private static int budget = MAX_PER_TICK;
    private static boolean hasViewer;
    private static double viewerX;
    private static double viewerY;
    private static double viewerZ;
    private static DustParticleOptions[] primaryDust = new DustParticleOptions[0];
    private static DustParticleOptions[] secondaryDust = new DustParticleOptions[0];

    static {
        for (int i = 0; i < RING_POINTS; i++) {
            double a = Math.PI * 2.0D * i / RING_POINTS;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    private SpellVisuals() {
    }

    /** Called by the client tick handler. */
    public static void beginTick(double x, double y, double z) {
        budget = MAX_PER_TICK;
        viewerX = x;
        viewerY = y;
        viewerZ = z;
        hasViewer = true;
    }

    /** Called on logout. */
    public static void reset() {
        budget = MAX_PER_TICK;
        hasViewer = false;
        primaryDust = new DustParticleOptions[0];
        secondaryDust = new DustParticleOptions[0];
    }

    public static boolean isNearViewer(double x, double y, double z) {
        if (!hasViewer) {
            return false;
        }
        double dx = x - viewerX;
        double dy = y - viewerY;
        double dz = z - viewerZ;
        return dx * dx + dy * dy + dz * dz <= MAX_DIST_SQR;
    }

    /** Reserves up to {@code wanted} particles from this tick's budget. */
    public static int take(int wanted) {
        int n = Math.min(Math.max(0, wanted), budget);
        budget -= n;
        return n;
    }

    public static ParticleOptions dust(Element element, boolean primary) {
        int idx = element.getNetworkIndex();
        if (primaryDust.length <= idx) {
            DustParticleOptions[] p = new DustParticleOptions[idx + 1];
            DustParticleOptions[] s = new DustParticleOptions[idx + 1];
            System.arraycopy(primaryDust, 0, p, 0, primaryDust.length);
            System.arraycopy(secondaryDust, 0, s, 0, secondaryDust.length);
            primaryDust = p;
            secondaryDust = s;
        }
        if (primaryDust[idx] == null) {
            primaryDust[idx] = new DustParticleOptions(
                    new Vector3f(element.primaryRed(), element.primaryGreen(), element.primaryBlue()), 1.3F);
            secondaryDust[idx] = new DustParticleOptions(
                    new Vector3f(element.secondaryRed(), element.secondaryGreen(), element.secondaryBlue()), 0.9F);
        }
        return primary ? primaryDust[idx] : secondaryDust[idx];
    }

    /** Spawns a ring of {@code points} particles (taken from the budget) on the XZ plane. */
    public static void ring(Level level, Element element, double cx, double cy, double cz, double radius,
                            int points, int phase, double upSpeed) {
        int n = take(points);
        if (n <= 0) {
            return;
        }
        int step = Math.max(1, RING_POINTS / n);
        for (int k = 0; k < n; k++) {
            int i = (phase + k * step) % RING_POINTS;
            level.addParticle(dust(element, (k & 1) == 0), cx + COS[i] * radius, cy, cz + SIN[i] * radius,
                    0.0D, upSpeed, 0.0D);
        }
    }
}
