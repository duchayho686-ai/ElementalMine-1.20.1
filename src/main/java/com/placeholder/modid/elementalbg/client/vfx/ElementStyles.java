package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.client.vfx.ElementStyle.Chunk;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle.Motion;

import java.util.HashMap;
import java.util.Map;

import static com.placeholder.modid.elementalbg.client.vfx.VfxSprite.*;

/**
 * Art direction of the 34 elements. Colors are tuned for additive glow (bright mains, a hot
 * core); dark elements add alpha-blended shadow layers on top.
 */
public final class ElementStyles {
    private static final Map<String, ElementStyle> BY_ID = new HashMap<>();
    private static final ElementStyle FALLBACK = ElementStyle.builder("generic", 0xFFFFFF, 0x9FD8FF, 0xFFFFFF).build();

    static {
        // ---- starter
        add(ElementStyle.builder("fire", 0xFFF3C0, 0xFF5A1F, 0xFFC23F).motif(FLAME, GLOW).motion(Motion.RISE)
                .smoke().shadow(0x2A1A14).spin(1.4F));
        add(ElementStyle.builder("water", 0xE8FBFF, 0x2E8BFF, 0x9FE3FF).motif(DROP, GLOW).motion(Motion.FALL)
                .waves().spin(0.8F));
        add(ElementStyle.builder("grass", 0xF4FFD8, 0x3FBF3F, 0xB5F27A).motif(LEAF, LEAF).motion(Motion.FLUTTER)
                .spin(0.9F));
        // ---- basic
        add(ElementStyle.builder("wind", 0xFFFFFF, 0xBFF4FF, 0x7FE0F0).motif(CRESCENT, GLOW).motion(Motion.SWIRL)
                .spin(2.2F));
        add(ElementStyle.builder("storm", 0xFFFFFF, 0x3FA9FF, 0x9FE8FF).motif(STAR, FLARE).motion(Motion.JITTER)
                .lightning().spin(1.6F));
        add(ElementStyle.builder("earth", 0xF2D7AE, 0x9C6233, 0xC79A5E).motif(SMOKE, SHARD).motion(Motion.FALL)
                .chunk(Chunk.CUBE).smoke().shadow(0x4A3520).spin(0.6F).glow(0.35F));
        add(ElementStyle.builder("sound", 0xFFFFFF, 0xE86BFF, 0xFFC2F5).motif(WAVE, RING).motion(Motion.DRIFT)
                .waves().spin(1.2F));
        // ---- common fusion
        add(ElementStyle.builder("lava", 0xFFE9A0, 0xFF3B00, 0xFF8C1A).motif(FLAME, GLOW).motion(Motion.FALL)
                .chunk(Chunk.CUBE).smoke().shadow(0x2A0E06).spin(0.7F).glow(0.85F));
        add(ElementStyle.builder("ice", 0xFFFFFF, 0x8FDCFF, 0xE6FAFF).motif(SHARD, STAR).motion(Motion.FALL)
                .chunk(Chunk.OCTA).spin(0.8F));
        add(ElementStyle.builder("nature", 0xFFFFE0, 0x2EBE5F, 0xF2E85C).motif(LEAF, STAR).motion(Motion.FLUTTER)
                .lightning().spin(1.0F));
        add(ElementStyle.builder("plasma", 0xFFFFFF, 0xFF3DF2, 0x8A4BFF).motif(GLOW, STAR).motion(Motion.JITTER)
                .lightning().spin(1.8F));
        add(ElementStyle.builder("crystal", 0xFFFFFF, 0x7FF0FF, 0xD9A8FF).motif(SHARD, STAR).motion(Motion.FALL)
                .chunk(Chunk.OCTA).rays().spin(0.9F));
        add(ElementStyle.builder("spirit", 0xFFFFFF, 0x9CFFD9, 0xD8FFF0).motif(GLOW, FEATHER).motion(Motion.ORBIT)
                .spin(1.3F));
        // ---- rare
        // 0.27.0: palette of the dark gravity sphere reference (violet, cool indigo, starlight core; the hot magenta rim
        // is only used by GravityForms so the generic layers do not turn pink)
        add(ElementStyle.builder("gravity", 0xF8ECFF, 0x8828F0, 0x5E1AFF).motif(RING, GLOW).motion(Motion.SINK)
                .dark().lightning().shadow(0x040108).spin(0.7F));
        add(ElementStyle.builder("light", 0xFFFFFF, 0xFFF3B0, 0xFFD54A).motif(FLARE, STAR).motion(Motion.RISE)
                .rays().spin(1.0F));
        add(ElementStyle.builder("darkness", 0xD6B8FF, 0x8A3CC0, 0x4A2A6D).motif(SMOKE, GLOW).motion(Motion.DRIFT)
                .dark().smoke().shadow(0x0A0612).spin(0.8F).glow(0.8F));
        add(ElementStyle.builder("nightmare", 0xFFB0C8, 0xE0245E, 0x7A0A30).motif(CRESCENT, SMOKE).motion(Motion.DRIFT)
                .dark().smoke().shadow(0x14020A).spin(1.1F));
        add(ElementStyle.builder("time", 0xFFFFFF, 0xF0CE6A, 0xFFF1C4).motif(STAR, RING).motion(Motion.ORBIT)
                .clock().spin(0.5F));
        add(ElementStyle.builder("phoenix", 0xFFF6D0, 0xFF7A1A, 0xFFE14A).motif(FEATHER, FLAME).motion(Motion.RISE)
                .rays().spin(1.2F));
        add(ElementStyle.builder("dragon", 0xFFE6B0, 0xFF3030, 0xFFB000).motif(FLAME, SHARD).motion(Motion.RISE)
                .smoke().shadow(0x200606).spin(1.0F));
        // ---- superior
        add(ElementStyle.builder("void", 0xEEDDFF, 0xB07CFF, 0x5B2FA8).motif(GLOW, RING).motion(Motion.SINK)
                .dark().shadow(0x05000A).spin(0.6F));
        add(ElementStyle.builder("spectrum", 0xFFFFFF, 0xFF5CA8, 0x5CE1FF).motif(SHARD, STAR).motion(Motion.FALL)
                .rainbow().rays().chunk(Chunk.OCTA).spin(1.0F));
        add(ElementStyle.builder("space", 0xFFFFFF, 0x8F7BFF, 0x5CC8FF).motif(STAR, GLOW).motion(Motion.ORBIT)
                .dark().shadow(0x040618).spin(0.5F));
        add(ElementStyle.builder("reaper", 0xFFD0D0, 0xE01E1E, 0x8A8A9A).motif(CRESCENT, SMOKE).motion(Motion.DRIFT)
                .dark().smoke().shadow(0x080808).spin(1.6F));
        add(ElementStyle.builder("chaos", 0xFFFFFF, 0xFF2A7A, 0x2BFF9E).motif(SHARD, STAR).motion(Motion.JITTER)
                .lightning().rainbow().spin(2.0F));
        add(ElementStyle.builder("aurora", 0xFFFFFF, 0x4DFFB8, 0xB266FF).motif(GLOW, STAR).motion(Motion.FLUTTER)
                .rays().spin(0.7F));
        add(ElementStyle.builder("explosion", 0xFFF2C0, 0xFF8A00, 0xFF3A10).motif(FLARE, SMOKE).motion(Motion.RISE)
                .smoke().chunk(Chunk.CUBE).shadow(0x2A1A10).spin(1.5F));
        add(ElementStyle.builder("illusion", 0xFFFFFF, 0xC59BFF, 0xFFD6FF).motif(HEX, STAR).motion(Motion.ORBIT)
                .spin(1.1F));
        add(ElementStyle.builder("acid", 0xF4FFB0, 0xA6FF00, 0x5EA800).motif(DROP, SMOKE).motion(Motion.FALL)
                .smoke().shadow(0x1C2A00).spin(0.9F).glow(0.75F));
        add(ElementStyle.builder("angel", 0xFFFFFF, 0xFFF8E8, 0xFFD86A).motif(FEATHER, FLARE).motion(Motion.FLUTTER)
                .rays().spin(0.8F));
        add(ElementStyle.builder("slime", 0xEFFFEF, 0x6BFF6B, 0x2ECC5A).motif(DROP, GLOW).motion(Motion.FALL)
                .spin(0.6F).glow(0.7F));
        add(ElementStyle.builder("technology", 0xFFFFFF, 0x00E5FF, 0x6A7CFF).motif(HEX, STAR).motion(Motion.JITTER)
                .lightning().spin(1.4F));
        add(ElementStyle.builder("creation", 0xFFFFFF, 0xFFB8E6, 0xA6F0FF).motif(STAR, LEAF).motion(Motion.FLUTTER)
                .rays().spin(0.9F));
        add(ElementStyle.builder("solar", 0xFFFFFF, 0xFFB300, 0xFF5A00).motif(FLARE, FLAME).motion(Motion.RISE)
                .rays().spin(1.1F));
    }

    private ElementStyles() {
    }

    private static void add(ElementStyle.Builder b) {
        ElementStyle style = b.build();
        BY_ID.put(style.id, style);
    }

    public static ElementStyle get(String id) {
        ElementStyle style = BY_ID.get(id);
        return style != null ? style : FALLBACK;
    }

    /** Style for an element added by another mod: built once from its two colors. */
    public static ElementStyle getOrCreate(String id, int primary, int secondary) {
        ElementStyle style = BY_ID.get(id);
        if (style == null) {
            style = ElementStyle.builder(id, VfxColor.hot(primary, 0.75F), primary, secondary).build();
            BY_ID.put(id, style);
        }
        return style;
    }
}
