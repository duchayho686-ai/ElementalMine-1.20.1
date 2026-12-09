package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 0.25.0: the gate realm, one void dimension ({@code elementalbg:gate_realm}) holding up to {@link #SLOTS} duel islands
 * on a line 512 blocks apart. A duel takes a free slot; when the slot was used before, the old island is erased first
 * (the builder is deterministic, so it only touches its own blocks). The nature of the island in each slot is saved;
 * which slots are busy lives only in memory (a restart ends every duel).
 * <p>
 * The realm is not a datapack dimension: a datapack {@code dimension/} entry marks every world as using "experimental
 * settings" and vanilla then warns on load. Instead the level is created while the server starts (the same steps
 * MinecraftServer.createLevels takes for extra dimensions), so it never enters level.dat. Its type still comes from
 * {@code data/elementalbg/dimension_type/gate_realm.json}, which clients receive with the registries.
 */
public final class GateRealm {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, ElementalBG.id("gate_realm"));
    public static final int SLOTS = 64;
    public static final int FLOOR_Y = 100;
    private static final int SPACING = 512;

    public static final ResourceKey<DimensionType> TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, ElementalBG.id("gate_realm"));
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String GENERATOR = "{\"type\":\"minecraft:flat\",\"settings\":{\"biome\":\"minecraft:the_void\","
            + "\"layers\":[],\"lakes\":false,\"features\":false,\"structure_overrides\":[]}}";
    private static final ChunkProgressListener QUIET = new ChunkProgressListener() {
        @Override
        public void updateSpawnPos(ChunkPos pos) {
        }

        @Override
        public void onStatusChange(ChunkPos pos, @Nullable ChunkStatus status) {
        }

        @Override
        public void start() {
        }

        @Override
        public void stop() {
        }
    };

    private GateRealm() {
    }

    /** Creates the realm before any player joins, so a player saved inside it loads back into it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStarted(ServerStartedEvent event) {
        create(event.getServer());
    }

    @Nullable
    private static ServerLevel create(MinecraftServer server) {
        ServerLevel existing = server.getLevel(KEY);
        if (existing != null) {
            return existing;
        }
        try {
            Holder<DimensionType> type = server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).getHolder(TYPE).orElse(null);
            ChunkGenerator generator = ChunkGenerator.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()),
                    JsonParser.parseString(GENERATOR)).result().orElse(null);
            if (type == null || generator == null) {
                LOGGER.error("Gate realm: dimension type or generator missing, gates are disabled");
                return null;
            }
            WorldData world = server.getWorldData();
            ServerLevel overworld = server.overworld();
            LevelStorageSource.LevelStorageAccess storage = ObfuscationReflectionHelper.getPrivateValue(MinecraftServer.class,
                    server, "f_129744_");
            ServerLevel realm = new ServerLevel(server, Util.backgroundExecutor(), storage,
                    new DerivedLevelData(world, world.overworldData()), KEY, new LevelStem(type, generator), QUIET,
                    world.isDebugWorld(), BiomeManager.obfuscateSeed(world.worldGenOptions().seed()), List.of(), false,
                    overworld.getRandomSequences());
            overworld.getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(realm.getWorldBorder()));
            server.forgeGetWorldMap().put(KEY, realm);
            server.markWorldsDirty();
            MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(realm));
            return realm;
        } catch (RuntimeException ex) {
            LOGGER.error("Gate realm: could not create the realm level, gates are disabled", ex);
            return null;
        }
    }

    @Nullable
    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static boolean isRealm(Level level) {
        return level.dimension() == KEY;
    }

    public static BlockPos center(int slot) {
        return new BlockPos(slot * SPACING + 8, FLOOR_Y, 8);
    }

    /** Takes a free slot, clears its old island and builds a new one of this nature. Returns the slot or -1. */
    public static int open(ServerLevel realm, ElementNature nature) {
        Data data = data(realm);
        for (int k = 0; k < SLOTS; k++) {
            int slot = (data.next + k) % SLOTS;
            if (data.busy[slot]) {
                continue;
            }
            data.next = (slot + 1) % SLOTS;
            data.busy[slot] = true;
            BlockPos c = center(slot);
            if (data.nature[slot] >= 0) {
                ArenaBuilder.build(realm, c, ElementNature.values()[data.nature[slot]], seed(slot), true);
            }
            ArenaBuilder.build(realm, c, nature, seed(slot), false);
            data.nature[slot] = (byte) nature.ordinal();
            data.setDirty();
            return slot;
        }
        return -1;
    }

    public static void release(MinecraftServer server, int slot) {
        ServerLevel realm = level(server);
        if (realm != null && slot >= 0 && slot < SLOTS) {
            data(realm).busy[slot] = false;
        }
    }

    /** Slot whose island contains this position, or -1. */
    public static int slotAt(double x) {
        int slot = (int) Math.floor((x - 8 + SPACING / 2.0D) / SPACING);
        return slot >= 0 && slot < SLOTS ? slot : -1;
    }

    private static long seed(int slot) {
        return 0x5EEDL * 31 + slot * 7919L;
    }

    private static Data data(ServerLevel realm) {
        return realm.getDataStorage().computeIfAbsent(Data::load, Data::new, ElementalBG.MODID + "_gate_realm");
    }

    static final class Data extends SavedData {
        int next;
        final byte[] nature = new byte[SLOTS];
        final boolean[] busy = new boolean[SLOTS];

        Data() {
            java.util.Arrays.fill(nature, (byte) -1);
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            d.next = Math.floorMod(tag.getInt("Next"), SLOTS);
            byte[] n = tag.getByteArray("Nature");
            for (int i = 0; i < Math.min(n.length, SLOTS); i++) {
                d.nature[i] = n[i] < ElementNature.values().length ? n[i] : -1;
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putInt("Next", next);
            tag.putByteArray("Nature", nature);
            return tag;
        }
    }
}
