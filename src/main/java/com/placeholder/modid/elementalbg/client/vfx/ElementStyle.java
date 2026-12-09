package com.placeholder.modid.elementalbg.client.vfx;

/**
 * Visual identity of one element: palette, motif sprites, how its debris moves and which
 * extra layers (lightning, dark smoke, 3D chunks, light rays, ripples...) every effect adds.
 * Pure data, shared by all 5 spells of the element; the spell shape decides the composition.
 */
public final class ElementStyle {
    public enum Motion {
        /** Embers / sparks float upward. */
        RISE,
        /** Droplets, rocks: ballistic fall. */
        FALL,
        /** Leaves, feathers: slow fall with sway. */
        FLUTTER,
        /** Spiral around the origin (wind). */
        SWIRL,
        /** Erratic jumps (electricity, glitches). */
        JITTER,
        /** Circle the origin (spirits, stars). */
        ORBIT,
        /** Slow outward drift (smoke, shadows). */
        DRIFT,
        /** Collapse toward the origin (gravity, void). */
        SINK
    }

    public enum Chunk {
        NONE, CUBE, OCTA
    }

    public final String id;
    public final int core;
    public final int main;
    public final int accent;
    /** Dark tint used by alpha-blended smoke / cores. */
    public final int shadow;
    public final int motif;
    public final int motif2;
    public final Motion motion;
    public final Chunk chunk;
    public final boolean lightning;
    public final boolean dark;
    public final boolean smoke;
    public final boolean rays;
    public final boolean waves;
    public final boolean rainbow;
    public final boolean clock;
    public final float spin;
    /** 1 = full glow; lower values make the element matte (rock, dust, sludge). */
    public final float glow;

    private ElementStyle(Builder b) {
        this.id = b.id;
        this.core = b.core;
        this.main = b.main;
        this.accent = b.accent;
        this.shadow = b.shadow;
        this.motif = b.motif;
        this.motif2 = b.motif2;
        this.motion = b.motion;
        this.chunk = b.chunk;
        this.lightning = b.lightning;
        this.dark = b.dark;
        this.smoke = b.smoke;
        this.rays = b.rays;
        this.waves = b.waves;
        this.rainbow = b.rainbow;
        this.clock = b.clock;
        this.spin = b.spin;
        this.glow = b.glow;
    }

    /** Main color, hue-cycled for rainbow styles. */
    public int mainAt(float time, int k) {
        return rainbow ? VfxColor.hue(time * 0.02F + k * 0.13F) : main;
    }

    public int accentAt(float time, int k) {
        return rainbow ? VfxColor.hue(time * 0.02F + k * 0.13F + 0.5F) : accent;
    }

    public static Builder builder(String id, int core, int main, int accent) {
        return new Builder(id, core, main, accent);
    }

    public static final class Builder {
        private final String id;
        private final int core;
        private final int main;
        private final int accent;
        private int shadow = 0x202024;
        private int motif = VfxSprite.GLOW;
        private int motif2 = VfxSprite.STAR;
        private Motion motion = Motion.DRIFT;
        private Chunk chunk = Chunk.NONE;
        private boolean lightning;
        private boolean dark;
        private boolean smoke;
        private boolean rays;
        private boolean waves;
        private boolean rainbow;
        private boolean clock;
        private float spin = 1.0F;
        private float glow = 1.0F;

        private Builder(String id, int core, int main, int accent) {
            this.id = id;
            this.core = core;
            this.main = main;
            this.accent = accent;
        }

        public Builder motif(int a, int b) {
            motif = a;
            motif2 = b;
            return this;
        }

        public Builder motion(Motion m) {
            motion = m;
            return this;
        }

        public Builder chunk(Chunk c) {
            chunk = c;
            return this;
        }

        public Builder shadow(int rgb) {
            shadow = rgb;
            return this;
        }

        public Builder lightning() {
            lightning = true;
            return this;
        }

        public Builder dark() {
            dark = true;
            return this;
        }

        public Builder smoke() {
            smoke = true;
            return this;
        }

        public Builder rays() {
            rays = true;
            return this;
        }

        public Builder waves() {
            waves = true;
            return this;
        }

        public Builder rainbow() {
            rainbow = true;
            return this;
        }

        public Builder clock() {
            clock = true;
            return this;
        }

        public Builder spin(float s) {
            spin = s;
            return this;
        }

        public Builder glow(float g) {
            glow = g;
            return this;
        }

        public ElementStyle build() {
            return new ElementStyle(this);
        }
    }
}
