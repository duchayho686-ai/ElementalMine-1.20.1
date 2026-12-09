package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import net.minecraft.world.entity.player.Player;

/**
 * Combat mode: keys 1-5 cast spells. Since 0.15.0 the held item stays in the hand and works as usual (it is
 * only locked in place on the client by {@code client/CombatHands}).
 */
public final class CombatModeRules {
    private CombatModeRules() {
    }

    public static boolean inCombat(Player player) {
        return player != null && ElementalProgressionCapability.get(player)
                .map(ElementalProgression::isCombatMode).orElse(false);
    }
}
