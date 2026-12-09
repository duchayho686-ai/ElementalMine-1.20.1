package com.placeholder.modid.elementalbg.integration;

import com.placeholder.modid.elementalbg.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Integration seam between the spell engine and the stats / party / claim system of the
 * host modpack. Every method is called on the logical server only.
 * Replace the implementation with {@link ElementalBGHooks#set(IElementalBGHooks)} during
 * mod construction or common setup.
 */
public interface IElementalBGHooks {

    /** Full pre-cast validation (unlocked, cooldown, enough resources, not stunned...). */
    boolean canCastSpell(ServerPlayer player, Spell spell);

    /** Spends mana. Returns false (and spends nothing) if the player cannot afford it. */
    boolean consumeMana(ServerPlayer player, float amount);

    /**
     * Spends stamina. Since 0.8.0 the module has no stamina bar and never calls this; it stays so
     * existing integrations keep compiling. The default accepts everything.
     */
    @Deprecated
    default boolean consumeStamina(ServerPlayer player, float amount) {
        return true;
    }

    /** Multiplier applied to every spell damage dealt by this player. */
    float getDamageMultiplier(ServerPlayer player);

    /** True when the target must not be hurt or debuffed by the caster's spells. */
    boolean isAllyOrProtected(ServerPlayer caster, LivingEntity target);
}
