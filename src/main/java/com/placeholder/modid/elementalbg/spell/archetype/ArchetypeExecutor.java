package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.spell.SpellContext;

/**
 * Server-side behaviour of one {@link com.placeholder.modid.elementalbg.spell.SpellArchetype}.
 * Called after costs were paid and the cooldown started.
 */
@FunctionalInterface
public interface ArchetypeExecutor {
    void execute(SpellContext ctx);
}
