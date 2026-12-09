package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.trial.AwakenLooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import org.joml.Vector3f;

/**
 * 0.24.0: particles of the awakening looks. Tier 2 (Enlightened) leaves a trail of element dust behind a moving
 * player; tier 3 (Transcended) adds dust rising around the body and a turning ring on the ground. Only players within
 * {@link #RANGE} blocks, at most {@link #MAX_PLAYERS} per tick, about 2-5 particles each every other tick. The body
 * aura of the local player is skipped in first person so it never covers the view.
 */
@OnlyIn(Dist.CLIENT)
public final class AwakenLookFx {
    private static final double RANGE = 32.0D;
    private static final int MAX_PLAYERS = 8;

    private AwakenLookFx() {
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        ClientLevel level = mc.level;
        long t = level.getGameTime();
        if ((t & 1) != 0) {
            return;
        }
        int shown = 0;
        for (Player p : level.players()) {
            if (shown >= MAX_PLAYERS) {
                break;
            }
            var tag = p.getPersistentData();
            if (!tag.contains(AwakenLooks.KEY) || p.isInvisible() || p.distanceToSqr(mc.player) > RANGE * RANGE) {
                continue;
            }
            int look = tag.getInt(AwakenLooks.KEY);
            int tier = look & 3;
            if (look < 0 || tier < 2) {
                continue;
            }
            Element e = ElementRegistry.byIndex(look >> 2);
            if (e == null) {
                continue;
            }
            shown++;
            Vector3f c1 = new Vector3f(e.primaryRed(), e.primaryGreen(), e.primaryBlue());
            Vector3f c2 = new Vector3f(e.secondaryRed(), e.secondaryGreen(), e.secondaryBlue());
            var rnd = level.random;
            double vx = p.getX() - p.xo;
            double vz = p.getZ() - p.zo;
            if (vx * vx + vz * vz > 0.0025D) {
                for (int i = 0; i < 2; i++) {
                    level.addParticle(new DustParticleOptions(i == 0 ? c1 : c2, 1.1F), p.getX() - vx * (1.5D + i) + (rnd.nextDouble() - 0.5D) * 0.3D,
                            p.getY() + 0.1D + rnd.nextDouble() * 0.5D, p.getZ() - vz * (1.5D + i) + (rnd.nextDouble() - 0.5D) * 0.3D,
                            0.0D, 0.0D, 0.0D);
                }
            }
            if (tier < 3) {
                continue;
            }
            boolean firstPerson = p == mc.player && mc.options.getCameraType().isFirstPerson();
            double a = t * 0.15D;
            for (int i = 0; i < 2; i++) {
                double ang = a + i * Math.PI;
                level.addParticle(new DustParticleOptions(c1, 0.9F), p.getX() + Math.cos(ang) * 0.9D, p.getY() + 0.05D,
                        p.getZ() + Math.sin(ang) * 0.9D, 0.0D, 0.0D, 0.0D);
            }
            if (!firstPerson) {
                double ang = rnd.nextDouble() * Math.PI * 2.0D;
                level.addParticle(new DustParticleOptions(c2, 0.8F), p.getX() + Math.cos(ang) * 0.45D,
                        p.getY() + 0.3D + rnd.nextDouble() * 1.4D, p.getZ() + Math.sin(ang) * 0.45D, 0.0D, 0.06D, 0.0D);
                if ((t & 7) == 0) {
                    level.addParticle(com.placeholder.modid.elementalbg.registry.ElementalBGRegistries.ELEMENT_SPARK.get(),
                            p.getX(), p.getY() + 2.1D, p.getZ(), (rnd.nextDouble() - 0.5D) * 0.05D, 0.04D,
                            (rnd.nextDouble() - 0.5D) * 0.05D);
                }
            }
        }
    }
}
