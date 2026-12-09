package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientMotion;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 0.10.0, server to the casting player only: drive the player's own movement for a few ticks
 * (players move client side, like a vanilla jump). One packet per mobility cast; the client applies
 * the velocity every tick itself, so long dashes / surfs / glides cost no extra traffic.
 *
 * @param mode {@link #DASH} straight line, {@link #SURF} steerable along the look on the ground,
 *             {@link #GLIDE} steerable flight that sinks slowly
 */
public record DashMotionPacket(int mode, float dx, float dy, float dz, float speed, int ticks) {
    public static final int DASH = 0;
    public static final int SURF = 1;
    public static final int GLIDE = 2;
    /** 0.14.0 held movement: free flight along the look until released ({@code ticks} ignored). */
    public static final int FLY_CHANNEL = 3;
    /** 0.14.0 held movement: endless steerable surf. */
    public static final int SURF_CHANNEL = 4;
    /** 0.14.0 held movement: endless steerable glide (leap). */
    public static final int GLIDE_CHANNEL = 5;
    /** 0.14.0: plunge straight down (end of a held leap: the slam happens on landing). */
    public static final int DIVE = 6;
    /** 0.14.0: stop whatever movement is running. */
    public static final int STOP = 7;

    public static void encode(DashMotionPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.mode);
        buf.writeFloat(msg.dx);
        buf.writeFloat(msg.dy);
        buf.writeFloat(msg.dz);
        buf.writeFloat(msg.speed);
        buf.writeByte(Math.min(255, Math.max(0, msg.ticks)));
    }

    public static DashMotionPacket decode(FriendlyByteBuf buf) {
        return new DashMotionPacket(buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readUnsignedByte());
    }

    public static void handle(DashMotionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMotion.start(msg));
    }
}
