package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.capability.ProgressionActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: a request from the Element / Fusion / Deck GUI. The server validates
 * everything in {@link ProgressionActions}.
 */
public record ProgressionActionPacket(Action action, String elementId, int intArg, String spellKey) {
    private static final int MAX_STRING = 48;

    public enum Action {
        ROLL_ELEMENT,
        UNLOCK_SPELL,
        FUSE,
        SET_DECK_SLOT,
        /** Phase 4: mid-air jump in combat mode (free since 0.10.0). */
        DOUBLE_JUMP,
        /** 0.10.0: spend one stat point (intArg = stat index). */
        STAT_UP,
        /** 0.18.0: pick a mastery perk (intArg = tier * 4 + choice). */
        MASTERY_PERK,
        /** 0.18.0: clear an element's perks (costs diamonds). */
        MASTERY_RESET,
        /** 0.18.0: awaken a level-10 element (costs diamonds). */
        AWAKEN,
        /** 0.26.0: pick the element of the Domain (key 7). */
        DOMAIN_PICK
    }

    public static ProgressionActionPacket roll() {
        return new ProgressionActionPacket(Action.ROLL_ELEMENT, "", 0, "");
    }

    public static ProgressionActionPacket unlockSpell(String elementId, int index) {
        return new ProgressionActionPacket(Action.UNLOCK_SPELL, elementId, index, "");
    }

    public static ProgressionActionPacket fuse(String resultElementId) {
        return new ProgressionActionPacket(Action.FUSE, resultElementId, 0, "");
    }

    public static ProgressionActionPacket setDeckSlot(int slot, String spellKey) {
        return new ProgressionActionPacket(Action.SET_DECK_SLOT, "", slot, spellKey == null ? "" : spellKey);
    }

    public static ProgressionActionPacket doubleJump() {
        return new ProgressionActionPacket(Action.DOUBLE_JUMP, "", 0, "");
    }

    public static ProgressionActionPacket statUp(int stat) {
        return new ProgressionActionPacket(Action.STAT_UP, "", stat, "");
    }

    public static ProgressionActionPacket masteryPerk(String elementId, int tier, int choice) {
        return new ProgressionActionPacket(Action.MASTERY_PERK, elementId, tier * 4 + choice, "");
    }

    public static ProgressionActionPacket masteryReset(String elementId) {
        return new ProgressionActionPacket(Action.MASTERY_RESET, elementId, 0, "");
    }

    public static ProgressionActionPacket awaken(String elementId) {
        return new ProgressionActionPacket(Action.AWAKEN, elementId, 0, "");
    }

    public static ProgressionActionPacket domainPick(String elementId) {
        return new ProgressionActionPacket(Action.DOMAIN_PICK, elementId, 0, "");
    }

    public static void encode(ProgressionActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.elementId, MAX_STRING);
        buf.writeVarInt(msg.intArg);
        buf.writeUtf(msg.spellKey, MAX_STRING);
    }

    public static ProgressionActionPacket decode(FriendlyByteBuf buf) {
        return new ProgressionActionPacket(buf.readEnum(Action.class), buf.readUtf(MAX_STRING),
                buf.readVarInt(), buf.readUtf(MAX_STRING));
    }

    public static void handle(ProgressionActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null) {
            return;
        }
        switch (msg.action) {
            case ROLL_ELEMENT -> ProgressionActions.rollElement(player);
            case UNLOCK_SPELL -> ProgressionActions.unlockSpell(player, msg.elementId, msg.intArg);
            case FUSE -> ProgressionActions.fuse(player, msg.elementId);
            case SET_DECK_SLOT -> ProgressionActions.setDeckSlot(player, msg.intArg, msg.spellKey);
            case DOUBLE_JUMP -> ProgressionActions.doubleJump(player);
            case STAT_UP -> com.placeholder.modid.elementalbg.capability.PlayerStats.raise(player, msg.intArg);
            case MASTERY_PERK -> com.placeholder.modid.elementalbg.spell.Mastery.choosePerk(player, msg.elementId,
                    msg.intArg / 4, msg.intArg % 4);
            case MASTERY_RESET -> com.placeholder.modid.elementalbg.spell.Mastery.resetPerks(player, msg.elementId);
            case AWAKEN -> com.placeholder.modid.elementalbg.spell.Mastery.awaken(player, msg.elementId);
            case DOMAIN_PICK -> com.placeholder.modid.elementalbg.domain.DomainSkill.choose(player, msg.elementId);
        }
    }
}
