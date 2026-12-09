package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.staff.ElementStaffItem;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import com.placeholder.modid.elementalbg.staff.StaffSpellCaster;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: chọn phép trượng trên bảng chọn, hoặc dùng phép đang chọn (phím R).
 * Server kiểm tra lại mọi thứ: id hợp lệ, đang cầm trượng, hồi chiêu, mana.
 */
public record StaffActionPacket(Action action, int staffId) {

    public enum Action {
        SELECT,
        CAST_SELECTED
    }

    public static StaffActionPacket select(StaffElement element) {
        return new StaffActionPacket(Action.SELECT, element.ordinal());
    }

    public static StaffActionPacket castSelected() {
        return new StaffActionPacket(Action.CAST_SELECTED, 0);
    }

    public static void encode(StaffActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeByte(msg.staffId);
    }

    public static StaffActionPacket decode(FriendlyByteBuf buf) {
        return new StaffActionPacket(buf.readEnum(Action.class), buf.readByte());
    }

    public static void handle(StaffActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null) {
            return;
        }
        switch (msg.action) {
            case SELECT -> {
                if (msg.staffId >= 0 && msg.staffId < StaffElement.values().length) {
                    ElementalProgressionCapability.get(player).ifPresent(data -> {
                        if (data.setSelectedStaff(StaffElement.byId(msg.staffId))) {
                            StaffSpellCaster.sendState(player, data);
                        }
                    });
                }
            }
            case CAST_SELECTED -> {
                if (ElementStaffItem.isHoldingStaff(player)) {
                    ElementalProgressionCapability.get(player).ifPresent(data ->
                            StaffSpellCaster.tryCast(player, data.getSelectedStaff()));
                }
            }
        }
    }
}
