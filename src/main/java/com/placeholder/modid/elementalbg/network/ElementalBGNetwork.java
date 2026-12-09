package com.placeholder.modid.elementalbg.network;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * All packets of the module. The host mod passes its own channel + first free id to
 * {@link #registerPackets(SimpleChannel, int)} and gets the next free id back, so ids
 * never collide with other modules sharing the channel.
 */
public final class ElementalBGNetwork {
    public static final String PROTOCOL_VERSION = "20";
    /** Spell VFX packets are only sent to players within this radius. */
    public static final double FX_RADIUS = 128.0D;

    private static SimpleChannel channel;

    private ElementalBGNetwork() {
    }

    /** Creates a dedicated channel for standalone use (not needed when merged into a host mod). */
    public static SimpleChannel createStandaloneChannel() {
        return NetworkRegistry.newSimpleChannel(ElementalBG.id("main"),
                () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
    }

    public static int registerPackets(SimpleChannel simpleChannel, int startId) {
        if (channel != null) {
            throw new IllegalStateException("ElementalBG packets already registered");
        }
        channel = simpleChannel;
        int id = startId;

        // ---- server -> client
        simpleChannel.messageBuilder(SyncProgressionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncProgressionPacket::encode)
                .decoder(SyncProgressionPacket::decode)
                .consumerMainThread(SyncProgressionPacket::handle)
                .add();
        simpleChannel.messageBuilder(SyncStatsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatsPacket::encode)
                .decoder(SyncStatsPacket::decode)
                .consumerMainThread(SyncStatsPacket::handle)
                .add();
        simpleChannel.messageBuilder(SpellFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SpellFxPacket::encode)
                .decoder(SpellFxPacket::decode)
                .consumerMainThread(SpellFxPacket::handle)
                .add();
        simpleChannel.messageBuilder(StaffFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StaffFxPacket::encode)
                .decoder(StaffFxPacket::decode)
                .consumerMainThread(StaffFxPacket::handle)
                .add();
        simpleChannel.messageBuilder(SyncStaffStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStaffStatePacket::encode)
                .decoder(SyncStaffStatePacket::decode)
                .consumerMainThread(SyncStaffStatePacket::handle)
                .add();

        // ---- client -> server
        simpleChannel.messageBuilder(ProgressionActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ProgressionActionPacket::encode)
                .decoder(ProgressionActionPacket::decode)
                .consumerMainThread(ProgressionActionPacket::handle)
                .add();
        simpleChannel.messageBuilder(ToggleCombatModePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleCombatModePacket::encode)
                .decoder(ToggleCombatModePacket::decode)
                .consumerMainThread(ToggleCombatModePacket::handle)
                .add();
        simpleChannel.messageBuilder(StaffActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StaffActionPacket::encode)
                .decoder(StaffActionPacket::decode)
                .consumerMainThread(StaffActionPacket::handle)
                .add();

        // ---- phase 2 (appended to keep earlier ids stable)
        simpleChannel.messageBuilder(CastSpellPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CastSpellPacket::encode)
                .decoder(CastSpellPacket::decode)
                .consumerMainThread(CastSpellPacket::handle)
                .add();
        simpleChannel.messageBuilder(SpellCooldownPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SpellCooldownPacket::encode)
                .decoder(SpellCooldownPacket::decode)
                .consumerMainThread(SpellCooldownPacket::handle)
                .add();

        // ---- phase 5
        simpleChannel.messageBuilder(SpellHitPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SpellHitPacket::encode)
                .decoder(SpellHitPacket::decode)
                .consumerMainThread(SpellHitPacket::handle)
                .add();

        // ---- 0.10.0
        simpleChannel.messageBuilder(DashMotionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DashMotionPacket::encode)
                .decoder(DashMotionPacket::decode)
                .consumerMainThread(DashMotionPacket::handle)
                .add();

        // ---- 0.20.0
        simpleChannel.messageBuilder(SyncResonancePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncResonancePacket::encode)
                .decoder(SyncResonancePacket::decode)
                .consumerMainThread(SyncResonancePacket::handle)
                .add();
        // 0.24.0: awakening looks
        simpleChannel.messageBuilder(AwakenLookPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AwakenLookPacket::encode)
                .decoder(AwakenLookPacket::decode)
                .consumerMainThread(AwakenLookPacket::handle)
                .add();
        // 0.25.0: gate realm environment
        simpleChannel.messageBuilder(RealmEnvPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RealmEnvPacket::encode)
                .decoder(RealmEnvPacket::decode)
                .consumerMainThread(RealmEnvPacket::handle)
                .add();

        return id;
    }

    private static SimpleChannel channel() {
        if (channel == null) {
            throw new IllegalStateException("ElementalBG network used before registerPackets()");
        }
        return channel;
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        channel().send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToTrackingAndSelf(Entity entity, Object message) {
        channel().send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }

    public static void sendToNear(ServerLevel level, double x, double y, double z, double radius, Object message) {
        ResourceKey<Level> dimension = level.dimension();
        channel().send(PacketDistributor.NEAR.with(PacketDistributor.TargetPoint.p(x, y, z, radius, dimension)), message);
    }

    /** One packet per spell event: position + look + ids. VFX and sound are built on the client. */
    public static void sendSpellFx(ServerLevel level, SpellFxPacket packet) {
        sendToNear(level, packet.x(), packet.y(), packet.z(), FX_RADIUS, packet);
    }

    public static void sendToServer(Object message) {
        channel().sendToServer(message);
    }
}
