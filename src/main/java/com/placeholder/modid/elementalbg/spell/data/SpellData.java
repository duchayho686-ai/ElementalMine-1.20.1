package com.placeholder.modid.elementalbg.spell.data;

/**
 * Registers all hand-made spells (34 elements x 5 = 170). Must run after
 * {@code ElementRegistry.bootstrap()} and before {@code SpellRegistry.bootstrap()}.
 */
public final class SpellData {
    private static boolean registered;

    private SpellData() {
    }

    public static synchronized void registerAll() {
        if (registered) {
            return;
        }
        registered = true;
        StarterBasicElements.register();
        FusionElements.register();
        RareElements.register();
        SuperiorElements.register();
    }
}
