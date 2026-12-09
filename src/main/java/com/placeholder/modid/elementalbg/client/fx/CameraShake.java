package com.placeholder.modid.elementalbg.client.fx;

import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import team.lodestar.lodestone.handlers.ScreenshakeHandler;
import team.lodestar.lodestone.systems.easing.Easing;
import team.lodestar.lodestone.systems.screenshake.PositionedScreenshakeInstance;

/**
 * Positional camera shake for big impacts and ultimate releases.
 * <p>
 * 0.7.0: delegates to <b>Lodestone</b>'s screenshake system, which fades with distance and with how directly
 * the camera looks at the source, and honours Lodestone's own "screenshake intensity" client setting (players
 * can turn it down or off there). Instances live in Lodestone's list and expire on their own.
 */
@OnlyIn(Dist.CLIENT)
public final class CameraShake {
    private static final float FALLOFF = 8.0F;
    private static final float RANGE = 32.0F;
    private static final int MAX_LIVE = 6;

    private CameraShake() {
    }

    static void add(double x, double y, double z, float intensity, int ticks) {
        if (ScreenshakeHandler.INSTANCES.size() >= MAX_LIVE) {
            return; // a dozen overlapping explosions should not stack into nausea
        }
        float peak = Math.min(1.0F, 0.9F * intensity);
        ScreenshakeHandler.addScreenshake(new PositionedScreenshakeInstance(ticks, new Vec3(x, y, z), FALLOFF, RANGE,
                Easing.QUAD_OUT).setIntensity(peak, peak * 0.55F, 0.0F).setEasing(Easing.QUAD_OUT, Easing.QUAD_IN));
    }

    static void tick() {
        // Lodestone ticks its own instances
    }

    static void clear() {
        ScreenshakeHandler.INSTANCES.clear();
    }
}
