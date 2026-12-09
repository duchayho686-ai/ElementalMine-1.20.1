package com.placeholder.modid.elementalbg.spell;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

/**
 * 0.14.0 world rules of the mod. Saved by vanilla with the world's other game rules, so they need no
 * data of their own; changed with {@code /elm gamerule ...} (or the vanilla {@code /gamerule}).
 */
public final class ElmGameRules {
    /** No spell or staff cooldowns for anyone in this world (mana is still paid). */
    public static final GameRules.Key<GameRules.BooleanValue> NO_COOLDOWN =
            GameRules.register("elmNoCooldown", GameRules.Category.PLAYER, GameRules.BooleanValue.create(false));

    private ElmGameRules() {
    }

    /** Forces the class (and so the rule registration) to load during mod construction. */
    public static void init() {
    }

    public static boolean noCooldown(ServerPlayer player) {
        return player.server.getGameRules().getBoolean(NO_COOLDOWN);
    }
}
