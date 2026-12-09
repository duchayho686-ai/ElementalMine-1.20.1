package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lookup table for spell definitions. Hand-made spells (phase 3 element files) first, then
 * {@link GeneratedSpellKits} fills every empty slot.
 */
public final class SpellRegistry {
    private static final Map<String, Spell> SPELLS = new LinkedHashMap<>();

    private SpellRegistry() {
    }

    private static boolean frozen;

    /**
     * Called once from module bootstrap after every hand-made spell file registered its
     * spells. Fills the remaining slots with generated kits and freezes the table.
     */
    public static synchronized void bootstrap() {
        if (frozen) {
            return;
        }
        GeneratedSpellKits.fillMissing();
        frozen = true;
    }

    public static synchronized Spell register(Spell spell) {
        if (frozen) {
            throw new IllegalStateException("SpellRegistry is frozen, register spells before bootstrap()");
        }
        if (SPELLS.putIfAbsent(spell.getId(), spell) != null) {
            throw new IllegalStateException("Duplicate spell " + spell.getId());
        }
        return spell;
    }

    @Nullable
    public static Spell get(@Nullable String id) {
        return id == null ? null : SPELLS.get(id);
    }

    @Nullable
    public static Spell get(Element element, int index) {
        return SPELLS.get(SpellRef.key(element.getId(), index));
    }

    /** Returns the 5 spells of an element; missing entries are null. */
    public static Spell[] forElement(Element element) {
        Spell[] result = new Spell[ElementalProgression.SPELLS_PER_ELEMENT];
        for (int i = 0; i < result.length; i++) {
            result[i] = get(element, i);
        }
        return result;
    }

    public static Collection<Spell> all() {
        return Collections.unmodifiableCollection(SPELLS.values());
    }

    public static int size() {
        return SPELLS.size();
    }
}
