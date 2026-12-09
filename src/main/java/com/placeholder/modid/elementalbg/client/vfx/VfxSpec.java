package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import com.placeholder.modid.elementalbg.spell.SpellShape;

/** The spell numbers the painter needs (pure data, built once per effect on the client). */
public final class VfxSpec {
    public final SpellShape shape;
    public final int index;
    public final boolean ultimate;
    public final float radius;
    public final float range;
    public final int duration;
    public final int count;

    public VfxSpec(SpellShape shape, int index, boolean ultimate, float radius, float range, int duration, int count) {
        this.shape = shape;
        this.index = index;
        this.ultimate = ultimate;
        this.radius = radius;
        this.range = range;
        this.duration = duration;
        this.count = count;
    }

    public SpellArchetype archetype() {
        return shape.getArchetype();
    }

    /** Visual size of area effects, clamped so tiny spells still read and huge ones stay sane. */
    public float areaRadius() {
        return Math.max(1.2F, Math.min(radius, 48.0F));
    }
}
