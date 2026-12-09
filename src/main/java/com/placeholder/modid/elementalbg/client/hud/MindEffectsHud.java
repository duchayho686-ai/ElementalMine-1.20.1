package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.event.MovementInputUpdateEvent;

/**
 * 0.12.0: what the light / nightmare status effects do to the local player's screen and controls.
 * DAZZLED whites the screen out (fading in the last two seconds); DISORIENTED tints the edges and
 * mirrors the movement keys. Pure client, reads the player's own synced effects, no packets.
 */
public final class MindEffectsHud {
    private MindEffectsHud() {
    }

    public static void render(GuiGraphics graphics, int width, int height) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        MobEffectInstance dazzle = player.getEffect(ElementalBGRegistries.DAZZLED.get());
        if (dazzle != null) {
            float a = Math.min(1.0F, dazzle.getDuration() / 40.0F) * 0.88F;
            graphics.fill(0, 0, width, height, argb(a, 0xFFFDF2));
        }
        MobEffectInstance dread = player.getEffect(ElementalBGRegistries.DISORIENTED.get());
        if (dread != null) {
            float fade = Math.min(1.0F, dread.getDuration() / 20.0F);
            float pulse = 0.5F + 0.5F * (float) Math.sin(player.tickCount * 0.25D);
            int edge = Math.max(8, Math.min(width, height) / 6);
            int steps = 6;
            for (int i = 0; i < steps; i++) {
                float a = fade * (0.32F + 0.12F * pulse) * (1.0F - i / (float) steps);
                int col = argb(a, 0x5A0A2E);
                int d = edge * i / steps;
                int w = Math.max(1, edge / steps);
                graphics.fill(0, d, width, d + w, col);
                graphics.fill(0, height - d - w, width, height - d, col);
                graphics.fill(d, 0, d + w, height, col);
                graphics.fill(width - d - w, 0, width - d, height, col);
            }
        }
    }

    /** Mirrors the movement keys while disoriented (forward walks back, left walks right). */
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!event.getEntity().hasEffect(ElementalBGRegistries.DISORIENTED.get())) {
            return;
        }
        var input = event.getInput();
        input.forwardImpulse = -input.forwardImpulse;
        input.leftImpulse = -input.leftImpulse;
        boolean up = input.up;
        input.up = input.down;
        input.down = up;
        boolean left = input.left;
        input.left = input.right;
        input.right = left;
    }

    private static int argb(float a, int rgb) {
        int alpha = Math.max(0, Math.min(255, Math.round(a * 255.0F)));
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }
}
