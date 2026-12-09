package com.placeholder.modid.elementalbg.integration;

import java.util.Objects;

/**
 * Holder of the active {@link IElementalBGHooks} implementation.
 */
public final class ElementalBGHooks {
    private static volatile IElementalBGHooks instance = new DefaultElementalBGHooks();

    private ElementalBGHooks() {
    }

    public static IElementalBGHooks get() {
        return instance;
    }

    public static void set(IElementalBGHooks hooks) {
        instance = Objects.requireNonNull(hooks, "hooks");
    }
}
