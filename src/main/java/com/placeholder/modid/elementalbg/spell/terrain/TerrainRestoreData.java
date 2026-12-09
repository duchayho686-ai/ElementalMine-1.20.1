package com.placeholder.modid.elementalbg.spell.terrain;

import com.placeholder.modid.elementalbg.ElementalBG;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.PriorityQueue;

/**
 * Per-dimension record of every temporary block change: original state, the state we placed and
 * when to restore it. Persisted as SavedData, so craters/walls are restored even after a restart.
 * A block is only restored if it still holds the state we placed (never overwrites player builds).
 */
public final class TerrainRestoreData extends SavedData {
    private static final String NAME = ElementalBG.MODID + "_terrain_restore";
    private static final long UNLOADED_RETRY_TICKS = 200L;

    private final Long2ObjectOpenHashMap<Entry> entries = new Long2ObjectOpenHashMap<>();
    private final PriorityQueue<Entry> byTime = new PriorityQueue<>((a, b) -> Long.compare(a.restoreAt, b.restoreAt));
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private static final class Entry {
        final long pos;
        final BlockState original;
        final BlockState placed;
        final long restoreAt;

        Entry(long pos, BlockState original, BlockState placed, long restoreAt) {
            this.pos = pos;
            this.original = original;
            this.placed = placed;
            this.restoreAt = restoreAt;
        }
    }

    public TerrainRestoreData() {
    }

    public static TerrainRestoreData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> load(level, tag), TerrainRestoreData::new, NAME);
    }

    /**
     * Records a change. If the position was already changed by an earlier spell, the very first
     * original state is kept and the restore time extended.
     */
    public void record(long pos, BlockState original, BlockState placed, long restoreAt) {
        Entry existing = entries.get(pos);
        Entry entry = existing == null
                ? new Entry(pos, original, placed, restoreAt)
                : new Entry(pos, existing.original, placed, Math.max(existing.restoreAt, restoreAt));
        entries.put(pos, entry);
        byTime.add(entry);
        setDirty();
    }

    public int size() {
        return entries.size();
    }

    /** Restores up to {@code max} due blocks with flag 2. Stale queue items are skipped lazily. */
    public void processDue(ServerLevel level, long gameTime, int max) {
        int done = 0;
        while (done < max && !byTime.isEmpty() && byTime.peek().restoreAt <= gameTime) {
            Entry entry = byTime.poll();
            if (entries.get(entry.pos) != entry) {
                continue;
            }
            cursor.set(entry.pos);
            done++;
            if (!level.isLoaded(cursor)) {
                Entry retry = new Entry(entry.pos, entry.original, entry.placed, gameTime + UNLOADED_RETRY_TICKS);
                entries.put(entry.pos, retry);
                byTime.add(retry);
                continue;
            }
            if (level.getBlockState(cursor) == entry.placed) {
                level.setBlock(cursor, entry.original, Block.UPDATE_CLIENTS);
            }
            entries.remove(entry.pos);
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Entry entry : entries.values()) {
            CompoundTag e = new CompoundTag();
            e.putLong("P", entry.pos);
            e.put("O", NbtUtils.writeBlockState(entry.original));
            e.put("N", NbtUtils.writeBlockState(entry.placed));
            e.putLong("T", entry.restoreAt);
            list.add(e);
        }
        tag.put("Entries", list);
        return tag;
    }

    private static TerrainRestoreData load(ServerLevel level, CompoundTag tag) {
        TerrainRestoreData data = new TerrainRestoreData();
        HolderGetter<Block> blocks = level.holderLookup(Registries.BLOCK);
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            Entry entry = new Entry(e.getLong("P"), NbtUtils.readBlockState(blocks, e.getCompound("O")),
                    NbtUtils.readBlockState(blocks, e.getCompound("N")), e.getLong("T"));
            data.entries.put(entry.pos, entry);
            data.byTime.add(entry);
        }
        return data;
    }
}
