package com.placeholder.modid.elementalbg.explore;

import com.mojang.serialization.Codec;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraftforge.common.Tags;

import java.util.Optional;

/**
 * 0.19.0: Element Temple, a small open shrine (13x13) on dry, fairly flat land. Its element follows the biome
 * (deserts fire, snow ice, swamps water, forests nature, mountains earth or wind, dark forests darkness...), with
 * a 1 in 8 chance of any of the 10 guardian elements. One procedural piece, no template files.
 */
public class TempleStructure extends Structure {
    public static final Codec<TempleStructure> CODEC = simpleCodec(TempleStructure::new);

    public TempleStructure(StructureSettings settings) {
        super(settings);
    }

    /** Up to 5 spots in and around the chunk (center, then 24 blocks off each way); the first dry, flat one wins. */
    private static final int[][] TRIES = {{0, 0}, {24, 0}, {-24, 0}, {0, 24}, {0, -24}};

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        for (int[] t : TRIES) {
            Optional<GenerationStub> stub = tryAt(ctx, ctx.chunkPos().getMinBlockX() + 2 + t[0],
                    ctx.chunkPos().getMinBlockZ() + 2 + t[1]);
            if (stub.isPresent()) {
                return stub;
            }
        }
        return Optional.empty();
    }

    private Optional<GenerationStub> tryAt(GenerationContext ctx, int x, int z) {
        int s = TemplePiece.SIZE - 1;
        int y = height(ctx, x + s / 2, z + s / 2);
        if (y < ctx.chunkGenerator().getSeaLevel()) {
            return Optional.empty();
        }
        int[][] corners = {{x, z}, {x + s, z}, {x, z + s}, {x + s, z + s}};
        for (int[] c : corners) {
            int h = height(ctx, c[0], c[1]);
            if (Math.abs(h - y) > TemplePiece.MAX_SLOPE || h < ctx.chunkGenerator().getSeaLevel() - 1
                    || !ctx.chunkGenerator().getBaseColumn(c[0], c[1], ctx.heightAccessor(), ctx.randomState())
                    .getBlock(h).getFluidState().isEmpty()) {
                return Optional.empty();
            }
        }
        NoiseColumn column = ctx.chunkGenerator().getBaseColumn(x + s / 2, z + s / 2, ctx.heightAccessor(), ctx.randomState());
        if (!column.getBlock(y).getFluidState().isEmpty()) {
            return Optional.empty();
        }
        Holder<Biome> biome = ctx.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x + s / 2),
                QuartPos.fromBlock(y), QuartPos.fromBlock(z + s / 2), ctx.randomState().sampler());
        String element = pick(biome, ctx.random());
        BlockPos origin = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(origin, b -> b.addPiece(new TemplePiece(origin, element))));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(),
                ctx.randomState());
    }

    static String pick(Holder<Biome> biome, WorldgenRandom random) {
        if (random.nextInt(8) == 0) {
            return GuardianEntity.ELEMENTS[random.nextInt(GuardianEntity.ELEMENTS.length)];
        }
        if (biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Tags.Biomes.IS_COLD)) {
            return "ice";
        }
        if (biome.is(Tags.Biomes.IS_HOT) && biome.is(Tags.Biomes.IS_DRY) || biome.is(BiomeTags.IS_BADLANDS)) {
            return "fire";
        }
        if (biome.is(Tags.Biomes.IS_SWAMP) || biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_RIVER)) {
            return "water";
        }
        if (biome.is(Tags.Biomes.IS_SPOOKY)) {
            return "darkness";
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(Tags.Biomes.IS_MOUNTAIN)) {
            return random.nextBoolean() ? "earth" : "wind";
        }
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(Tags.Biomes.IS_DENSE)) {
            return "nature";
        }
        if (biome.is(Tags.Biomes.IS_PLAINS) || biome.is(BiomeTags.IS_SAVANNA)) {
            return random.nextBoolean() ? "storm" : "light";
        }
        String[] any = {"earth", "wind", "storm", "light", "space"};
        return any[random.nextInt(any.length)];
    }

    @Override
    public StructureType<?> type() {
        return ElementalBGRegistries.TEMPLE_STRUCTURE.get();
    }
}
