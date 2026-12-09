package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.ClientInputHandler;
import com.placeholder.modid.elementalbg.client.ModKeys;
import com.placeholder.modid.elementalbg.client.hud.SkillHud;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * Bảng chọn nguyên tố cho phép trượng: 4 ô xếp hình thoi quanh tâm màn hình (Lửa trên, Băng phải, Sét dưới, Đất trái).
 * Cách dùng: giữ phím mở bảng, rê chuột về hướng nguyên tố rồi thả phím; hoặc nhấn nhanh để mở,
 * bấm chuột / phím 1-4 để chọn. Không tạm dừng game. Vị trí ô và chữ được tính sẵn khi mở bảng.
 */
@OnlyIn(Dist.CLIENT)
public class ElementWheelScreen extends Screen {
    private static final StaffElement[] ELEMENTS = StaffElement.values();
    private static final int TILE_W = 112;
    private static final int TILE_H = 44;
    private static final int RADIUS = 62;
    private static final int DEAD_ZONE = 14;
    /** Hướng của từng ô (theo thứ tự StaffElement): trên, phải, dưới, trái. */
    private static final int[][] DIRS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private final int[] tileX = new int[ELEMENTS.length];
    private final int[] tileY = new int[ELEMENTS.length];
    private final String[] stats = new String[ELEMENTS.length];
    private final Component[] names = new Component[ELEMENTS.length];
    private List<FormattedCharSequence> descLines = List.of();
    private int descFor = -1;
    private int hovered = -1;
    private int openTicks = 0;
    private boolean holdMode = true;

    public ElementWheelScreen() {
        super(Component.translatable("screen." + ElementalBG.MODID + ".wheel"));
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        for (StaffElement e : ELEMENTS) {
            int i = e.ordinal();
            int[] d = DIRS[i % DIRS.length];
            int ox = d[0] * (RADIUS + TILE_W / 2 - 20);
            int oy = d[1] * RADIUS;
            tileX[i] = cx + ox - TILE_W / 2;
            tileY[i] = cy + oy - TILE_H / 2;
            names[i] = SkillHud.staffName(e);
            stats[i] = String.format(Locale.ROOT, "%d✦  %.1fs  %.0f⚔", e.manaCost, e.cooldownTicks / 20.0, e.damage);
        }
        hovered = minecraft != null && minecraft.player != null
                ? ClientInputHandler.selected(minecraft.player).ordinal() : 0;
        descFor = -1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        openTicks++;
        if (minecraft == null) {
            return;
        }
        InputConstants.Key key = ModKeys.WHEEL.getKey();
        boolean down = key.getType() == InputConstants.Type.KEYSYM
                && InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue());
        if (!down && holdMode) {
            if (openTicks > 5) {
                confirm(hovered);
            } else {
                holdMode = false;
            }
        }
    }

    private void updateHover(double mouseX, double mouseY) {
        for (int i = 0; i < ELEMENTS.length; i++) {
            if (mouseX >= tileX[i] && mouseX < tileX[i] + TILE_W && mouseY >= tileY[i] && mouseY < tileY[i] + TILE_H) {
                hovered = i;
                return;
            }
        }
        double dx = mouseX - width / 2.0;
        double dy = mouseY - height / 2.0;
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) {
            return;
        }
        if (Math.abs(dy) > Math.abs(dx)) {
            hovered = dy < 0 ? 0 : 2;
        } else {
            hovered = dx > 0 ? 1 : 3;
        }
    }

    private void confirm(int index) {
        if (index >= 0 && index < ELEMENTS.length) {
            ClientInputHandler.select(ELEMENTS[index]);
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        updateHover(mouseX, mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            confirm(hovered);
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + ELEMENTS.length) {
            confirm(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        if (!holdMode && ModKeys.WHEEL.matches(keyCode, scanCode)) {
            confirm(hovered);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        updateHover(mouseX, mouseY);
        int cx = width / 2;
        int cy = height / 2;
        g.drawCenteredString(font, title, cx, tileY[0] - 16, 0xE8D27A);

        ElementalProgression data = minecraft != null && minecraft.player != null
                ? ElementalProgressionCapability.get(minecraft.player).orElse(null) : null;
        StaffElement selected = data != null ? data.getSelectedStaff() : null;
        long now = minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0L;
        for (StaffElement e : ELEMENTS) {
            int i = e.ordinal();
            int x = tileX[i];
            int y = tileY[i];
            int c = SkillHud.argb(e);
            boolean isHover = i == hovered;
            g.fill(x, y, x + TILE_W, y + TILE_H, isHover ? (c & 0x00FFFFFF) | 0x60000000 : 0xC0101018);
            int border = isHover ? c : 0xFF3A3A48;
            g.fill(x, y, x + TILE_W, y + 1, border);
            g.fill(x, y + TILE_H - 1, x + TILE_W, y + TILE_H, border);
            g.fill(x, y, x + 1, y + TILE_H, border);
            g.fill(x + TILE_W - 1, y, x + TILE_W, y + TILE_H, border);

            g.renderItem(SkillHud.icon(e), x + 5, y + 5);
            g.drawString(font, names[i], x + 25, y + 6, 0xFFFFFF, true);
            g.drawString(font, String.valueOf(i + 1), x + TILE_W - 9, y + 4, 0x808090, false);
            int remaining = data != null ? data.getCooldownRemaining(e.cooldownKey(), now) : 0;
            if (remaining > 0) {
                g.drawString(font, String.format(Locale.ROOT, "%.1fs", remaining / 20.0), x + 6, y + 30, 0xFFAA55, true);
            } else {
                g.drawString(font, stats[i], x + 6, y + 30, 0xA8C8E8, true);
            }
            if (e == selected) {
                g.drawString(font, "✔", x + TILE_W - 10, y + TILE_H - 11, 0x55FF55, true);
            }
        }

        g.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xC0FFFFFF);

        if (hovered >= 0) {
            if (descFor != hovered) {
                descLines = font.split(Component.translatable(
                        "staff." + ElementalBG.MODID + "." + ELEMENTS[hovered].key() + ".desc"), 260);
                descFor = hovered;
            }
            int ly = tileY[2] + TILE_H + 8;
            for (FormattedCharSequence line : descLines) {
                g.drawCenteredString(font, line, cx, ly, 0xD0D0D0);
                ly += 10;
            }
        }
        g.drawCenteredString(font, Component.translatable("screen." + ElementalBG.MODID + ".wheel_hint"), cx, height - 20, 0x909090);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
