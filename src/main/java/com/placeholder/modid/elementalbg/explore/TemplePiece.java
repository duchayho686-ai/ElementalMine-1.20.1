package com.placeholder.modid.elementalbg.explore;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.ElementReactions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * 0.19.0: the one piece of an Element Temple, built in code. 13x13 floor with a rim, eight pillars topped with a
 * light, a ring beam between the pillar tops, a 3x3 dais with the altar in the middle and two loot chests. The
 * palette follows the element's essence. Coordinates are local (0..12, y 0 = floor) from the bounding box corner.
 */
public class TemplePiece extends StructurePiece {
    public static final int SIZE = 13;
    private static final int HEIGHT = 8;
    /** Most the ground may rise or fall under the corners; the foundation reaches this deep. */
    public static final int MAX_SLOPE = 6;
    private static final int DEPTH = MAX_SLOPE + 3;
    public static final ResourceLocation LOOT = ElementalBG.id("chests/elemental_temple");
    private final String element;

    public TemplePiece(BlockPos origin, String element) {
        super(ElementalBGRegistries.TEMPLE_PIECE.get(), 0,
                new BoundingBox(origin.getX(), origin.getY() - DEPTH, origin.getZ(), origin.getX() + SIZE - 1,
                        origin.getY() + HEIGHT, origin.getZ() + SIZE - 1));
        this.element = element;
    }

    public TemplePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ElementalBGRegistries.TEMPLE_PIECE.get(), tag);
        this.element = tag.getString("Element");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Element", element);
    }

    /** floor, rim, pillar, light, beam. */
    private BlockState[] palette() {
        var e = ElementRegistry.get(element);
        ElementReactions.Essence ess = e == null ? ElementReactions.Essence.HEAT : ElementReactions.of(e);
        Block[] b = switch (ess) {
            case HEAT -> new Block[]{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.MAGMA_BLOCK, Blocks.RED_NETHER_BRICKS,
                    Blocks.SHROOMLIGHT, Blocks.NETHER_BRICKS};
            case WATER -> new Block[]{Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE,
                    Blocks.SEA_LANTERN, Blocks.DARK_PRISMARINE};
            case COLD -> new Block[]{Blocks.POLISHED_DIORITE, Blocks.BLUE_ICE, Blocks.PACKED_ICE, Blocks.SEA_LANTERN,
                    Blocks.BLUE_ICE};
            case VOLT -> new Block[]{Blocks.WAXED_CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER,
                    Blocks.WAXED_WEATHERED_COPPER, Blocks.OCHRE_FROGLIGHT, Blocks.WAXED_OXIDIZED_CUT_COPPER};
            case EARTH -> new Block[]{Blocks.PACKED_MUD, Blocks.POLISHED_GRANITE, Blocks.MUD_BRICKS, Blocks.GLOWSTONE,
                    Blocks.POLISHED_GRANITE};
            case AIR -> new Block[]{Blocks.CALCITE, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.QUARTZ_PILLAR,
                    Blocks.SEA_LANTERN, Blocks.SMOOTH_QUARTZ};
            case NATURE -> new Block[]{Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK, Blocks.STRIPPED_JUNGLE_LOG,
                    Blocks.VERDANT_FROGLIGHT, Blocks.FLOWERING_AZALEA_LEAVES};
            case LIGHT -> new Block[]{Blocks.SMOOTH_QUARTZ, Blocks.GOLD_BLOCK, Blocks.CHISELED_QUARTZ_BLOCK,
                    Blocks.GLOWSTONE, Blocks.SMOOTH_QUARTZ};
            case DARK -> new Block[]{Blocks.POLISHED_BLACKSTONE, Blocks.OBSIDIAN, Blocks.DEEPSLATE_TILES,
                    Blocks.CRYING_OBSIDIAN, Blocks.POLISHED_BLACKSTONE_BRICKS};
            default -> new Block[]{Blocks.END_STONE_BRICKS, Blocks.AMETHYST_BLOCK, Blocks.PURPUR_PILLAR,
                    Blocks.PEARLESCENT_FROGLIGHT, Blocks.PURPUR_BLOCK};
        };
        BlockState[] s = new BlockState[b.length];
        for (int i = 0; i < b.length; i++) {
            s[i] = b[i].defaultBlockState();
            if (s[i].hasProperty(LeavesBlock.PERSISTENT)) {
                s[i] = s[i].setValue(LeavesBlock.PERSISTENT, true);
            }
        }
        return s;
    }

    private void put(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        BlockPos p = new BlockPos(boundingBox.minX() + x, boundingBox.minY() + DEPTH + y, boundingBox.minZ() + z);
        if (box.isInside(p)) {
            level.setBlock(p, state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        BlockState[] pal = palette();
        BlockState floor = pal[0], rim = pal[1], pillar = pal[2], light = pal[3], beam = pal[4];
        BlockState air = Blocks.AIR.defaultBlockState();
        int baseY = boundingBox.minY() + DEPTH;
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                // clear the space above, then the floor, then a foundation down to the ground
                for (int y = 1; y <= HEIGHT; y++) {
                    put(level, box, x, y, z, air);
                }
                boolean edge = x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
                boolean lamp = (x == 3 || x == 9) && (z == 3 || z == 9);
                put(level, box, x, 0, z, edge ? rim : lamp ? light : floor);
                BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(boundingBox.minX() + x, baseY - 1,
                        boundingBox.minZ() + z);
                for (int d = 1; d <= DEPTH && box.isInside(m); d++) {
                    BlockState below = level.getBlockState(m);
                    if (!below.isAir() && below.getFluidState().isEmpty() && !below.canBeReplaced()) {
                        break;
                    }
                    level.setBlock(m, rim, 2);
                    m.move(0, -1, 0);
                }
            }
        }
        // pillars with a light on top, then the ring beam on y 6
        int[][] pillars = {{1, 1}, {1, 6}, {1, 11}, {6, 1}, {6, 11}, {11, 1}, {11, 6}, {11, 11}};
        for (int[] p : pillars) {
            for (int y = 1; y <= 5; y++) {
                put(level, box, p[0], y, p[1], pillar);
            }
            put(level, box, p[0], 6, p[1], light);
        }
        for (int i = 2; i <= 10; i++) {
            if (i == 6) {
                continue;
            }
            put(level, box, i, 6, 1, beam);
            put(level, box, i, 6, 11, beam);
            put(level, box, 1, 6, i, beam);
            put(level, box, 11, 6, i, beam);
        }
        // dais and altar
        for (int x = 5; x <= 7; x++) {
            for (int z = 5; z <= 7; z++) {
                put(level, box, x, 1, z, rim);
            }
        }
        BlockPos altar = new BlockPos(boundingBox.minX() + 6, baseY + 2, boundingBox.minZ() + 6);
        if (box.isInside(altar)) {
            level.setBlock(altar, ElementalBGRegistries.ELEMENT_ALTAR.get().defaultBlockState(), 2);
            if (level.getBlockEntity(altar) instanceof AltarBlockEntity be) {
                be.setElement(element);
            }
        }
        createChest(level, box, random, new BlockPos(boundingBox.minX() + 2, baseY + 1, boundingBox.minZ() + 10), LOOT, null);
        createChest(level, box, random, new BlockPos(boundingBox.minX() + 10, baseY + 1, boundingBox.minZ() + 2), LOOT, null);
    }
}
