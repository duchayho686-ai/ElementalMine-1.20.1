package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: gói VFX duy nhất của 1 lần dùng phép trượng: id phép trượng, gốc, hướng nhìn và tối đa
 * {@link #MAX_POINTS} điểm phụ (các mắt xích tia sét). Khác {@link SpellFxPacket} ở chỗ mang theo điểm phụ.
 */
public record StaffFxPacket(int staffId, Vec3 origin, Vec3 direction, Vec3[] points) {
    public static final int MAX_POINTS = 8;

    public static void encode(StaffFxPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.staffId);
        writeVec(buf, msg.origin);
        buf.writeFloat((float) msg.direction.x);
        buf.writeFloat((float) msg.direction.y);
        buf.writeFloat((float) msg.direction.z);
        int count = Math.min(msg.points.length, MAX_POINTS);
        buf.writeByte(count);
        for (int i = 0; i < count; i++) {
            writeVec(buf, msg.points[i]);
        }
    }

    public static StaffFxPacket decode(FriendlyByteBuf buf) {
        int staff = buf.readByte();
        Vec3 origin = readVec(buf);
        Vec3 dir = new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
        int count = Math.min(buf.readByte(), MAX_POINTS);
        Vec3[] pts = new Vec3[Math.max(0, count)];
        for (int i = 0; i < pts.length; i++) {
            pts[i] = readVec(buf);
        }
        return new StaffFxPacket(staff, origin, dir, pts);
    }

    private static void writeVec(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(StaffFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleStaffFx(msg));
    }
}
