package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.network.DashMotionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 0.10.0: applies a mobility skill's movement to the local player every client tick (one
 * {@link DashMotionPacket} per cast). Single state for the local player only, cleared on logout.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientMotion {
    private static int mode;
    private static int ticksLeft;
    private static double dx;
    private static double dy;
    private static double dz;
    private static double speed;
    /** 0.14.0: held movement, runs until the key is let go or the server says stop. */
    private static boolean channel;

    private ClientMotion() {
    }

    public static void start(DashMotionPacket msg) {
        if (msg.mode() == DashMotionPacket.STOP) {
            stopChannel();
            return;
        }
        channel = msg.mode() >= DashMotionPacket.FLY_CHANNEL && msg.mode() <= DashMotionPacket.GLIDE_CHANNEL;
        mode = msg.mode();
        ticksLeft = channel ? Integer.MAX_VALUE : msg.ticks();
        dx = msg.dx();
        dy = msg.dy();
        dz = msg.dz();
        speed = msg.speed();
    }

    public static boolean isActive() {
        return ticksLeft > 0;
    }

    public static void clear() {
        ticksLeft = 0;
        channel = false;
    }

    public static boolean isChanneling() {
        return channel && ticksLeft > 0;
    }

    /** Key let go (or the server stopped it): end the held movement and bleed off most of the speed. */
    public static void stopChannel() {
        boolean was = channel && ticksLeft > 0;
        channel = false;
        if (mode == DashMotionPacket.DIVE) {
            return;
        }
        ticksLeft = 0;
        LocalPlayer player = Minecraft.getInstance().player;
        if (was && player != null) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.35D, Math.min(v.y * 0.35D, 0.3D), v.z * 0.35D);
        }
    }

    /** Start of the client tick, before the player moves. */
    static void tick() {
        if (ticksLeft <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isAlive() || player.isPassenger() || player.isSpectator()) {
            ticksLeft = 0;
            channel = false;
            return;
        }
        if (!channel) {
            ticksLeft--;
        }
        Vec3 v = player.getDeltaMovement();
        switch (mode) {
            case DashMotionPacket.FLY_CHANNEL -> {
                // free flight along the look, up and down included
                Vec3 look = player.getLookAngle();
                double y = look.y * speed;
                if (player.horizontalCollision) {
                    y = Math.max(y, 0.42D);
                }
                // 60% toward the target speed each tick: a quick launch and smooth turns
                player.setDeltaMovement(v.x + (look.x * speed - v.x) * 0.6D, v.y + (y - v.y) * 0.6D,
                        v.z + (look.z * speed - v.z) * 0.6D);
            }
            case DashMotionPacket.DIVE -> {
                if (player.onGround() || player.isInWater()) {
                    ticksLeft = 0;
                    return;
                }
                player.setDeltaMovement(v.x * 0.5D, -speed, v.z * 0.5D);
            }
            case DashMotionPacket.SURF, DashMotionPacket.SURF_CHANNEL -> {
                Vec3 look = player.getLookAngle();
                double l = Math.sqrt(look.x * look.x + look.z * look.z);
                if (l > 1.0E-3D) {
                    // steer toward the look, at most ~9 degrees per tick
                    dx = dx * 0.85D + look.x / l * 0.15D;
                    dz = dz * 0.85D + look.z / l * 0.15D;
                    double n = Math.sqrt(dx * dx + dz * dz);
                    dx /= n;
                    dz /= n;
                }
                // ride over small bumps, keep gravity otherwise
                double y = player.horizontalCollision ? 0.45D : Math.max(v.y, player.onGround() ? 0.0D : -0.25D);
                player.setDeltaMovement(dx * speed, y, dz * speed);
            }
            case DashMotionPacket.GLIDE, DashMotionPacket.GLIDE_CHANNEL -> {
                Vec3 look = player.getLookAngle();
                double y = ticksLeft > 0 && v.y < -0.12D ? -0.12D : v.y;
                if (look.y > 0.2D) {
                    y = Math.max(y, look.y * speed * 0.5D);
                }
                player.setDeltaMovement(look.x * speed, y, look.z * speed);
            }
            default -> {
                double y = dy * speed;
                if (player.horizontalCollision) {
                    y = Math.max(y, 0.42D);
                }
                player.setDeltaMovement(dx * speed, y, dz * speed);
            }
        }
        player.fallDistance = 0.0F;
    }
}
