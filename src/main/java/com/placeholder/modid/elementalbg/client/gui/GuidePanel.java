package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementTier;
import com.placeholder.modid.elementalbg.spell.Aftermath;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SummonRole;
import com.placeholder.modid.elementalbg.spell.TerrainResonance;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 0.20.0 tab "Cẩm Nang" (guide) of the element menu. Left: chapters. Right: the chapter as wrapped, scrollable text.
 * Static chapters come from the language file ({@code guide.elementalbg.<chapter>.<n>}; a line starting with "#" is a
 * heading, "-" a bullet, "!" a tip). Three chapters are built live from the game data: the spell encyclopedia (pick
 * an element, see its 6 spells with real numbers and summons), terrain resonance (where each of your elements
 * resonates and its level right now) and the elements list.
 * <p>
 * The wrapped lines are cached and rebuilt only when the chapter, element or width changes (no per-frame splitting).
 */
@OnlyIn(Dist.CLIENT)
final class GuidePanel {
    static final String[] CHAPTERS = {"start", "controls", "skills", "spells", "summons", "resonance", "combo", "mastery",
            "resources", "boss", "gates", "domain", "commands"};
    static final int CH_SPELLS = 3;
    static final int CH_RESONANCE = 5;
    static final int NAV_X = 8;
    static final int NAV_Y = 36;
    static final int NAV_W = 112;
    static final int NAV_ROW = 16;
    static final int TEXT_X = 128;
    static final int TEXT_Y = 38;
    static final int LINE = 10;
    static final int CELL = 15;
    static final int GRID_COLS = 17;
    private static final String K = "guide." + ElementalBG.MODID + ".";

    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private final List<Integer> indents = new ArrayList<>();
    private int builtChapter = -1;
    private String builtElement = "";
    private int builtWidth = -1;
    private long builtStamp = -1L;
    int chapter;
    int scroll;
    Element element;

    void reset() {
        builtChapter = -1;
    }

    // ------------------------------------------------------------------ layout helpers

    static int textW(int w) {
        return w - TEXT_X - 10;
    }

    private static int gridRows() {
        return (ElementRegistry.size() + GRID_COLS - 1) / GRID_COLS;
    }

    /** Height of the element picker drawn above the encyclopedia text. */
    static int pickerH(int chapter) {
        return chapter == CH_SPELLS ? gridRows() * CELL + 6 : 0;
    }

    static int visibleLines(int h, int chapter) {
        return (h - TEXT_Y - 10 - pickerH(chapter)) / LINE;
    }

    int maxScroll(int h) {
        return Math.max(0, lines.size() - visibleLines(h, chapter));
    }

    int chapterAt(int left, int top, double mx, double my) {
        if (mx < left + NAV_X || mx >= left + NAV_X + NAV_W || my < top + NAV_Y) {
            return -1;
        }
        int r = (int) ((my - top - NAV_Y) / NAV_ROW);
        return r >= 0 && r < CHAPTERS.length ? r : -1;
    }

    Element elementAt(int left, int top, double mx, double my) {
        if (chapter != CH_SPELLS) {
            return null;
        }
        double gx = mx - (left + TEXT_X);
        double gy = my - (top + TEXT_Y);
        if (gx < 0 || gy < 0) {
            return null;
        }
        int c = (int) (gx / CELL);
        int r = (int) (gy / CELL);
        if (c >= GRID_COLS || r >= gridRows()) {
            return null;
        }
        return ElementRegistry.byIndex(r * GRID_COLS + c);
    }

    // ------------------------------------------------------------------ render

    void render(GuiGraphics g, Font font, ElementalProgression data, int left, int top, int w, int h, int mouseX,
                int mouseY, long gameTime) {
        if (element == null) {
            element = ElementRegistry.byIndex(0);
        }
        // chapters
        g.fill(left + NAV_X - 2, top + NAV_Y - 2, left + NAV_X + NAV_W + 2, top + NAV_Y + CHAPTERS.length * NAV_ROW + 2,
                0xFF15151C);
        for (int i = 0; i < CHAPTERS.length; i++) {
            int y = top + NAV_Y + i * NAV_ROW;
            boolean sel = i == chapter;
            boolean hover = mouseX >= left + NAV_X && mouseX < left + NAV_X + NAV_W && mouseY >= y && mouseY < y + NAV_ROW;
            if (sel || hover) {
                g.fill(left + NAV_X, y, left + NAV_X + NAV_W, y + NAV_ROW - 1, sel ? 0xFF2C2A3A : 0xFF20202A);
            }
            if (sel) {
                g.fill(left + NAV_X, y, left + NAV_X + 2, y + NAV_ROW - 1, 0xFFE8D27A);
            }
            UiKit.fit(g, font, Component.translatable(K + CHAPTERS[i] + ".title"), left + NAV_X + 6, y + 4, NAV_W - 8,
                    sel ? 0xFFE8D27A : 0xFFC8C8D4, false);
        }
        g.fill(left + TEXT_X - 5, top + 32, left + TEXT_X - 4, top + h - 6, 0xFF33334A);

        int y0 = top + TEXT_Y;
        if (chapter == CH_SPELLS) {
            drawPicker(g, data, left, top, mouseX, mouseY);
            y0 += pickerH(chapter);
        }
        // rebuild the wrapped text when needed (resonance and encyclopedia show live data: refresh every second)
        long stamp = chapter == CH_RESONANCE || chapter == CH_SPELLS ? gameTime / 20L : 0L;
        int tw = textW(w);
        String eid = element == null ? "" : element.getId();
        if (builtChapter != chapter || builtWidth != tw || !builtElement.equals(eid) || builtStamp != stamp) {
            build(font, data, tw);
            builtChapter = chapter;
            builtWidth = tw;
            builtElement = eid;
            builtStamp = stamp;
        }
        int visible = visibleLines(h, chapter);
        scroll = Math.max(0, Math.min(scroll, maxScroll(h)));
        for (int i = 0; i < visible && i + scroll < lines.size(); i++) {
            int k = i + scroll;
            g.drawString(font, lines.get(k), left + TEXT_X + indents.get(k), y0 + i * LINE, colors.get(k), false);
        }
        if (lines.size() > visible) {
            int barH = visible * LINE;
            int knob = Math.max(10, barH * visible / lines.size());
            int ky = (barH - knob) * scroll / Math.max(1, lines.size() - visible);
            g.fill(left + w - 6, y0, left + w - 4, y0 + barH, 0xFF22222C);
            g.fill(left + w - 6, y0 + ky, left + w - 4, y0 + ky + knob, 0xFF6B5A2E);
        }
    }

    private void drawPicker(GuiGraphics g, ElementalProgression data, int left, int top, int mouseX, int mouseY) {
        for (int i = 0; i < ElementRegistry.size(); i++) {
            Element e = ElementRegistry.byIndex(i);
            if (e == null) {
                continue;
            }
            int x = left + TEXT_X + (i % GRID_COLS) * CELL;
            int y = top + TEXT_Y + (i / GRID_COLS) * CELL;
            boolean sel = e == element;
            boolean hover = mouseX >= x && mouseX < x + CELL - 1 && mouseY >= y && mouseY < y + CELL - 1;
            int rim = sel ? 0xFFFFFFFF : hover ? 0xFFB0B0C0 : 0xFF000000 | e.getTier().getRimColor();
            g.fill(x, y, x + CELL - 1, y + CELL - 1, rim);
            g.fill(x + 1, y + 1, x + CELL - 2, y + CELL - 2, 0xFF15151C);
            com.placeholder.modid.elementalbg.client.hud.CombatHud.drawElementIcon(g, e, x + 1, y + 1, CELL - 3);
            if (!data.hasElement(e.getId())) {
                g.fill(x + 1, y + 1, x + CELL - 2, y + CELL - 2, 0x90000000);
            }
            if (data.isAwakened(e.getId())) {
                g.fill(x + CELL - 5, y + 1, x + CELL - 2, y + 4, 0xFFFFD86A);
            }
        }
    }

    // ------------------------------------------------------------------ content

    private void build(Font font, ElementalProgression data, int width) {
        lines.clear();
        colors.clear();
        indents.clear();
        switch (chapter) {
            case CH_SPELLS -> buildSpells(font, data, width);
            case CH_RESONANCE -> {
                buildStatic(font, width);
                buildResonance(font, data, width);
            }
            default -> buildStatic(font, width);
        }
    }

    private void buildStatic(Font font, int width) {
        String base = K + CHAPTERS[chapter] + ".";
        for (int n = 0; n < 80 && I18n.exists(base + n); n++) {
            String raw = I18n.get(base + n);
            if (raw.startsWith("#")) {
                if (n > 0) {
                    blank();
                }
                add(font, Component.literal(raw.substring(1).trim()).withStyle(ChatFormatting.BOLD), 0xFFE8D27A, 0, width);
            } else if (raw.startsWith("-")) {
                add(font, Component.literal("• " + raw.substring(1).trim()), 0xFFD8D8E2, 4, width);
            } else if (raw.startsWith("!")) {
                add(font, Component.literal("★ " + raw.substring(1).trim()), 0xFF8FE8FF, 0, width);
            } else {
                add(font, Component.literal(raw), 0xFFB8B8C6, 0, width);
            }
        }
    }

    private void buildSpells(Font font, ElementalProgression data, int width) {
        Element e = element;
        if (e == null) {
            return;
        }
        MutableComponent title = e.getDisplayName().copy().withStyle(st -> st.withColor(e.getPrimaryColor()).withBold(true));
        title.append(Component.literal("  ").append(Component.translatable(e.getTier().getTranslationKey()))
                .withStyle(ChatFormatting.GRAY));
        add(font, title, 0xFFFFFFFF, 0, width);
        String own = data.hasElement(e.getId()) ? (data.isAwakened(e.getId()) ? K + "spells.awakened" : K + "spells.owned")
                : K + "spells.not_owned";
        add(font, Component.translatable(own, data.getMasteryLevel(e.getId())), 0xFF9AD0FF, 0, width);
        add(font, Component.translatable(K + "spells.status",
                Component.translatable("status." + ElementalBG.MODID + "." + e.getStatus().name().toLowerCase(Locale.ROOT))),
                0xFFB8B8C6, 0, width);
        if (e.isFusion()) {
            Element pa = ElementRegistry.get(e.getParentA());
            Element pb = ElementRegistry.get(e.getParentB());
            if (pa != null && pb != null) {
                add(font, Component.translatable(K + "spells.fusion", pa.getDisplayName(), pb.getDisplayName()), 0xFFB8B8C6, 0,
                        width);
            }
        }
        add(font, Component.translatable(K + "spells.terrain", Component.translatable(TerrainResonance.hintKey(e.getId()))),
                0xFF8FE8FF, 0, width);
        for (int i = 0; i < ElementalProgression.SPELLS_PER_ELEMENT; i++) {
            Spell spell = SpellRegistry.get(e, i);
            if (spell == null) {
                continue;
            }
            blank();
            boolean unlocked = data.isSpellUnlocked(spell.getId());
            MutableComponent name = Component.literal((i + 1) + ". ").append(spell.getDisplayName())
                    .withStyle(st -> st.withBold(true));
            add(font, name, spell.isUltra() ? 0xFFE89AFF : spell.isUltimate() ? 0xFFFFC85A : unlocked ? 0xFFE8E8F0 : 0xFF9A9AA8,
                    0, width);
            add(font, Component.translatable("archetype." + ElementalBG.MODID + "."
                    + spell.getArchetype().name().toLowerCase(Locale.ROOT)), 0xFF9A9AB0, 4, width);
            String nums = I18n.get(K + "spells.numbers", fmt(spell.getShownDamage()), fmt(spell.getCooldownTicks() / 20.0F),
                    fmt(spell.getManaCost()), fmt(spell.getRadius()));
            add(font, Component.literal(nums), 0xFFD0B070, 4, width);
            String desc = spell.getNameKey() + ".desc";
            if (I18n.exists(desc)) {
                add(font, Component.translatable(desc), 0xFFB8B8C6, 4, width);
            }
            SummonRole role = SummonRole.of(spell);
            add(font, Component.translatable(K + "spells.summon",
                    Component.translatable(K + "role." + role.name().toLowerCase(Locale.ROOT)),
                    fmt(SummonRole.life(spell) / 20.0F)), 0xFF7CFFB0, 4, width);
            add(font, Component.translatable(K + "spells.aftermath", fmt(Aftermath.life(spell) / 20.0F),
                    fmt(Aftermath.radius(spell, 0))), 0xFFFF9A7A, 4, width);
        }
    }

    private void buildResonance(Font font, ElementalProgression data, int width) {
        blank();
        add(font, Component.translatable(K + "resonance.list").withStyle(ChatFormatting.BOLD), 0xFFE8D27A, 0, width);
        for (ElementTier tier : ElementTier.values()) {
            for (Element e : ElementRegistry.byTier(tier)) {
                boolean owned = data.hasElement(e.getId());
                boolean awake = data.isAwakened(e.getId());
                int lv = data.getResonance(e.getNetworkIndex());
                MutableComponent line = Component.literal(awake ? "★ " : owned ? "• " : "  ")
                        .append(e.getDisplayName().copy().withStyle(st -> st.withColor(owned ? e.getPrimaryColor() : 0x707080)));
                if (lv > 0) {
                    line.append(Component.literal(lv >= 2 ? " [II]" : " [I]").withStyle(ChatFormatting.AQUA));
                }
                line.append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable(TerrainResonance.hintKey(e.getId())).withStyle(ChatFormatting.GRAY));
                add(font, line, 0xFFFFFFFF, 0, width);
            }
        }
    }

    private void blank() {
        lines.add(FormattedCharSequence.EMPTY);
        colors.add(0);
        indents.add(0);
    }

    private void add(Font font, Component text, int color, int indent, int width) {
        for (FormattedCharSequence seq : font.split(text, Math.max(40, width - indent))) {
            lines.add(seq);
            colors.add(color);
            indents.add(indent);
        }
    }

    private static String fmt(float v) {
        return v == Math.round(v) ? Integer.toString(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
    }
}
