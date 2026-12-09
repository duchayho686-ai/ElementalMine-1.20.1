package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 0.25.0: builds (or erases) the floating duel island of a gate realm, dressed in the landscape of the element's
 * nature: a disc of radius {@link #RADIUS} with a rocky underside, 10 features (pillars, spikes or trees) and liquid
 * pools for fiery and watery natures. Everything is deterministic from the slot seed, so the same call in erase mode
 * removes exactly what was placed. Blocks go in with flags 2|16 (no neighbour updates); no falling blocks are used.
 */
public final class ArenaBuilder {
    public static final int RADIUS = 22;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private enum Deco { PILLAR, SPIKE, TREE }

    private record Palette(BlockState[] top, BlockState under, BlockState pillar, @Nullable BlockState cap,
                           @Nullable BlockState pool, int pools, Deco deco, boolean flora) {
    }

    private ArenaBuilder() {
    }

    private static BlockState[] s(Block... blocks) {
        BlockState[] out = new BlockState[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            out[i] = blocks[i].defaultBlockState();
        }
        return out;
    }

    private static Palette palette(ElementNature n) {
        BlockState lava = Blocks.LAVA.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        return switch (n) {
            case BLAZE -> new Palette(s(Blocks.NETHERRACK, Blocks.NETHERRACK, Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE),
                    Blocks.NETHERRACK.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.SHROOMLIGHT.defaultBlockState(),
                    lava, 3, Deco.PILLAR, false);
            case MAGMA -> new Palette(s(Blocks.BASALT, Blocks.MAGMA_BLOCK, Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE),
                    Blocks.BLACKSTONE.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(), Blocks.MAGMA_BLOCK.defaultBlockState(),
                    lava, 6, Deco.SPIKE, false);
            case TIDE -> new Palette(s(Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.SMOOTH_SANDSTONE),
                    Blocks.SANDSTONE.defaultBlockState(), Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState(),
                    water, 5, Deco.PILLAR, false);
            case VERDANT -> new Palette(s(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.PODZOL),
                    Blocks.DIRT.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(),
                    Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), water, 2, Deco.TREE, true);
            case GALE -> new Palette(s(Blocks.CALCITE, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.DIORITE),
                    Blocks.DIORITE.defaultBlockState(), Blocks.QUARTZ_PILLAR.defaultBlockState(), null, null, 0, Deco.PILLAR, false);
            case THUNDER -> new Palette(s(Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.TUFF),
                    Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.CUT_COPPER.defaultBlockState(),
                    Blocks.LIGHTNING_ROD.defaultBlockState(), null, 0, Deco.PILLAR, false);
            case STONE -> new Palette(s(Blocks.STONE, Blocks.STONE, Blocks.COBBLESTONE, Blocks.COARSE_DIRT, Blocks.ANDESITE),
                    Blocks.STONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), null, null, 0, Deco.SPIKE, false);
            case FROST -> new Palette(s(Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE),
                    Blocks.PACKED_ICE.defaultBlockState(), Blocks.PACKED_ICE.defaultBlockState(), null, null, 0, Deco.SPIKE, false);
            case CRYSTAL -> new Palette(s(Blocks.AMETHYST_BLOCK, Blocks.CALCITE, Blocks.SMOOTH_BASALT),
                    Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState(),
                    Blocks.AMETHYST_CLUSTER.defaultBlockState(), null, 0, Deco.SPIKE, false);
            case ECHO -> new Palette(s(Blocks.SCULK, Blocks.SCULK, Blocks.DEEPSLATE, Blocks.DEEPSLATE_BRICKS),
                    Blocks.DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                    Blocks.SOUL_LANTERN.defaultBlockState(), null, 0, Deco.PILLAR, false);
            case RADIANT -> new Palette(s(Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BLOCK,
                    Blocks.SMOOTH_SANDSTONE, Blocks.GOLD_BLOCK), Blocks.SANDSTONE.defaultBlockState(),
                    Blocks.QUARTZ_PILLAR.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState(), null, 0, Deco.PILLAR, false);
            case SHADOW -> new Palette(s(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN),
                    Blocks.BLACKSTONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                    null, 0, Deco.SPIKE, false);
            case VOID -> new Palette(s(Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN, Blocks.END_STONE_BRICKS),
                    Blocks.END_STONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.END_ROD.defaultBlockState(),
                    null, 0, Deco.PILLAR, false);
            case CHRONO -> new Palette(s(Blocks.STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, Blocks.POLISHED_ANDESITE,
                    Blocks.CRACKED_STONE_BRICKS), Blocks.STONE.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
                    Blocks.LANTERN.defaultBlockState(), null, 0, Deco.PILLAR, false);
            case CORROSIVE -> new Palette(s(Blocks.MOSS_BLOCK, Blocks.LIME_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.PACKED_MUD),
                    Blocks.PACKED_MUD.defaultBlockState(), Blocks.MUD_BRICKS.defaultBlockState(), Blocks.SLIME_BLOCK.defaultBlockState(),
                    water, 3, Deco.PILLAR, false);
            case SPIRIT -> new Palette(s(Blocks.SOUL_SOIL, Blocks.SOUL_SOIL, Blocks.SOUL_SAND, Blocks.BASALT),
                    Blocks.BASALT.defaultBlockState(), Blocks.POLISHED_BASALT.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState(),
                    null, 0, Deco.PILLAR, false);
            case ARCANE -> new Palette(s(Blocks.PURPUR_BLOCK, Blocks.PURPUR_BLOCK, Blocks.CRYING_OBSIDIAN, Blocks.AMETHYST_BLOCK),
                    Blocks.OBSIDIAN.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), Blocks.END_ROD.defaultBlockState(),
                    null, 0, Deco.PILLAR, false);
        };
    }

    /** 0.26.0: the floor block a Domain of this nature paints at (x, z). */
    public static BlockState floorBlock(ElementNature n, long seed, int x, int z) {
        BlockState[] top = palette(n).top();
        return top[roll(seed, x, 0, z, top.length)];
    }

    private static long hash(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    private static int roll(long seed, int x, int y, int z, int bound) {
        return (int) Math.floorMod(hash(seed, x, y, z), (long) bound);
    }

    /** Builds the island around {@code c} (c = floor top block), or erases it when {@code erase}. */
    public static void build(ServerLevel level, BlockPos c, ElementNature nature, long seed, boolean erase) {
        Palette p = palette(nature);
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int r = RADIUS + 1;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double edge = RADIUS - roll(seed, dx, 0, dz, 3) * 0.7D;
                if (d > edge) {
                    continue;
                }
                // top block
                BlockState top = p.top[roll(seed, dx, 1, dz, p.top.length)];
                put(level, m.set(c.getX() + dx, c.getY(), c.getZ() + dz), erase ? air : top);
                // underside: a cone that narrows by ~2.2 blocks per layer
                for (int k = 1; k <= 10; k++) {
                    double layer = edge - k * 2.2D + roll(seed, dx, -k, dz, 2);
                    if (d > layer) {
                        break;
                    }
                    put(level, m.set(c.getX() + dx, c.getY() - k, c.getZ() + dz), erase ? air : p.under);
                }
                if (p.flora && d < RADIUS - 1) {
                    int f = roll(seed, dx, 2, dz, 100);
                    BlockState plant = f < 14 ? Blocks.GRASS.defaultBlockState() : f < 17 ? Blocks.POPPY.defaultBlockState()
                            : f < 20 ? Blocks.CORNFLOWER.defaultBlockState() : f < 22 ? Blocks.DANDELION.defaultBlockState() : null;
                    if (plant != null && top.is(Blocks.GRASS_BLOCK)) {
                        put(level, m.set(c.getX() + dx, c.getY() + 1, c.getZ() + dz), erase ? air : plant);
                    }
                }
            }
        }
        // liquid pools (2x2 pits, walled by the floor on every side so nothing flows)
        for (int i = 0; i < p.pools; i++) {
            double a = (i + roll(seed, i, 7, 0, 100) / 100.0D) * Math.PI * 2.0D / Math.max(1, p.pools);
            double rr = 8.0D + roll(seed, i, 8, 0, 9);
            int px = (int) Math.round(Math.cos(a) * rr);
            int pz = (int) Math.round(Math.sin(a) * rr);
            if (Math.abs(px) <= 2) {
                px += px < 0 ? -3 : 3; // keep the fighters' lane free
            }
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    put(level, m.set(c.getX() + px + x, c.getY(), c.getZ() + pz + z), erase ? air : p.pool);
                    put(level, m.set(c.getX() + px + x, c.getY() + 1, c.getZ() + pz + z), air);
                }
            }
        }
        // features
        for (int i = 0; i < 10; i++) {
            double a = (i + 0.5D + (roll(seed, i, 20, 0, 60) - 30) / 100.0D) * Math.PI * 2.0D / 10.0D;
            double rr = 11.0D + roll(seed, i, 21, 0, 8);
            int fx = c.getX() + (int) Math.round(Math.cos(a) * rr);
            int fz = c.getZ() + (int) Math.round(Math.sin(a) * rr);
            int h = 3 + roll(seed, i, 22, 0, 5);
            switch (p.deco) {
                case PILLAR -> {
                    for (int y = 1; y <= h; y++) {
                        put(level, m.set(fx, c.getY() + y, fz), erase ? air : p.pillar);
                    }
                    if (p.cap != null) {
                        put(level, m.set(fx, c.getY() + h + 1, fz), erase ? air : p.cap);
                    }
                }
                case SPIKE -> {
                    int sh = h + 2;
                    for (int y = 1; y <= sh; y++) {
                        double w = 1.8D * (sh - y + 1) / sh;
                        int wi = (int) Math.ceil(w);
                        for (int x = -wi; x <= wi; x++) {
                            for (int z = -wi; z <= wi; z++) {
                                if (x * x + z * z <= w * w) {
                                    put(level, m.set(fx + x, c.getY() + y, fz + z), erase ? air : p.pillar);
                                }
                            }
                        }
                    }
                    if (p.cap != null) {
                        put(level, m.set(fx, c.getY() + sh + 1, fz), erase ? air : p.cap);
                    }
                }
                case TREE -> {
                    for (int y = 1; y <= h + 1; y++) {
                        put(level, m.set(fx, c.getY() + y, fz), erase ? air : p.pillar);
                    }
                    int ly = c.getY() + h + 1;
                    for (int x = -2; x <= 2; x++) {
                        for (int y = -1; y <= 2; y++) {
                            for (int z = -2; z <= 2; z++) {
                                if (x * x + y * y * 2 + z * z <= 6 && !(x == 0 && z == 0 && y <= 0)) {
                                    put(level, m.set(fx + x, ly + y, fz + z), erase ? air : p.cap);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void put(ServerLevel level, BlockPos pos, @Nullable BlockState state) {
        if (state != null) {
            level.setBlock(pos, state, FLAGS);
        }
    }
}
