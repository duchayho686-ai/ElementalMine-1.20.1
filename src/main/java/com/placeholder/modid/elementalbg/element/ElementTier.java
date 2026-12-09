package com.placeholder.modid.elementalbg.element;

import com.placeholder.modid.elementalbg.ElementalBG;

/**
 * The five rarity tiers. The rim color is used by the GUI / icon generator, the cost
 * multiplier scales the shard cost of unlocking spells.
 */
public enum ElementTier {
    STARTER("starter", 0xB0B0B0, 1.0F),
    BASIC("basic", 0x6FD06F, 1.0F),
    COMMON_FUSION("common_fusion", 0x4FA8FF, 1.5F),
    RARE("rare", 0xB25CFF, 2.0F),
    SUPERIOR("superior", 0xFFB830, 3.0F);

    private final String serializedName;
    private final int rimColor;
    private final float costMultiplier;

    ElementTier(String serializedName, int rimColor, float costMultiplier) {
        this.serializedName = serializedName;
        this.rimColor = rimColor;
        this.costMultiplier = costMultiplier;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public int getRimColor() {
        return rimColor;
    }

    public float getCostMultiplier() {
        return costMultiplier;
    }

    public String getTranslationKey() {
        return "tier." + ElementalBG.MODID + "." + serializedName;
    }
}
