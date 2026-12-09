package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.ClientCosts;
import com.placeholder.modid.elementalbg.client.ModKeys;
import com.placeholder.modid.elementalbg.client.hud.CombatHud;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementTier;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.ProgressionActionPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Mastery;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRef;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bảng Nguyên Tố (phím K). 0.23.0 remake: five tabs with icons and a sliding gold underline, content that slides
 * and fades in on tab change, {@link FancyButton}s with click ripple and sounds, and a Settings tab that edits the
 * client config with a live HUD preview.
 *
 * Tab Nguyên Tố: left, the 34 elements in rows by tier with filter chips (all / owned / fusable); right, the
 * selected element's banner and its six spell cards; bottom, the deck (drag spells onto slots, drag between slots
 * to swap, right click or drag out to remove, hover a spell and press 1-6 to assign), Roll and Fuse.
 *
 * The screen only reads the client capability and sends ProgressionActionPacket; the server validates everything
 * and syncs back, so the menu always shows the server's state.
 */
@OnlyIn(Dist.CLIENT)
public class ElementMenuScreen extends net.minecraft.client.gui.screens.Screen {
    private static final int W = 400;
    private static final int H = 262;
    private static final int CELL = 16;
    private static final int CELL_STEP = 18;
    private static final int GRID_COLS = 8;
    private static final int GRID_X = 14;
    private static final int GRID_Y = 51;
    private static final int RX0 = 172;
    private static final int SPELL_Y = 77;
    private static final int ROW_H = 21;
    private static final int DECK_Y = H - 27;
    private static final int DECK_X = 56;
    private static final int ACTION_COOLDOWN = 4;
    private static final long SLIDE_MS = 220L;
    private static final ElementTier[] TIERS = ElementTier.values();
    public static final int TAB_ELEMENTS = 0;
    public static final int TAB_STATS = 1;
    /** 0.18.0 */
    public static final int TAB_MASTERY = 2;
    /** 0.20.0 */
    public static final int TAB_GUIDE = 3;
    /** 0.23.0 */
    public static final int TAB_SETTINGS = 4;
    private static final int TAB_COUNT = 5;
    private static final String[] TAB_KEYS = {"elements", "stats", "mastery", "guide", "settings"};
    private static final String[] FILTERS = {"all", "owned", "fusable"};
    private static final GuidePanel GUIDE = new GuidePanel();
    private static String lastSelected = "";
    private static int filter;

    private final List<Element> elements = new ArrayList<>(ElementRegistry.all());
    private final int[] cellX = new int[elements.size()];
    private final int[] cellY = new int[elements.size()];
    private final int[] tierY = new int[TIERS.length];
    private final SettingsPanel settings = new SettingsPanel();
    private int left;
    private int top;
    /** 0.23.0: the whole menu is scaled down on screens shorter or narrower than it (mouse input is mapped back). */
    private float ui = 1.0F;
    private Element selected;
    private FancyButton rollButton;
    private FancyButton fuseButton;
    private final FancyButton[] statPlus = new FancyButton[ElementalProgression.STAT_COUNT];
    private final FancyButton[] perkButtons = new FancyButton[ElementalProgression.MASTERY_TIERS * 2];
    private FancyButton resetButton;
    private FancyButton awakenButton;
    /** 0.26.0: "Use as Domain" for a transcended element (replaces the awaken button there). */
    private FancyButton domainButton;
    private FancyButton resetPosButton;
    private FancyButton saveButton;
    private Element masterySelected;
    private int masteryScroll;
    private int tab;
    private int tabFrom;
    private long tabChangedAt = -10_000L;
    private ItemStack shardIcon = ItemStack.EMPTY;
    private ItemStack diamondIcon = ItemStack.EMPTY;
    private int ticks;
    private int actionCooldown;

    // drag state
    private String dragKey = "";
    private int dragFromSlot = -1;
    private boolean dragMoved;
    private double dragStartX;
    private double dragStartY;

    public ElementMenuScreen() {
        this(TAB_ELEMENTS);
    }

    public ElementMenuScreen(int tab) {
        super(Component.translatable("gui." + ElementalBG.MODID + ".menu.title"));
        this.tab = tab >= 0 && tab < TAB_COUNT ? tab : TAB_ELEMENTS;
        this.tabFrom = this.tab;
    }

    @Override
    protected void init() {
        ui = Math.min(1.0F, Math.min((height - 6) / (float) H, (width - 6) / (float) W));
        int vw = Math.round(width / ui);
        int vh = Math.round(height / ui);
        left = (vw - W) / 2;
        top = Math.max(2, (vh - H) / 2);
        layoutGrid();
        shardIcon = new ItemStack(ElementalBGRegistries.ELEMENTAL_SHARD.get());
        diamondIcon = new ItemStack(ElementalBGRegistries.ELEMENTAL_DIAMOND.get());
        String m = "gui." + ElementalBG.MODID + ".";

        rollButton = addRenderableWidget(new FancyButton(left + W - 166, top + H - 25, 74, 18,
                Component.translatable(m + "menu.roll2"), b -> sendAction(ProgressionActionPacket.roll()),
                FancyButton.Kind.PRIMARY));
        fuseButton = addRenderableWidget(new FancyButton(left + W - 90, top + H - 25, 82, 18,
                Component.translatable(m + "menu.fuse2"), b -> {
            if (selected != null) {
                sendAction(ProgressionActionPacket.fuse(selected.getId()));
            }
        }, FancyButton.Kind.SECONDARY));
        for (int i = 0; i < statPlus.length; i++) {
            final int stat = i;
            statPlus[i] = addRenderableWidget(new FancyButton(StatsPanel.plusX(left, W), StatsPanel.plusY(top, i), 18, 18,
                    Component.literal("+"), b -> sendAction(ProgressionActionPacket.statUp(stat)), FancyButton.Kind.ROUND));
        }
        for (int t = 0; t < ElementalProgression.MASTERY_TIERS; t++) {
            for (int c = 1; c <= 2; c++) {
                final int tier = t;
                final int choice = c;
                FancyButton b = new FancyButton(MasteryPanel.perkX(left, c), MasteryPanel.perkY(top, t),
                        MasteryPanel.PERK_W, MasteryPanel.PERK_H, MasteryPanel.perkName(t, c), btn -> {
                    if (masterySelected != null) {
                        sendAction(ProgressionActionPacket.masteryPerk(masterySelected.getId(), tier, choice));
                    }
                }, FancyButton.Kind.PERK);
                b.setTooltip(Tooltip.create(MasteryPanel.perkDesc(t, c)));
                perkButtons[t * 2 + c - 1] = addRenderableWidget(b);
            }
        }
        resetButton = addRenderableWidget(new FancyButton(left + MasteryPanel.PANEL_X + 2, top + H - 26, 76, 18,
                Component.translatable(m + "mastery.reset2"), b -> {
            if (masterySelected != null) {
                sendAction(ProgressionActionPacket.masteryReset(masterySelected.getId()));
            }
        }, FancyButton.Kind.DANGER).cost(Integer.toString(Mastery.RESET_COST)));
        awakenButton = addRenderableWidget(new FancyButton(left + W - 8 - 128, top + H - 26, 128, 18,
                Component.translatable(m + "mastery.awaken2"), b -> {
            if (masterySelected != null) {
                sendAction(ProgressionActionPacket.awaken(masterySelected.getId()));
                onClose(); // 0.24.0: the trial starts right away in front of the player
            }
        }, FancyButton.Kind.ACCENT).cost(Integer.toString(Mastery.AWAKEN_COST)));
        domainButton = addRenderableWidget(new FancyButton(left + W - 8 - 128, top + H - 26, 128, 18,
                Component.translatable(m + "domain.pick"), b -> {
            if (masterySelected != null) {
                sendAction(ProgressionActionPacket.domainPick(masterySelected.getId()));
            }
        }, FancyButton.Kind.ACCENT));
        resetPosButton = addRenderableWidget(new FancyButton(left + SettingsPanel.PREVIEW_X0, top + H - 25, 96, 18,
                Component.translatable(m + "settings.reset"), b -> settings.resetPosition(), FancyButton.Kind.SECONDARY));
        saveButton = addRenderableWidget(new FancyButton(left + W - 74, top + H - 25, 66, 18,
                Component.translatable(m + "settings.save"), b -> settings.save(), FancyButton.Kind.PRIMARY));

        if (selected == null) {
            selected = pickInitialSelection();
        }
        refreshButtons();
    }

    /** Rows by tier: a header line then up to eight cells per row. */
    private void layoutGrid() {
        int y = top + GRID_Y;
        for (int t = 0; t < TIERS.length; t++) {
            tierY[t] = y;
            y += 10;
            List<Element> tier = ElementRegistry.byTier(TIERS[t]);
            for (int i = 0; i < tier.size(); i++) {
                int idx = elements.indexOf(tier.get(i));
                cellX[idx] = left + GRID_X + (i % GRID_COLS) * CELL_STEP;
                cellY[idx] = y + (i / GRID_COLS) * CELL_STEP;
            }
            y += ((Math.max(1, tier.size()) - 1) / GRID_COLS + 1) * CELL_STEP + 1;
        }
    }

    private Element pickInitialSelection() {
        ElementalProgression data = data();
        Element last = ElementRegistry.get(lastSelected);
        if (last != null) {
            return last;
        }
        if (data != null) {
            SpellRef first = SpellRef.parse(data.getDeckSlot(0));
            if (first != null) {
                return first.element();
            }
            for (String id : data.getUnlockedElements()) {
                Element e = ElementRegistry.get(id);
                if (e != null) {
                    return e;
                }
            }
        }
        return elements.isEmpty() ? null : elements.get(0);
    }

    private ElementalProgression data() {
        Player player = Minecraft.getInstance().player;
        return player == null ? null : ElementalProgressionCapability.get(player).orElse(null);
    }

    private void sendAction(ProgressionActionPacket packet) {
        if (actionCooldown > 0) {
            return;
        }
        ElementalBGNetwork.sendToServer(packet);
        actionCooldown = ACTION_COOLDOWN;
    }

    @Override
    public void tick() {
        ticks++;
        if (actionCooldown > 0) {
            actionCooldown--;
        }
        refreshButtons();
    }

    private void setTab(int newTab) {
        if (newTab == tab) {
            return;
        }
        tabFrom = tab;
        tab = newTab;
        tabChangedAt = Util.getMillis();
        dragKey = "";
        dragFromSlot = -1;
        dragMoved = false;
        settings.mouseReleased();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.6F));
        refreshButtons();
    }

    private void refreshButtons() {
        ElementalProgression data = data();
        if (data == null || rollButton == null) {
            return;
        }
        for (int i = 0; i < statPlus.length; i++) {
            statPlus[i].visible = tab == TAB_STATS;
            statPlus[i].active = data.getStatPoints() > 0 && data.getStat(i) < ElementalProgression.MAX_STAT_LEVEL;
        }
        refreshMasteryButtons(data, tab == TAB_MASTERY);
        resetPosButton.visible = tab == TAB_SETTINGS;
        saveButton.visible = tab == TAB_SETTINGS;
        boolean elementsTab = tab == TAB_ELEMENTS;
        rollButton.visible = elementsTab;
        int rollCost = ClientCosts.rollCost();
        rollButton.cost(Integer.toString(rollCost));
        rollButton.active = data.getDiamonds() >= rollCost;
        boolean showFuse = elementsTab && selected != null && selected.isFusion() && !data.hasElement(selected.getId());
        fuseButton.visible = showFuse;
        if (showFuse) {
            int cost = ClientCosts.fusionCost();
            fuseButton.cost(Integer.toString(cost));
            fuseButton.active = canFuse(data, selected) && data.getDiamonds() >= cost;
        }
    }

    private void refreshMasteryButtons(ElementalProgression data, boolean show) {
        if (resetButton == null) {
            return;
        }
        List<Element> owned = MasteryPanel.owned(data);
        if (masterySelected == null || !data.hasElement(masterySelected.getId())) {
            masterySelected = owned.isEmpty() ? null : owned.get(0);
        }
        boolean has = show && masterySelected != null;
        String id = has ? masterySelected.getId() : "";
        int level = has ? data.getMasteryLevel(id) : 0;
        for (int t = 0; t < ElementalProgression.MASTERY_TIERS; t++) {
            int chosen = has ? data.getPerk(id, t) : 0;
            for (int c = 1; c <= 2; c++) {
                FancyButton b = perkButtons[t * 2 + c - 1];
                b.visible = has;
                b.selected = chosen == c;
                b.active = has && chosen == 0 && level >= ElementalProgression.masteryTierLevel(t);
                MutableComponent label = MasteryPanel.perkName(t, c).copy();
                if (chosen != 0 && chosen != c) {
                    label = label.withStyle(ChatFormatting.DARK_GRAY);
                }
                b.setMessage(label);
            }
        }
        resetButton.visible = has;
        resetButton.active = has && data.getPerk(id, 0) != 0 && data.getDiamonds() >= Mastery.RESET_COST;
        // 0.26.0: a transcended element offers its Domain instead of the (finished) awaken button
        boolean transcended = has && data.getAwakenTier(id) >= ElementalProgression.AWAKEN_MAX;
        awakenButton.visible = has && !transcended;
        domainButton.visible = transcended;
        if (transcended) {
            Element current = minecraft == null || minecraft.player == null ? null
                    : com.placeholder.modid.elementalbg.domain.DomainSkill.element(minecraft.player, data);
            boolean inUse = current != null && current.getId().equals(id) && id.equals(data.getDomainElement());
            domainButton.selected = inUse;
            domainButton.active = true;
            domainButton.setMessage(Component.translatable("gui." + ElementalBG.MODID + ".domain." + (inUse ? "picked" : "pick")));
        }
        // 0.24.0: three tiers, each through a trial against the element shadow
        int tier = has ? data.getAwakenTier(id) : 0;
        boolean maxed = tier >= ElementalProgression.AWAKEN_MAX;
        long now = minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0L;
        Component why = has && !maxed ? Mastery.awakenBlocker(data, id, now) : null;
        awakenButton.active = has && !maxed && why == null;
        awakenButton.cost(maxed ? null : Integer.toString(Mastery.TIER_COST[tier]));
        awakenButton.setMessage(maxed ? Component.translatable("gui." + ElementalBG.MODID + ".mastery.tier_max")
                : Component.translatable("gui." + ElementalBG.MODID + ".mastery.next_tier." + (tier + 1)));
        if (has && !maxed) {
            int next = tier + 1;
            MutableComponent tip = Component.translatable("gui." + ElementalBG.MODID + ".mastery.trial.desc",
                    Component.translatable("element." + ElementalBG.MODID + "." + id),
                    Component.translatable("awaken." + ElementalBG.MODID + ".tier." + next),
                    Math.round(Mastery.TIER_DAMAGE[next] * 100), Math.round(Mastery.TIER_SAVING[next] * 100));
            if (next == ElementalProgression.AWAKEN_MAX) {
                tip.append("\n").append(Component.translatable("gui." + ElementalBG.MODID + ".mastery.trial.others",
                        Mastery.TRANSCEND_OTHER_AWAKENED, Mastery.otherAwakened(data, id)));
            }
            if (why != null) {
                tip.append("\n\n").append(why.copy().withStyle(ChatFormatting.RED));
            }
            awakenButton.setTooltip(Tooltip.create(tip));
        } else {
            awakenButton.setTooltip(null);
        }
    }

    private static boolean canFuse(ElementalProgression data, Element element) {
        return element.isFusion() && !data.hasElement(element.getId())
                && data.hasElement(element.getParentA()) && data.hasElement(element.getParentB())
                && data.getMasteryLevel(element.getParentA()) >= ElementalProgression.FUSION_PARENT_LEVEL
                && data.getMasteryLevel(element.getParentB()) >= ElementalProgression.FUSION_PARENT_LEVEL;
    }

    private static boolean passesFilter(ElementalProgression data, Element e) {
        return switch (filter) {
            case 1 -> data.hasElement(e.getId());
            case 2 -> canFuse(data, e);
            default -> true;
        };
    }

    // ------------------------------------------------------------------ render

    private float slideT() {
        return UiKit.ease((Util.getMillis() - tabChangedAt) / (float) SLIDE_MS);
    }

    @Override
    public void render(GuiGraphics g, int realMouseX, int realMouseY, float partialTick) {
        renderBackground(g);
        int mouseX = Math.round(realMouseX / ui);
        int mouseY = Math.round(realMouseY / ui);
        g.pose().pushPose();
        g.pose().scale(ui, ui, 1.0F);
        renderMenu(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
    }

    private void renderMenu(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ElementalProgression data = data();
        if (data == null) {
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        long now = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0L;
        drawFrame(g);
        drawTabs(g, data, mouseX, mouseY);
        drawWallet(g, data);

        float e = slideT();
        float dx = (1.0F - e) * 18.0F * (tab >= tabFrom ? 1 : -1);
        g.pose().pushPose();
        g.pose().translate(dx, 0.0F, 0.0F);
        int hoveredPlus = -1;
        for (int i = 0; i < statPlus.length; i++) {
            if (statPlus[i].visible && statPlus[i].isHoveredOrFocused()) {
                hoveredPlus = i;
            }
        }
        switch (tab) {
            case TAB_GUIDE -> GUIDE.render(g, font, data, left, top, W, H, mouseX, mouseY, now);
            case TAB_MASTERY -> MasteryPanel.render(g, font, data, masterySelected, masteryScroll, left, top, W, H, mouseX,
                    mouseY);
            case TAB_STATS -> {
                Player player = Minecraft.getInstance().player;
                StatsPanel.render(g, font, data, player != null ? player.experienceLevel : 0, left, top, W, H, mouseX,
                        mouseY, hoveredPlus);
            }
            case TAB_SETTINGS -> settings.render(g, font, left, top, W, H, mouseX, mouseY, partialTick, width, height, ui);
            default -> {
                drawGrid(g, data, mouseX, mouseY);
                drawPanel(g, data, mouseX, mouseY);
                drawDeck(g, data, now, mouseX, mouseY);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
        if (e < 1.0F) {
            // content fades in: a panel-coloured veil that clears as the slide ends
            UiKit.rect(g, left + 3, top + 29, left + W - 3, top + H - 3, UiKit.lerp(0xE0181522, 0x00181522, e));
        }

        if (tab == TAB_ELEMENTS && !dragKey.isEmpty() && dragMoved) {
            Spell spell = SpellRegistry.get(dragKey);
            if (spell != null) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 300.0F);
                CombatHud.drawSlot(g, font, mouseX - CombatHud.SLOT / 2, mouseY - CombatHud.SLOT / 2, -1, spell,
                        null, now, true);
                g.pose().popPose();
            }
        } else if (tab == TAB_ELEMENTS) {
            drawTooltips(g, data, now, mouseX, mouseY);
        } else if (tab == TAB_STATS) {
            StatsPanel.tooltip(g, font, data, left, top, W, mouseX, mouseY);
        } else if (tab == TAB_SETTINGS) {
            List<Component> tip = settings.tooltip(left, top, mouseX, mouseY);
            if (!tip.isEmpty()) {
                g.renderComponentTooltip(font, tip, mouseX, mouseY);
            }
        }
        if (isOver(mouseX, mouseY, walletX, top + 6, left + W - 8 - walletX, 12)) {
            g.renderComponentTooltip(font, List.of(
                    Component.translatable("gui." + ElementalBG.MODID + ".menu.wallet.diamonds", data.getDiamonds()),
                    Component.translatable("gui." + ElementalBG.MODID + ".menu.wallet.shards", data.getShards())),
                    mouseX, mouseY);
        }
    }

    private void drawFrame(GuiGraphics g) {
        UiKit.chamfer(g, left - 3, top - 2, left + W + 3, top + H + 4, 9, 0x70000000);
        UiKit.chamfer(g, left, top, left + W, top + H, 7, UiKit.GOLD_DARK);
        UiKit.chamfer(g, left + 1, top + 1, left + W - 1, top + H - 1, 6.5F, UiKit.FRAME);
        UiKit.rectV(g, left + 7, top + 2, left + W - 7, top + 27, 0xFF2C2442, 0x00181522);
        int[][] studs = {{5, 5}, {W - 9, 5}, {5, H - 9}, {W - 9, H - 9}};
        for (int[] s : studs) {
            float x = left + s[0];
            float y = top + s[1];
            UiKit.chamfer(g, x, y, x + 4, y + 4, 2, UiKit.GOLD);
        }
        UiKit.rect(g, left + 6, top + 27, left + W - 6, top + 28, UiKit.LINE);
    }

    private Component tabLabel(int t) {
        return Component.translatable("gui." + ElementalBG.MODID + ".tab." + TAB_KEYS[t]);
    }

    /** Padding per tab: 24 with room, less for long translations; under 19 the icons are dropped. */
    private int tabPad = 24;

    private void fitTabs(ElementalProgression data) {
        int walletW = font.width(Integer.toString(data.getDiamonds())) + font.width(Integer.toString(data.getShards())) + 30;
        int avail = W - 10 - walletW - 10;
        int text = 0;
        for (int t = 0; t < TAB_COUNT; t++) {
            text += font.width(tabLabel(t));
        }
        tabPad = Math.max(8, Math.min(24, (avail - text - (TAB_COUNT - 1) * 3) / TAB_COUNT));
    }

    private int tabWidth(int t) {
        return font.width(tabLabel(t)) + tabPad;
    }

    private int tabX(int t) {
        int x = left + 10;
        for (int i = 0; i < t; i++) {
            x += tabWidth(i) + 3;
        }
        return x;
    }

    private void drawTabs(GuiGraphics g, ElementalProgression data, int mouseX, int mouseY) {
        fitTabs(data);
        boolean icons = tabPad >= 19;
        for (int t = 0; t < TAB_COUNT; t++) {
            int x = tabX(t);
            int w = tabWidth(t);
            boolean active = t == tab;
            boolean hover = !active && isOver(mouseX, mouseY, x, top + 5, w, 16);
            if (active) {
                UiKit.chamfer(g, x, top + 5, x + w, top + 21, 3, UiKit.GOLD);
                UiKit.chamfer(g, x + 1, top + 6, x + w - 1, top + 20, 2.5F, 0xFF5A4882, 0xFF3A2E56);
            } else {
                UiKit.chamfer(g, x, top + 6, x + w, top + 20, 3, hover ? 0xFF5A5478 : 0xFF2E2A40);
                UiKit.chamfer(g, x + 1, top + 7, x + w - 1, top + 19, 2.5F, hover ? 0xFF2C283E : 0xFF1C1A28);
            }
            int tx = x + (w - font.width(tabLabel(t))) / 2;
            if (icons) {
                UiKit.tabIcon(g, t, x + 6 + (tabPad - 24) / 2.0F, top + 8.5F, active ? UiKit.GOLD : hover ? UiKit.TEXT : UiKit.MUTED);
                tx = x + w - (tabPad - 18) / 2 - font.width(tabLabel(t)) - 3;
            }
            g.drawString(font, tabLabel(t), tx, top + 9, active ? UiKit.TEXT : hover ? 0xFFD0CCE0 : UiKit.MUTED, active);
            boolean badge = false;
            if (t == TAB_STATS) {
                badge = data.getStatPoints() > 0;
            } else if (t == TAB_MASTERY) {
                for (Element e : MasteryPanel.owned(data)) {
                    badge |= MasteryPanel.hasPendingTier(data, e.getId());
                }
            }
            if (badge) {
                UiKit.disc(g, x + w - 3, top + 7, 2.4F, UiKit.GREEN);
            }
        }
        // sliding underline
        float e = slideT();
        float fromX = tabX(tabFrom);
        float fromW = tabWidth(tabFrom);
        float ux = fromX + (tabX(tab) - fromX) * e;
        float uw = fromW + (tabWidth(tab) - fromW) * e;
        UiKit.rect(g, ux + 4, top + 23, ux + uw - 4, top + 25, UiKit.GOLD);
        UiKit.chamfer(g, ux + uw / 2 - 3, top + 21, ux + uw / 2 + 3, top + 24, 1.5F, UiKit.GOLD);
    }

    private int walletX;

    private void drawWallet(GuiGraphics g, ElementalProgression data) {
        String diamonds = Integer.toString(data.getDiamonds());
        String shards = Integer.toString(data.getShards());
        int x = left + W - 10 - font.width(diamonds);
        g.drawString(font, diamonds, x, top + 9, 0xFF9AF0FF, true);
        x -= 11;
        drawSmallItem(g, diamondIcon, x, top + 8);
        x -= 5 + font.width(shards);
        g.drawString(font, shards, x, top + 9, 0xFFB8F5C8, true);
        x -= 11;
        drawSmallItem(g, shardIcon, x, top + 8);
        walletX = x;
    }

    private static void drawSmallItem(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.625F, 0.625F, 1.0F);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    private void drawGrid(GuiGraphics g, ElementalProgression data, int mouseX, int mouseY) {
        UiKit.card(g, left + 8, top + 32, left + 166, top + H - 34, 3, UiKit.CARD, UiKit.LINE);
        // filter chips
        int fx = left + 14;
        for (int i = 0; i < FILTERS.length; i++) {
            Component lab = Component.translatable("gui." + ElementalBG.MODID + ".menu.filter." + FILTERS[i]);
            int w = font.width(lab) + 8;
            boolean on = filter == i;
            boolean hover = isOver(mouseX, mouseY, fx, top + 36, w, 11);
            UiKit.chamfer(g, fx, top + 36, fx + w, top + 47, 2, on ? UiKit.GOLD : hover ? 0xFF6E648C : UiKit.LINE);
            UiKit.chamfer(g, fx + 1, top + 37, fx + w - 1, top + 46, 1.5F, on ? 0xFF46381E : 0xFF1A1726);
            g.drawString(font, lab, fx + 4, top + 38, on ? UiKit.TEXT : UiKit.MUTED, false);
            fx += w + 3;
        }
        int owned = 0;
        for (Element e : elements) {
            if (data.hasElement(e.getId())) {
                owned++;
            }
        }
        Component count = Component.literal(owned + "/" + elements.size());
        if (fx + font.width(count) + 2 <= left + 160) {
            UiKit.right(g, font, count, left + 160, top + 38, UiKit.MUTED, false);
        }
        for (int t = 0; t < TIERS.length; t++) {
            int rim = 0xFF000000 | TIERS[t].getRimColor();
            UiKit.rect(g, left + GRID_X, tierY[t] + 2, left + GRID_X + 3, tierY[t] + 5, rim);
            g.drawString(font, Component.translatable(TIERS[t].getTranslationKey()), left + GRID_X + 6, tierY[t], rim, false);
        }
        boolean pulse = (ticks / 10) % 2 == 0;
        for (int i = 0; i < elements.size(); i++) {
            Element e = elements.get(i);
            int x = cellX[i];
            int y = cellY[i];
            boolean has = data.hasElement(e.getId());
            boolean fusable = canFuse(data, e);
            int rim = has ? 0xFF000000 | e.getTier().getRimColor() : 0xFF3A3650;
            if (fusable) {
                rim = pulse ? 0xFFFFD84A : 0xFF8A6A10;
            }
            if (e == selected) {
                rim = UiKit.GOLD;
                UiKit.glow(g, x, y, x + CELL, y + CELL, 2, 0xE8C870, 1.0F);
            }
            UiKit.chamfer(g, x, y, x + CELL, y + CELL, 2, rim);
            UiKit.chamfer(g, x + 1, y + 1, x + CELL - 1, y + CELL - 1, 1.5F, has ? 0xFF2A2640 : 0xFF14121C);
            CombatHud.drawElementIcon(g, e, x + 1, y + 1, CELL - 2);
            if (!has) {
                UiKit.rect(g, x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xA0000000);
            }
            if (!passesFilter(data, e)) {
                UiKit.rect(g, x, y, x + CELL, y + CELL, 0xC0181522);
            }
            if (isOver(mouseX, mouseY, x, y, CELL, CELL)) {
                UiKit.rect(g, x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x30FFFFFF);
            }
        }
    }

    private void drawPanel(GuiGraphics g, ElementalProgression data, int mouseX, int mouseY) {
        if (selected == null) {
            return;
        }
        int x0 = left + RX0;
        int x1 = left + W - 8;
        int y0 = top + 32;
        int prim = 0xFF000000 | selected.getPrimaryColor();
        boolean owned = data.hasElement(selected.getId());
        // banner
        UiKit.chamfer(g, x0, y0, x1, y0 + 40, 3, prim);
        UiKit.chamfer(g, x0 + 1, y0 + 1, x1 - 1, y0 + 39, 2.5F, 0xFF181522);
        UiKit.rectH(g, x0 + 2, y0 + 2, x1 - 2, y0 + 38, UiKit.lerp(0xFF181522, prim, 0.35F), 0xFF181522);
        UiKit.glow(g, x0 + 6, y0 + 6, x0 + 34, y0 + 34, 14, selected.getPrimaryColor(), 1.0F);
        CombatHud.drawElementIcon(g, selected, x0 + 6, y0 + 6, 28);
        UiKit.text(g, font, selected.getDisplayName(), x0 + 42, y0 + 5, UiKit.TEXT, true, 1.5F);
        Component tier = Component.translatable(selected.getTier().getTranslationKey());
        int tw = font.width(tier);
        int tierCol = 0xFF000000 | selected.getTier().getRimColor();
        UiKit.chamfer(g, x0 + 42, y0 + 22, x0 + 48 + tw, y0 + 33, 2, tierCol);
        g.drawString(font, tier, x0 + 45, y0 + 24, UiKit.INK, false);
        Component line;
        int lineCol = UiKit.MUTED;
        if (owned) {
            int lv = data.getMasteryLevel(selected.getId());
            line = Component.translatable("gui." + ElementalBG.MODID + ".menu.level", lv, ElementalProgression.MASTERY_MAX_LEVEL);
            UiKit.bar(g, x1 - 66, y0 + 9, 58, 4, lv / (float) ElementalProgression.MASTERY_MAX_LEVEL, prim);
        } else if (selected.isFusion()) {
            Element a = ElementRegistry.get(selected.getParentA());
            Element b = ElementRegistry.get(selected.getParentB());
            line = Component.translatable("gui." + ElementalBG.MODID + ".menu.parents",
                    a != null ? a.getDisplayName() : "?", b != null ? b.getDisplayName() : "?");
            lineCol = canFuse(data, selected) ? 0xFFFFD84A : UiKit.MUTED;
        } else {
            line = Component.translatable("gui." + ElementalBG.MODID + ".menu.roll_to_get");
        }
        int lx = x0 + 54 + tw;
        g.drawString(font, font.plainSubstrByWidth(line.getString(), x1 - 4 - lx), lx, y0 + 24, lineCol, false);

        // spell cards
        Spell[] spells = SpellRegistry.forElement(selected);
        for (int i = 0; i < ElementalProgression.SPELLS_PER_ELEMENT; i++) {
            Spell spell = i < spells.length ? spells[i] : null;
            if (spell == null) {
                continue;
            }
            int ry = top + SPELL_Y + i * ROW_H;
            boolean unlocked = data.isSpellUnlocked(selected.getId(), i);
            boolean hover = isOver(mouseX, mouseY, x0, ry, x1 - x0, ROW_H - 2);
            int edge = spell.isUltra() ? 0xFFFF78BE : spell.isUltimate() ? 0xFFFFD66E : UiKit.LINE;
            UiKit.card(g, x0, ry, x1, ry + ROW_H - 2, 2, hover ? UiKit.CARD_HOVER : UiKit.CARD, hover ? UiKit.GOLD : edge);
            if (spell.isUltimate()) {
                UiKit.rect(g, x0 + 1, ry + 2, x0 + 3, ry + ROW_H - 4, edge);
            }
            UiKit.chamfer(g, x0 + 5, ry + 3, x0 + 19, ry + 16, 2, unlocked ? prim : UiKit.LINE);
            UiKit.centered(g, font, Component.literal(CombatHud.roman(i)), x0 + 12, ry + 6, unlocked ? UiKit.INK : UiKit.MUTED,
                    false);
            CombatHud.drawElementIcon(g, selected, x0 + 22, ry + 3, 13);
            if (!unlocked) {
                UiKit.rect(g, x0 + 22, ry + 3, x0 + 35, ry + 16, 0xA0000000);
            }
            g.drawString(font, spell.getDisplayName(), x0 + 39, ry + 6, unlocked ? UiKit.TEXT : UiKit.MUTED, unlocked);

            int rx = x1 - 6;
            if (unlocked) {
                String cd = fmt(spell.getCooldownTicks() / 20.0F) + "s";
                UiKit.right(g, font, Component.literal(cd), rx, ry + 6, UiKit.MUTED, false);
                rx -= font.width(cd) + 6;
                String mana = Integer.toString(Math.round(spell.getManaCost()));
                UiKit.right(g, font, Component.literal(mana), rx, ry + 6, 0xFF7896FF, false);
                rx -= font.width(mana) + 2;
                gem(g, rx - 5, ry + 9.5F, 0xFF7896FF);
                rx -= 10;
                int slot = deckSlotOf(data, spell.getId());
                if (slot >= 0) {
                    UiKit.right(g, font, Component.literal("[" + (slot + 1) + "]"), rx, ry + 6, UiKit.GOLD, false);
                }
            } else {
                int cost = ClientCosts.spellUnlockCost(i, selected.getTier());
                if (owned && !data.meetsSpellMilestone(selected.getId(), i)) {
                    UiKit.right(g, font, Component.translatable("gui." + ElementalBG.MODID + ".menu.need_level",
                            ElementalProgression.spellMasteryLevel(i)), rx, ry + 6, 0xFFFFAA50, false);
                } else {
                    String c = Integer.toString(cost);
                    int col = owned && data.getShards() >= cost ? 0xFFB8F5C8 : 0xFFFF6060;
                    UiKit.right(g, font, Component.literal(c), rx, ry + 6, col, false);
                    drawSmallItem(g, shardIcon, rx - font.width(c) - 12, ry + 5);
                }
            }
        }
        drawDomainRow(g, data, x0, x1, mouseX, mouseY);
    }

    /** 0.26.0: row VII, the viewed element's Domain (dimmed until the element is transcended). */
    private void drawDomainRow(GuiGraphics g, ElementalProgression data, int x0, int x1, int mouseX, int mouseY) {
        int ry = top + SPELL_Y + 6 * ROW_H;
        String id = selected.getId();
        boolean open = data.hasElement(id) && data.getAwakenTier(id) >= ElementalProgression.AWAKEN_MAX;
        boolean hover = isOver(mouseX, mouseY, x0, ry, x1 - x0, ROW_H - 2);
        int violet = open ? 0xFFA860FF : 0xFF4E4468;
        UiKit.card(g, x0, ry, x1, ry + ROW_H - 2, 2, hover ? UiKit.CARD_HOVER : 0xFF1C1630, hover ? UiKit.GOLD : violet);
        UiKit.rect(g, x0 + 1, ry + 2, x0 + 3, ry + ROW_H - 4, violet);
        UiKit.chamfer(g, x0 + 4, ry + 3, x0 + 21, ry + 16, 2, open ? violet : UiKit.LINE);
        UiKit.text(g, font, "VII", x0 + 12.5F - font.width("VII") * 0.425F, ry + 6.5F, open ? 0xFFFFFFFF : UiKit.MUTED, false, 0.85F);
        CombatHud.drawElementIcon(g, selected, x0 + 23, ry + 3, 13);
        if (!open) {
            UiKit.rect(g, x0 + 23, ry + 3, x0 + 36, ry + 16, 0xA0000000);
        }
        Component name = com.placeholder.modid.elementalbg.domain.DomainSkill.name(selected);
        int rx = x1 - 6;
        if (open) {
            String cd = (com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_TICKS / 20) + "s";
            UiKit.right(g, font, Component.literal(cd), rx, ry + 6, UiKit.MUTED, false);
            rx -= font.width(cd) + 6;
            String mana = Integer.toString(Math.round(com.placeholder.modid.elementalbg.domain.DomainSkill.MANA));
            UiKit.right(g, font, Component.literal(mana), rx, ry + 6, 0xFF7896FF, false);
            rx -= font.width(mana) + 2;
            gem(g, rx - 5, ry + 9.5F, 0xFF7896FF);
            rx -= 10;
            Element current = minecraft == null || minecraft.player == null ? null
                    : com.placeholder.modid.elementalbg.domain.DomainSkill.element(minecraft.player, data);
            if (current == selected) {
                UiKit.right(g, font, Component.literal("[7]"), rx, ry + 6, UiKit.GOLD, false);
                rx -= font.width("[7]") + 4;
            }
        } else {
            Component lock = Component.translatable("gui." + ElementalBG.MODID + ".domain.locked");
            UiKit.right(g, font, lock, rx, ry + 6, 0xFFB08CE0, false);
            rx -= font.width(lock) + 6;
        }
        UiKit.fit(g, font, name, x0 + 40, ry + 6, Math.max(10, rx - (x0 + 40)), open ? 0xFFE6CCFF : UiKit.MUTED, open);
    }

    private boolean overDomainRow(double mx, double my) {
        return selected != null && isOver(mx, my, left + RX0, top + SPELL_Y + 6 * ROW_H, W - RX0 - 8, ROW_H - 2);
    }

    private List<Component> domainTooltip(Element e) {
        List<Component> lines = new ArrayList<>();
        lines.add(com.placeholder.modid.elementalbg.domain.DomainSkill.name(e).copy().withStyle(ChatFormatting.LIGHT_PURPLE,
                ChatFormatting.BOLD));
        lines.add(Component.translatable("gui." + ElementalBG.MODID + ".domain.stats",
                Math.round(com.placeholder.modid.elementalbg.domain.DomainSkill.RADIUS),
                com.placeholder.modid.elementalbg.domain.DomainSkill.DURATION / 20,
                (com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_TICKS / 1200) + "m",
                Math.round(com.placeholder.modid.elementalbg.domain.DomainSkill.MANA)).withStyle(ChatFormatting.GRAY));
        lines.add(com.placeholder.modid.elementalbg.domain.DomainSkill.desc(e).withStyle(ChatFormatting.WHITE));
        return lines;
    }

    private static void gem(GuiGraphics g, float cx, float cy, int color) {
        UiKit.chamfer(g, cx - 2.5F, cy - 3.5F, cx + 2.5F, cy + 3.5F, 2.4F, color);
    }

    private void drawDeck(GuiGraphics g, ElementalProgression data, long now, int mouseX, int mouseY) {
        UiKit.rect(g, left + 8, top + H - 31, left + W - 8, top + H - 30, UiKit.LINE);
        g.drawString(font, Component.translatable("gui." + ElementalBG.MODID + ".menu.deck_short"), left + 10, top + H - 21,
                UiKit.GOLD, true);
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            int x = deckX() + i * (CombatHud.SLOT + CombatHud.GAP);
            int y = top + DECK_Y;
            String key = data.getDeckSlot(i);
            Spell spell = (dragFromSlot == i && dragMoved) ? null : SpellRegistry.get(key);
            CombatHud.drawSlot(g, font, x, y, i, spell, data, now, true);
            if (!dragKey.isEmpty() && dragMoved && isOver(mouseX, mouseY, x, y, CombatHud.SLOT, CombatHud.SLOT)) {
                UiKit.glow(g, x, y, x + CombatHud.SLOT, y + CombatHud.SLOT, 2, 0xE8C870, 1.0F);
                UiKit.rect(g, x + 1, y + 1, x + CombatHud.SLOT - 1, y + CombatHud.SLOT - 1, 0x50FFFFFF);
            }
        }
        if (minecraft != null && minecraft.player != null) {
            g.pose().pushPose();
            g.pose().translate(domainSlotX(), top + DECK_Y + CombatHud.SLOT / 2.0F, 0.0F);
            g.pose().scale(0.85F, 0.85F, 1.0F);
            float t = (System.currentTimeMillis() % 1_000_000L) / 50.0F;
            com.placeholder.modid.elementalbg.client.hud.DomainSlot.draw(g, font, 0.0F, 0.0F, minecraft.player, data, now,
                    1.0F, 0.0F, t);
            g.pose().popPose();
        }
    }

    /** Centre of the fixed round Domain slot after deck slot 6. */
    private float domainSlotX() {
        return deckX() + ElementalProgression.DECK_SIZE * (CombatHud.SLOT + CombatHud.GAP) + 11.0F;
    }

    private boolean overDomainSlot(double mx, double my) {
        float cx = domainSlotX();
        float cy = top + DECK_Y + CombatHud.SLOT / 2.0F;
        return (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= 12.5F * 12.5F;
    }

    private int deckX() {
        return left + DECK_X;
    }

    private void drawTooltips(GuiGraphics g, ElementalProgression data, long now, int mouseX, int mouseY) {
        int ei = elementAt(mouseX, mouseY);
        if (ei >= 0) {
            g.renderComponentTooltip(font, elementTooltip(data, elements.get(ei)), mouseX, mouseY);
            return;
        }
        int si = spellRowAt(mouseX, mouseY);
        if (si >= 0 && selected != null) {
            Spell spell = SpellRegistry.get(selected, si);
            if (spell != null) {
                g.renderComponentTooltip(font, spellTooltip(data, spell), mouseX, mouseY);
            }
            return;
        }
        if (overDomainRow(mouseX, mouseY)) {
            g.renderComponentTooltip(font, domainTooltip(selected), mouseX, mouseY);
            return;
        }
        if (overDomainSlot(mouseX, mouseY) && minecraft != null && minecraft.player != null) {
            Element de = com.placeholder.modid.elementalbg.domain.DomainSkill.element(minecraft.player, data);
            List<Component> lines = de != null ? domainTooltip(de) : new ArrayList<>();
            lines.add(0, Component.translatable("gui." + ElementalBG.MODID + ".domain.slot").withStyle(ChatFormatting.GOLD));
            if (de == null) {
                lines.add(Component.translatable("gui." + ElementalBG.MODID + ".domain.need").withStyle(ChatFormatting.GRAY));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (isOver(mouseX, mouseY, left + 8, top + DECK_Y, DECK_X - 10, CombatHud.SLOT)) {
            g.renderTooltip(font, font.split(Component.translatable("gui." + ElementalBG.MODID + ".menu.hint2"), 220),
                    mouseX, mouseY);
            return;
        }
        int slot = deckSlotAt(mouseX, mouseY);
        if (slot >= 0) {
            Spell spell = SpellRegistry.get(data.getDeckSlot(slot));
            List<Component> lines = spell != null ? spellTooltip(data, spell) : new ArrayList<>();
            if (spell == null) {
                lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.empty_slot", slot + 1)
                        .withStyle(ChatFormatting.GRAY));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private List<Component> elementTooltip(ElementalProgression data, Element e) {
        List<Component> lines = new ArrayList<>();
        lines.add(e.getDisplayName());
        lines.add(Component.translatable(e.getTier().getTranslationKey())
                .withStyle(s -> s.withColor(e.getTier().getRimColor())));
        lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.status",
                Component.translatable("status." + ElementalBG.MODID + "." + e.getStatus().name().toLowerCase(Locale.ROOT)))
                .withStyle(ChatFormatting.GRAY));
        if (e.isFusion()) {
            Element a = ElementRegistry.get(e.getParentA());
            Element b = ElementRegistry.get(e.getParentB());
            lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.parents",
                    a != null ? a.getDisplayName() : "?", b != null ? b.getDisplayName() : "?"));
        }
        if (data.hasElement(e.getId())) {
            int count = Integer.bitCount(data.getSpellMask(e.getId()));
            lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.spells_owned", count,
                    ElementalProgression.SPELLS_PER_ELEMENT).withStyle(ChatFormatting.GREEN));
        } else if (canFuse(data, e)) {
            lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.can_fuse").withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable("gui." + ElementalBG.MODID + ".menu.not_owned").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    private List<Component> spellTooltip(ElementalProgression data, Spell spell) {
        List<Component> lines = new ArrayList<>();
        lines.add(spell.getDisplayName().copy().withStyle(s -> s.withColor(spell.getElement().getPrimaryColor())));
        String archetype = spell.getArchetype().name().toLowerCase(Locale.ROOT);
        lines.add(Component.translatable("archetype." + ElementalBG.MODID + "." + archetype)
                .withStyle(spell.isUltimate() ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        if (spell.isUltra()) {
            lines.add(Component.translatable("gui." + ElementalBG.MODID + ".spell.ultra").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        Component desc = Component.translatable(spell.getNameKey() + ".desc");
        if (net.minecraft.client.resources.language.I18n.exists(spell.getNameKey() + ".desc")) {
            lines.add(desc.copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        }
        String g = "gui." + ElementalBG.MODID + ".spell.";
        lines.add(Component.translatable(g + "cost", fmt(spell.getManaCost()))
                .withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable(g + "cooldown", fmt(spell.getCooldownTicks() / 20.0F)).withStyle(ChatFormatting.GRAY));
        if (spell.getChargeTicks() > 0) {
            lines.add(Component.translatable(g + "charge", fmt(spell.getChargeTicks() / 20.0F)).withStyle(ChatFormatting.GOLD));
        }
        if (spell.getDamage() > 0.0F) {
            lines.add(Component.translatable(g + "damage", fmt(spell.getShownDamage())).withStyle(ChatFormatting.RED));
        }
        if (spell.getHeal() > 0.0F) {
            lines.add(Component.translatable(g + "heal", fmt(spell.getHeal())).withStyle(ChatFormatting.GREEN));
        }
        if (spell.getRadius() > 0.0F) {
            lines.add(Component.translatable(g + "radius", fmt(spell.getRadius())).withStyle(ChatFormatting.GRAY));
        }
        if (spell.modifiesTerrain()) {
            lines.add(Component.translatable(g + "terrain").withStyle(ChatFormatting.DARK_GREEN));
        }
        Element e = spell.getElement();
        if (!data.isSpellUnlocked(e.getId(), spell.getIndex())) {
            int cost = ClientCosts.spellUnlockCost(spell.getIndex(), e.getTier());
            if (data.hasElement(e.getId()) && !data.meetsSpellMilestone(e.getId(), spell.getIndex())) {
                lines.add(Component.translatable(g + "need_mastery", ElementalProgression.spellMasteryLevel(spell.getIndex()),
                        data.getMasteryLevel(e.getId())).withStyle(ChatFormatting.GOLD));
            }
            lines.add(Component.translatable(data.hasElement(e.getId()) ? g + "click_unlock" : g + "need_element", cost)
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(g + "drag").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    private static String fmt(float value) {
        return value == Math.floor(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    // ------------------------------------------------------------------ hit tests

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int elementAt(double mx, double my) {
        for (int i = 0; i < elements.size(); i++) {
            if (isOver(mx, my, cellX[i], cellY[i], CELL, CELL)) {
                return i;
            }
        }
        return -1;
    }

    private int spellRowAt(double mx, double my) {
        if (selected == null) {
            return -1;
        }
        int x = left + RX0;
        int rw = W - RX0 - 8;
        for (int i = 0; i < ElementalProgression.SPELLS_PER_ELEMENT; i++) {
            if (isOver(mx, my, x, top + SPELL_Y + i * ROW_H, rw, ROW_H - 2)) {
                return i;
            }
        }
        return -1;
    }

    private int deckSlotAt(double mx, double my) {
        int x0 = deckX();
        int y = top + DECK_Y;
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            if (isOver(mx, my, x0 + i * (CombatHud.SLOT + CombatHud.GAP), y, CombatHud.SLOT, CombatHud.SLOT)) {
                return i;
            }
        }
        return -1;
    }

    private int filterAt(double mx, double my) {
        int fx = left + 14;
        for (int i = 0; i < FILTERS.length; i++) {
            int w = font.width(Component.translatable("gui." + ElementalBG.MODID + ".menu.filter." + FILTERS[i])) + 8;
            if (isOver(mx, my, fx, top + 36, w, 11)) {
                return i;
            }
            fx += w + 3;
        }
        return -1;
    }

    private static int deckSlotOf(ElementalProgression data, String key) {
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            if (data.getDeckSlot(i).equals(key)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double rmx, double rmy, int button) {
        double mx = rmx / ui;
        double my = rmy / ui;
        for (int t = 0; t < TAB_COUNT; t++) {
            if (isOver(mx, my, tabX(t), top + 5, tabWidth(t), 16)) {
                setTab(t);
                return true;
            }
        }
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        ElementalProgression data = data();
        if (data == null) {
            return false;
        }
        if (tab == TAB_SETTINGS) {
            return button == 0 && settings.mouseClicked(left, top, W, H, mx, my, width, height);
        }
        if (tab == TAB_GUIDE) {
            int ch = GUIDE.chapterAt(left, top, mx, my);
            if (ch >= 0) {
                if (ch != GUIDE.chapter) {
                    GUIDE.chapter = ch;
                    GUIDE.scroll = 0;
                }
                return true;
            }
            Element picked = GUIDE.elementAt(left, top, mx, my);
            if (picked != null) {
                GUIDE.element = picked;
                GUIDE.scroll = 0;
                return true;
            }
            return false;
        }
        if (tab == TAB_MASTERY) {
            List<Element> owned = MasteryPanel.owned(data);
            int row = MasteryPanel.rowAt(left, top, mx, my, masteryScroll, owned.size());
            if (row >= 0) {
                masterySelected = owned.get(row);
                refreshButtons();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.25F));
                return true;
            }
            return false;
        }
        if (tab == TAB_STATS) {
            return false;
        }
        int f = filterAt(mx, my);
        if (f >= 0) {
            filter = f;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.3F));
            return true;
        }
        int ei = elementAt(mx, my);
        if (ei >= 0) {
            selected = elements.get(ei);
            lastSelected = selected.getId();
            refreshButtons();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.4F, 0.25F));
            return true;
        }
        int slot = deckSlotAt(mx, my);
        if (slot >= 0) {
            String key = data.getDeckSlot(slot);
            if (button == 1) {
                if (!key.isEmpty()) {
                    sendAction(ProgressionActionPacket.setDeckSlot(slot, ""));
                }
                return true;
            }
            if (button == 0 && !key.isEmpty()) {
                beginDrag(key, slot, mx, my);
            }
            return true;
        }
        int si = spellRowAt(mx, my);
        if (si >= 0 && selected != null && button == 0) {
            Spell spell = SpellRegistry.get(selected, si);
            if (spell == null) {
                return true;
            }
            if (!data.isSpellUnlocked(selected.getId(), si)) {
                if (data.hasElement(selected.getId())) {
                    sendAction(ProgressionActionPacket.unlockSpell(selected.getId(), si));
                }
                return true;
            }
            if (hasShiftDown()) {
                quickAssign(data, spell.getId());
                return true;
            }
            beginDrag(spell.getId(), -1, mx, my);
            return true;
        }
        return false;
    }

    private void beginDrag(String key, int fromSlot, double mx, double my) {
        dragKey = key;
        dragFromSlot = fromSlot;
        dragMoved = false;
        dragStartX = mx;
        dragStartY = my;
    }

    private void quickAssign(ElementalProgression data, String key) {
        if (deckSlotOf(data, key) >= 0) {
            return;
        }
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            if (data.getDeckSlot(i).isEmpty()) {
                sendAction(ProgressionActionPacket.setDeckSlot(i, key));
                return;
            }
        }
    }

    @Override
    public boolean mouseDragged(double rmx, double rmy, int button, double rdx, double rdy) {
        double mx = rmx / ui;
        double my = rmy / ui;
        double dx = rdx / ui;
        double dy = rdy / ui;
        if (tab == TAB_SETTINGS && settings.mouseDragged(left, top, W, H, mx, my, width, height)) {
            return true;
        }
        if (!dragKey.isEmpty()) {
            if (!dragMoved && (Math.abs(mx - dragStartX) > 3 || Math.abs(my - dragStartY) > 3)) {
                dragMoved = true;
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double rmx, double rmy, int button) {
        double mx = rmx / ui;
        double my = rmy / ui;
        if (settings.mouseReleased()) {
            return true;
        }
        if (!dragKey.isEmpty() && button == 0) {
            String key = dragKey;
            int from = dragFromSlot;
            boolean moved = dragMoved;
            dragKey = "";
            dragFromSlot = -1;
            dragMoved = false;
            if (moved) {
                int target = deckSlotAt(mx, my);
                if (target >= 0 && target != from) {
                    sendAction(ProgressionActionPacket.setDeckSlot(target, key));
                    Minecraft.getInstance().getSoundManager().play(
                            SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.5F));
                } else if (target < 0 && from >= 0) {
                    sendAction(ProgressionActionPacket.setDeckSlot(from, ""));
                }
            }
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        Minecraft mc = Minecraft.getInstance();
        // the key of the open tab closes the menu, the other key switches tab
        if (ModKeys.ELEMENT_MENU.matches(keyCode, scanCode)) {
            if (tab == TAB_ELEMENTS) {
                onClose();
            } else {
                setTab(TAB_ELEMENTS);
            }
            return true;
        }
        if (ModKeys.STATS_MENU.matches(keyCode, scanCode)) {
            if (tab == TAB_STATS) {
                onClose();
            } else {
                setTab(TAB_STATS);
            }
            return true;
        }
        ElementalProgression data = data();
        if (data != null && selected != null && tab == TAB_ELEMENTS) {
            double mx = mc.mouseHandler.xpos() * width / mc.getWindow().getScreenWidth() / ui;
            double my = mc.mouseHandler.ypos() * height / mc.getWindow().getScreenHeight() / ui;
            int si = spellRowAt(mx, my);
            if (si >= 0 && data.isSpellUnlocked(selected.getId(), si)) {
                Spell spell = SpellRegistry.get(selected, si);
                for (int i = 0; i < ElementalProgression.DECK_SIZE && i < mc.options.keyHotbarSlots.length; i++) {
                    if (spell != null && mc.options.keyHotbarSlots[i].matches(keyCode, scanCode)) {
                        sendAction(ProgressionActionPacket.setDeckSlot(i, spell.getId()));
                        return true;
                    }
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double rmx, double rmy, double delta) {
        double mx = rmx / ui;
        double my = rmy / ui;
        ElementalProgression data = data();
        if (data != null && tab == TAB_GUIDE) {
            GUIDE.scroll = Math.max(0, Math.min(GUIDE.maxScroll(H), GUIDE.scroll - (int) Math.signum(delta) * 3));
            return true;
        }
        if (data != null && tab == TAB_MASTERY) {
            int max = Math.max(0, MasteryPanel.owned(data).size() - MasteryPanel.ROWS);
            masteryScroll = Math.max(0, Math.min(max, masteryScroll - (int) Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public void removed() {
        settings.save();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
