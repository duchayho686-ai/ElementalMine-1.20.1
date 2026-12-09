package com.placeholder.modid.elementalbg.client.vfx;

/** Cells of textures/vfx/atlas.png (8x8 grid of 128 px cells since 0.27.0, order of tools/generate_vfx_atlas.py). */
public final class VfxSprite {
    public static final int GLOW = 0;
    public static final int FLARE = 1;
    public static final int RING = 2;
    public static final int BEAM = 3;
    public static final int RUNE = 4;
    public static final int SHARD = 5;
    public static final int SMOKE = 6;
    public static final int FLAME = 7;
    public static final int LEAF = 8;
    public static final int DROP = 9;
    public static final int WAVE = 10;
    public static final int FEATHER = 11;
    public static final int STAR = 12;
    public static final int CRESCENT = 13;
    public static final int HEX = 14;
    public static final int SOLID = 15;
    // 0.9.0 signature sprites
    public static final int SNOWFLAKE = 16;
    public static final int BOLT = 17;
    public static final int EYE = 18;
    public static final int SKULL = 19;
    public static final int NOTE = 20;
    public static final int BUBBLE = 21;
    public static final int PETAL = 22;
    public static final int CLOUD = 23;
    public static final int GEAR = 24;
    public static final int SUN = 25;
    public static final int HOURGLASS = 26;
    public static final int SPIRAL = 27;
    public static final int ARROW = 28;
    public static final int WING = 29;
    public static final int CLOCK = 30;
    public static final int CRACK = 31;
    public static final int TRIANGLE = 32;
    // 0.27.0 gravity sprites
    /** Summoning circle: double ring, inner ring, five-point star. */
    public static final int PENTACLE = 33;
    /** Ring band with twelve star glyphs. */
    public static final int RUNE_BAND = 34;
    /** White forked lightning from the centre. */
    public static final int LIGHTNING_WEB = 35;
    /** Glowing ground fractures. */
    public static final int FISSURE = 36;
    /** Ragged ink plume. */
    public static final int INK = 37;
    /** 0.27.2 shaded (RGB carries light): lit cumulus puff, dark flat underside. */
    public static final int CUMULUS = 38;
    /** 0.27.2 shaded: bumpy fireball billow, bright core, sooty rim. */
    public static final int BILLOW = 39;
    /** 0.27.2 shaded: low-poly rock with lit facets. */
    public static final int BOULDER = 40;
    public static final int GRID = 8;
    /** Inset (in atlas UV) used by stretched beams so bilinear sampling stays inside the cell. */
    public static final float BEAM_INSET = 0.08F / GRID;
    /** One texel of the 1024 px atlas (0.27.0, was 512), so quads never sample the neighbouring cell. */
    public static final float EDGE_INSET = 1.0F / 1024.0F;

    private VfxSprite() {
    }

    public static float u0(int sprite) {
        return (sprite % GRID) / (float) GRID;
    }

    public static float v0(int sprite) {
        return (sprite / GRID) / (float) GRID;
    }

    public static float u1(int sprite) {
        return u0(sprite) + 1.0F / GRID;
    }

    public static float v1(int sprite) {
        return v0(sprite) + 1.0F / GRID;
    }
}
