package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellHitPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Arrays;

/**
 * Collects the entities every spell damaged during the current server tick and sends them as
 * ONE {@link SpellHitPacket} per spell per tick (not one per target). Transient per-tick buffer
 * only: it never stores player data and is emptied at the end of every tick and on shutdown.
 */
public final class SpellHitFeed {
    private static final int MAX_BATCHES = 32;
    private static final double SEND_RADIUS = 64.0D;

    private static final Batch[] BATCHES = new Batch[MAX_BATCHES];
    private static int batchCount;

    static {
        for (int i = 0; i < MAX_BATCHES; i++) {
            BATCHES[i] = new Batch();
        }
    }

    private SpellHitFeed() {
    }

    /** Called by {@link SpellDamage#hurt} after a successful hit. Server thread only. */
    static void record(ServerLevel level, Spell spell, LivingEntity target) {
        Batch batch = null;
        for (int i = 0; i < batchCount; i++) {
            Batch b = BATCHES[i];
            if (b.spell == spell && b.level == level) {
                batch = b;
                break;
            }
        }
        if (batch == null) {
            if (batchCount >= MAX_BATCHES) {
                return;
            }
            batch = BATCHES[batchCount++];
            batch.level = level;
            batch.spell = spell;
            batch.count = 0;
            batch.x = target.getX();
            batch.y = target.getY();
            batch.z = target.getZ();
        }
        if (batch.count >= SpellHitPacket.MAX_TARGETS) {
            return;
        }
        int id = target.getId();
        for (int i = 0; i < batch.count; i++) {
            if (batch.ids[i] == id) {
                return;
            }
        }
        batch.ids[batch.count++] = id;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || batchCount == 0) {
            return;
        }
        for (int i = 0; i < batchCount; i++) {
            Batch b = BATCHES[i];
            if (b.count > 0 && b.level != null && b.spell != null) {
                ElementalBGNetwork.sendToNear(b.level, b.x, b.y, b.z, SEND_RADIUS,
                        new SpellHitPacket(b.spell.getElement().getNetworkIndex(), b.spell.getIndex(),
                                Arrays.copyOf(b.ids, b.count)));
            }
            b.clear();
        }
        batchCount = 0;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        for (int i = 0; i < MAX_BATCHES; i++) {
            BATCHES[i].clear();
        }
        batchCount = 0;
    }

    private static final class Batch {
        ServerLevel level;
        Spell spell;
        final int[] ids = new int[SpellHitPacket.MAX_TARGETS];
        int count;
        double x;
        double y;
        double z;

        void clear() {
            level = null;
            spell = null;
            count = 0;
        }
    }
}
