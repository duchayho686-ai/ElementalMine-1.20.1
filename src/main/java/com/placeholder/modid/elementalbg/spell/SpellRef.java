package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;

import javax.annotation.Nullable;

/**
 * Lightweight spell reference "elementId:index" (index 0..5, 4 = ultimate, 5 = ultra ultimate). Used by the
 * capability and packets so they work before/independently of the full spell table.
 */
public record SpellRef(Element element, int index) {

    public static String key(String elementId, int index) {
        return elementId + ":" + index;
    }

    public String key() {
        return key(element.getId(), index);
    }

    /** Ultimate (index 4) or Ultra Ultimate (index 5). */
    public boolean isUltimate() {
        return index >= ElementalProgression.ULTIMATE_INDEX;
    }

    public boolean isUltra() {
        return index == ElementalProgression.ULTRA_INDEX;
    }

    @Nullable
    public static SpellRef parse(@Nullable String key) {
        if (key == null || key.isEmpty() || key.length() > 48) {
            return null;
        }
        int sep = key.lastIndexOf(':');
        if (sep <= 0 || sep == key.length() - 1) {
            return null;
        }
        Element element = ElementRegistry.get(key.substring(0, sep));
        if (element == null) {
            return null;
        }
        int index;
        try {
            index = Integer.parseInt(key.substring(sep + 1));
        } catch (NumberFormatException e) {
            return null;
        }
        if (index < 0 || index >= ElementalProgression.SPELLS_PER_ELEMENT) {
            return null;
        }
        return new SpellRef(element, index);
    }
}
