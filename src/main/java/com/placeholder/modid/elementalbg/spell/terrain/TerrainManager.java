package com.placeholder.modid.elementalbg.spell.terrain;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * Batched Block Queue. Spells only enqueue changes; this class applies at most
 * {@code blockOpsPerTick} of them per level tick with flag 2 (UPDATE_CLIENTS, no neighbour
 * updates / physics cascades) and records them in {@link TerrainRestoreData} for restoration.
 * The queue is keyed by dimension (world state, not player data) and cleared on server stop.
 */
public final class TerrainManager {
    private static final int RESTORE_INTERVAL = 10;
    private static final Map<ResourceKey<Level>, ArrayDeque<BlockOp>> QUEUES = new HashMap<>();

    /** {@code maxHardness}: only blocks at most this hard are removed (0.14.0, stronger elements break more). */
    private record BlockOp(long pos, BlockState state, int restoreTicks, float maxHardness, boolean skin) {
    }

    /** 0.24.0: true while an element shadow's spell runs (server thread): its spells never dig the arena. */
    private static boolean suppressed;

    private TerrainManager() {
    }

    /** Sets the suppress flag and returns the old value (restore it in a finally block). */
    public static boolean suppress(boolean on) {
        boolean was = suppressed;
        suppressed = on;
        return was;
    }

    public static boolean enabled() {
        return ElementalBGConfig.TERRAIN_EFFECTS.get();
    }

    public static void enqueue(ServerLevel level, BlockPos pos, BlockState state, int restoreTicks) {
        enqueue(level, pos, state, restoreTicks, Float.MAX_VALUE);
    }

    public static void enqueue(ServerLevel level, BlockPos pos, BlockState state, int restoreTicks, float maxHardness) {
        if (!enabled() || suppressed) {
            return;
        }
        ArrayDeque<BlockOp> queue = QUEUES.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
        if (queue.size() >= ElementalBGConfig.MAX_QUEUED_BLOCK_OPS.get()) {
            return;
        }
        queue.add(new BlockOp(pos.asLong(), state, Math.max(20, restoreTicks), maxHardness, false));
    }

    /**
     * 0.26.0: re-skins a natural solid block (a Domain's floor): only full, solid, plain blocks (no block entity, not
     * harder than obsidian-class blocks) are swapped, and they come back after {@code restoreTicks}.
     */
    public static void enqueueSkin(ServerLevel level, BlockPos pos, BlockState state, int restoreTicks) {
        if (!enabled() || suppressed) {
            return;
        }
        ArrayDeque<BlockOp> queue = QUEUES.computeIfAbsent(level.dimension(), k -> new ArrayDeque<>());
        if (queue.size() >= ElementalBGConfig.MAX_QUEUED_BLOCK_OPS.get()) {
            return;
        }
        queue.add(new BlockOp(pos.asLong(), state, Math.max(20, restoreTicks), 30.0F, true));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        long gameTime = level.getGameTime();
        ArrayDeque<BlockOp> queue = QUEUES.get(level.dimension());
        if (queue != null && !queue.isEmpty()) {
            TerrainRestoreData data = TerrainRestoreData.get(level);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            int budget = ElementalBGConfig.BLOCK_OPS_PER_TICK.get();
            while (budget-- > 0 && !queue.isEmpty()) {
                apply(level, data, queue.poll(), cursor, gameTime);
            }
        }
        if (gameTime % RESTORE_INTERVAL == 0) {
            TerrainRestoreData data = TerrainRestoreData.get(level);
            if (data.size() > 0) {
                data.processDue(level, gameTime, ElementalBGConfig.BLOCK_RESTORES_PER_TICK.get());
            }
        }
    }

    private static void apply(ServerLevel level, TerrainRestoreData data, BlockOp op, BlockPos.MutableBlockPos cursor,
                              long gameTime) {
        cursor.set(op.pos);
        if (!level.isLoaded(cursor)) {
            return;
        }
        BlockState current = level.getBlockState(cursor);
        if (op.skin) {
            float hardness = current.getDestroySpeed(level, cursor);
            if (current == op.state || current.hasBlockEntity() || hardness < 0.0F || hardness > op.maxHardness
                    || !current.isSolidRender(level, cursor) || !current.getFluidState().isEmpty()) {
                return;
            }
            data.record(op.pos, current, op.state, gameTime + op.restoreTicks);
            level.setBlock(cursor, op.state, Block.UPDATE_CLIENTS);
            return;
        }
        if (!canReplace(level, cursor, current, op.state)
                || (op.state.isAir() && current.getDestroySpeed(level, cursor) > op.maxHardness)) {
            return;
        }
        data.record(op.pos, current, op.state, gameTime + op.restoreTicks);
        level.setBlock(cursor, op.state, Block.UPDATE_CLIENTS);
    }

    private static boolean canReplace(ServerLevel level, BlockPos pos, BlockState current, BlockState target) {
        if (current == target || current.hasBlockEntity()) {
            return false;
        }
        if (current.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        if (target.isAir()) {
            return !current.isAir() && current.getFluidState().isEmpty();
        }
        return current.isAir() || current.canBeReplaced();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUES.clear();
    }
}
