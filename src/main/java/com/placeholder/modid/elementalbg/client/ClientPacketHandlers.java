package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.staff.StaffEffect;
import com.placeholder.modid.elementalbg.client.staff.StaffFxManager;
import com.placeholder.modid.elementalbg.network.SpellCooldownPacket;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.network.SpellHitPacket;
import com.placeholder.modid.elementalbg.client.fx.VfxManager;
import com.placeholder.modid.elementalbg.network.StaffFxPacket;
import com.placeholder.modid.elementalbg.network.SyncStaffStatePacket;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import com.placeholder.modid.elementalbg.network.SyncProgressionPacket;
import com.placeholder.modid.elementalbg.network.SyncStatsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client side of the packets. Writes into the capability of the local player, so the HUD
 * and GUI read the same object type as the server.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientPacketHandlers {
    /** Holds a snapshot that arrived before the local player existed. Cleared on logout. */
    private static CompoundTag pendingSync;
    private static SyncStatsPacket pendingStats;

    private ClientPacketHandlers() {
    }

    public static void handleSyncProgression(SyncProgressionPacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            pendingSync = msg.tag();
            return;
        }
        applySync(player, msg.tag());
    }

    public static void handleSyncStats(SyncStatsPacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            pendingStats = msg;
            return;
        }
        applyStats(player, msg);
    }

    public static void handleSpellFx(SpellFxPacket msg) {
        ClientSpellFx.play(msg);
        VfxManager.onSpellFx(msg);
    }

    public static void handleSpellHit(SpellHitPacket msg) {
        VfxManager.onSpellHit(msg);
    }

    /** 0.20.0: terrain resonance levels for the HUD and the guide. */
    /** 0.24.0: awakening look of a player, kept in that entity's client-side persistent data. */
    public static void handleAwakenLook(com.placeholder.modid.elementalbg.network.AwakenLookPacket msg) {
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        net.minecraft.world.entity.Entity e = level == null ? null : level.getEntity(msg.entityId());
        if (e != null) {
            e.getPersistentData().putInt(com.placeholder.modid.elementalbg.trial.AwakenLooks.KEY, msg.look());
        }
    }

    public static void handleResonance(com.placeholder.modid.elementalbg.network.SyncResonancePacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ElementalProgressionCapability.get(player).ifPresent(data -> data.setResonance(msg.levels()));
        }
    }

    public static void handleSpellCooldown(SpellCooldownPacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> data.setCooldown(msg.spellId(), gameTime, msg.ticks()));
    }

    public static void handleStaffFx(StaffFxPacket msg) {
        StaffFxManager.add(new StaffEffect(StaffElement.byId(msg.staffId()),
                msg.origin(), msg.direction(), msg.points()));
    }

    public static void handleStaffState(SyncStaffStatePacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.setSelectedStaff(StaffElement.byId(msg.selected()));
            StaffElement[] all = StaffElement.values();
            for (int i = 0; i < all.length && i < msg.cooldowns().length; i++) {
                data.setCooldown(all[i].cooldownKey(), gameTime, msg.cooldowns()[i]);
            }
        });
    }

    static void onClientTick() {
        if (pendingSync == null && pendingStats == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (pendingSync != null) {
            applySync(player, pendingSync);
            pendingSync = null;
        }
        if (pendingStats != null) {
            applyStats(player, pendingStats);
            pendingStats = null;
        }
    }

    static void clear() {
        pendingSync = null;
        pendingStats = null;
        ClientCosts.clear();
        ClientMotion.clear();
    }

    private static void applySync(LocalPlayer player, CompoundTag tag) {
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> data.readSyncTag(tag, gameTime));
        ClientCosts.read(tag.getCompound("Costs"));
    }

    private static void applyStats(LocalPlayer player, SyncStatsPacket msg) {
        ElementalProgressionCapability.get(player).ifPresent(data ->
                data.applyStats(msg.mana(), msg.maxMana()));
    }
}
