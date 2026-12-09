package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.spell.CombatModeRules;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;

/**
 * Combat mode locks the selected hotbar item (0.15.0): the item stays in the hand, drawn and usable as usual,
 * but the mouse wheel, hotbar keys 6-9 (1-5 cast spells, see {@link ClientInputHandler}), the pick-block key
 * and the swap-hands key no longer change it. Client only, no packets, no data per player.
 */
@OnlyIn(Dist.CLIENT)
public final class CombatHands {
    private CombatHands() {
    }

    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && CombatModeRules.inCombat(mc.player);
    }

    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (Minecraft.getInstance().screen == null && active()) {
            event.setCanceled(true);
        }
    }

    /** Called at the start of every client tick: the swap-hands key does nothing in combat mode. */
    static void swallowSwapKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && active()) {
            while (mc.options.keySwapOffhand.consumeClick()) {
                // swallowed
            }
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isPickBlock() && active()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}
