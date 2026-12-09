package com.placeholder.modid.elementalbg.registry;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Attribute-only status effect (stun, root, freeze, time stop). The actual movement lock is
 * done through attribute modifiers, so there is no per-tick logic and no server cost.
 */
public class ElementalStatusEffect extends MobEffect {
    public ElementalStatusEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
