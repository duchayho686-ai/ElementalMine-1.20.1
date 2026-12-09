package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: phép trượng đang chọn + hồi chiêu còn lại (tick) của 4 phép trượng.
 * Chỉ gửi khi dùng phép hoặc đổi lựa chọn, không gửi theo tick.
 */
public record SyncStaffStatePacket(int selected, int[] cooldowns) {
    private static final int MAX_ENTRIES = 16;

    public static void encode(SyncStaffStatePacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.selected);
        buf.writeVarIntArray(msg.cooldowns);
    }

    public static SyncStaffStatePacket decode(FriendlyByteBuf buf) {
        return new SyncStaffStatePacket(buf.readByte(), buf.readVarIntArray(MAX_ENTRIES));
    }

    public static void handle(SyncStaffStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleStaffState(msg));
    }
}
