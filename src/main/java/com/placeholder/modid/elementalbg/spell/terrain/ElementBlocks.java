package com.placeholder.modid.elementalbg.spell.terrain;

import com.placeholder.modid.elementalbg.element.Element;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Vanilla block used for an element's temporary walls / pillars / crater floors.
 * Elements without a fitting material get the stained glass closest to their primary color.
 */
public final class ElementBlocks {
    private static final int[] GLASS_COLORS = {
            0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21
    };
    private static final Block[] GLASS = {
            Blocks.WHITE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS,
            Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS,
            Blocks.PINK_STAINED_GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.LIGHT_GRAY_STAINED_GLASS,
            Blocks.CYAN_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS,
            Blocks.BROWN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.RED_STAINED_GLASS,
            Blocks.BLACK_STAINED_GLASS
    };

    private ElementBlocks() {
    }

    public static BlockState wallBlock(Element element) {
        return switch (element.getId()) {
            case "earth", "gravity" -> Blocks.PACKED_MUD.defaultBlockState();
            case "lava" -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case "ice", "aurora" -> Blocks.PACKED_ICE.defaultBlockState();
            case "crystal", "spectrum" -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case "creation", "angel" -> Blocks.SMOOTH_QUARTZ.defaultBlockState();
            case "slime" -> Blocks.SLIME_BLOCK.defaultBlockState();
            case "grass", "nature" -> Blocks.MOSS_BLOCK.defaultBlockState();
            case "technology" -> Blocks.IRON_BLOCK.defaultBlockState();
            default -> nearestGlass(element.getPrimaryColor()).defaultBlockState();
        };
    }

    @Nullable
    public static BlockState craterFloor(Element element) {
        return switch (element.getId()) {
            case "lava", "fire", "solar", "explosion", "phoenix", "dragon" -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case "ice" -> Blocks.PACKED_ICE.defaultBlockState();
            case "acid" -> Blocks.SLIME_BLOCK.defaultBlockState();
            default -> null;
        };
    }

    private static Block nearestGlass(int rgb) {
        int best = 0;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < GLASS_COLORS.length; i++) {
            int c = GLASS_COLORS[i];
            long dr = ((rgb >> 16) & 0xFF) - ((c >> 16) & 0xFF);
            long dg = ((rgb >> 8) & 0xFF) - ((c >> 8) & 0xFF);
            long db = (rgb & 0xFF) - (c & 0xFF);
            long d = dr * dr + dg * dg + db * db;
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return GLASS[best];
    }
}
