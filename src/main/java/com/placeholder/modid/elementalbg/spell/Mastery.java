package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.trial.AwakeningTrial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

/**
 * 0.18.0: element mastery. Server rules only; the numbers live in {@link ElementalProgression}.
 * <ul>
 *   <li>Each element levels 0..10 from its own xp: damage dealt with its spells (capped per hit), kills and
 *   reactions. Every level gives +{@link #DAMAGE_PER_LEVEL} damage to that element's spells.</li>
 *   <li>Skill tree: at levels 3, 6 and 9 a tier opens; pick one of two perks per tier (free; a reset costs
 *   {@link #RESET_COST} diamonds).</li>
 *   <li>Awakening at level 10 for {@link #AWAKEN_COST} diamonds: +15% damage, -10% mana and cooldown.</li>
 * </ul>
 * Perks: tier 1 A Thrift (-20% mana) / B Quick Hands (-15% cooldown); tier 2 A Might (+10% damage) /
 * B Catalyst (this element's reactions +50% bonus, its marks last 8 s); tier 3 A Critical (20% chance x1.6) /
 * B Leech (heal 5% of damage dealt).
 */
public final class Mastery {
    /** 0.21.0: +0.2% per level, +20% at level 100 (same total as the old 2% x 10). */
    public static final float DAMAGE_PER_LEVEL = 0.002F;
    public static final int AWAKEN_COST = 10;
    /** 0.24.0: diamonds offered at the ritual of each awakening tier (Awakened, Enlightened, Transcended). */
    public static final int[] TIER_COST = {10, 25, 50};
    /** 0.24.0: damage bonus and mana / cooldown cut per awakening tier (index = tier). */
    public static final float[] TIER_DAMAGE = {0.0F, 0.15F, 0.25F, 0.35F};
    public static final float[] TIER_SAVING = {0.0F, 0.10F, 0.15F, 0.20F};
    /** 0.24.0: Transcendence also needs this many other elements awakened (tier 1 or more). */
    public static final int TRANSCEND_OTHER_AWAKENED = 2;
    public static final int RESET_COST = 2;

    public static final int T1_THRIFT = 1;
    public static final int T1_QUICK = 2;
    public static final int T2_MIGHT = 1;
    public static final int T2_CATALYST = 2;
    public static final int T3_CRIT = 1;
    public static final int T3_LEECH = 2;

    private Mastery() {
    }

    private static ElementalProgression data(ServerPlayer player) {
        return ElementalProgressionCapability.get(player).orElse(null);
    }

    // ------------------------------------------------------------------ modifiers

    /** Damage factor of this caster's mastery of the spell's element (level, Might, awakening). */
    public static float damageFactor(ServerPlayer caster, Spell spell) {
        ElementalProgression data = data(caster);
        if (data == null || SpellBench.running()) {
            return 1.0F; // 0.21.0: the balance bench measures the bare spell
        }
        String id = spell.getElement().getId();
        float f = 1.0F + data.getMasteryLevel(id) * DAMAGE_PER_LEVEL;
        if (data.getPerk(id, 1) == T2_MIGHT) {
            f += 0.10F;
        }
        f += TIER_DAMAGE[data.getAwakenTier(id)];
        // 0.20.0: terrain resonance (awakened elements only)
        f += TerrainResonance.level(data, spell) * TerrainResonance.DAMAGE_PER_LEVEL;
        if (com.placeholder.modid.elementalbg.explore.ResonanceGemItem.held(caster)) {
            f += com.placeholder.modid.elementalbg.explore.ResonanceGemItem.BONUS;
        }
        return f;
    }

    public static float manaCost(ElementalProgression data, Spell spell) {
        String id = spell.getElement().getId();
        float f = 1.0F;
        if (data.getPerk(id, 0) == T1_THRIFT) {
            f -= 0.20F;
        }
        f -= TIER_SAVING[data.getAwakenTier(id)];
        return spell.getManaCost() * f;
    }

    public static int cooldown(ElementalProgression data, Spell spell) {
        String id = spell.getElement().getId();
        float f = 1.0F;
        if (data.getPerk(id, 0) == T1_QUICK) {
            f -= 0.15F;
        }
        f -= TIER_SAVING[data.getAwakenTier(id)];
        f -= TerrainResonance.level(data, spell) * TerrainResonance.COOLDOWN_PER_LEVEL;
        return Math.max(1, Math.round(spell.getCooldownTicks() * f));
    }

    public static boolean hasCatalyst(ServerPlayer caster, Spell spell) {
        ElementalProgression data = data(caster);
        return data != null && data.getPerk(spell.getElement().getId(), 1) == T2_CATALYST;
    }

    /** Critical perk: the damage of one hit, maybe raised. */
    static float critical(SpellContext ctx, float amount) {
        ElementalProgression data = data(ctx.caster());
        if (data != null && data.getPerk(ctx.spell().getElement().getId(), 2) == T3_CRIT
                && ctx.caster().getRandom().nextFloat() < 0.20F) {
            return amount * 1.6F;
        }
        return amount;
    }

    // ------------------------------------------------------------------ xp

    /** After a landed spell hit: xp for the element, Leech healing. */
    static void onHit(SpellContext ctx, LivingEntity target, float dealt) {
        ServerPlayer caster = ctx.caster();
        if (caster instanceof net.minecraftforge.common.util.FakePlayer) {
            return; // 0.24.0: element shadows cast through a puppet player that has no mastery
        }
        ElementalProgression data = data(caster);
        if (data == null || target == caster) {
            return;
        }
        String id = ctx.spell().getElement().getId();
        if (data.getPerk(id, 2) == T3_LEECH) {
            caster.heal(dealt * 0.05F);
        }
        int xp = Math.max(1, Math.min(8, Math.round(dealt * 0.4F)));
        if (!target.isAlive()) {
            boolean boss = target instanceof EnderDragon || target instanceof WitherBoss
                    || target.getPersistentData().getBoolean(ElementalBG.MODID + "_boss");
            xp += boss ? 150 : 15;
        }
        gain(caster, data, ctx.spell().getElement(), xp);
    }

    static void onReaction(ServerPlayer caster, Spell spell) {
        ElementalProgression data = data(caster);
        if (data != null) {
            gain(caster, data, spell.getElement(), 4);
        }
    }

    public static void gain(ServerPlayer player, ElementalProgression data, Element element, int xp) {
        if (SpellBench.running() || player instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        int level = data.addMasteryXp(element.getId(), xp);
        if (level < 0) {
            return;
        }
        Component name = Component.translatable("element." + ElementalBG.MODID + "." + element.getId())
                .withStyle(st -> st.withColor(element.getPrimaryColor()));
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".mastery.level", name, level)
                .withStyle(ChatFormatting.GOLD));
        int tier = java.util.Arrays.binarySearch(ElementalProgression.MASTERY_TIER_LEVEL, level);
        for (int i = 1; i < ElementalProgression.SPELL_MASTERY_LEVEL.length; i++) {
            if (ElementalProgression.SPELL_MASTERY_LEVEL[i] == level) {
                player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".mastery.skill", i + 1, name)
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        if (tier >= 0) {
            player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".mastery.tier", tier + 1)
                    .withStyle(ChatFormatting.YELLOW));
        } else if (level == ElementalProgression.MASTERY_MAX_LEVEL) {
            player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".mastery.can_awaken", AWAKEN_COST)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.3F);
        ElementalProgressionCapability.syncFull(player);
    }

    // ------------------------------------------------------------------ actions (from the menu)

    public static boolean choosePerk(ServerPlayer player, String elementId, int tier, int choice) {
        ElementalProgression data = data(player);
        if (data == null || !data.hasElement(elementId) || !data.choosePerk(elementId, tier, choice)) {
            return false;
        }
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    public static boolean resetPerks(ServerPlayer player, String elementId) {
        ElementalProgression data = data(player);
        if (data == null || !data.hasElement(elementId) || data.getPerk(elementId, 0) == 0
                || !data.trySpendDiamonds(RESET_COST)) {
            return false;
        }
        data.resetPerks(elementId);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    /**
     * 0.24.0: why the next awakening tier of this element can not be tried now, or null when it can. Rules: tier 1
     * needs mastery 100; tier 2 needs tier 1; tier 3 needs tier 2 and {@link #TRANSCEND_OTHER_AWAKENED} other
     * awakened elements; each ritual costs {@link #TIER_COST} diamonds; after a lost trial, one in-game day.
     */
    public static Component awakenBlocker(ElementalProgression data, String elementId, long gameTime) {
        if (!data.hasElement(elementId)) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.not_owned");
        }
        int tier = data.getAwakenTier(elementId);
        if (tier >= ElementalProgression.AWAKEN_MAX) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.max");
        }
        if (data.getMasteryLevel(elementId) < ElementalProgression.MASTERY_MAX_LEVEL) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.need_level",
                    ElementalProgression.MASTERY_MAX_LEVEL);
        }
        if (tier == ElementalProgression.AWAKEN_ENLIGHTENED && otherAwakened(data, elementId) < TRANSCEND_OTHER_AWAKENED) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.need_others", TRANSCEND_OTHER_AWAKENED);
        }
        long ready = data.getTrialReadyTick(elementId);
        if (ready > gameTime) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.wait", formatWait(ready - gameTime));
        }
        if (data.getDiamonds() < TIER_COST[tier]) {
            return Component.translatable("message." + ElementalBG.MODID + ".trial.need_diamonds", TIER_COST[tier]);
        }
        return null;
    }

    public static int otherAwakened(ElementalProgression data, String elementId) {
        int n = 0;
        for (Element e : ElementRegistry.all()) {
            if (!e.getId().equals(elementId) && data.isAwakened(e.getId())) {
                n++;
            }
        }
        return n;
    }

    /** Ticks as "m:ss" of real time (20 ticks a second). */
    public static String formatWait(long ticks) {
        long secs = (ticks + 19) / 20;
        return String.format(java.util.Locale.ROOT, "%d:%02d", secs / 60, secs % 60);
    }

    /** 0.24.0: the menu's awaken button starts the trial against the element shadow (see AwakeningTrial). */
    public static boolean awaken(ServerPlayer player, String elementId) {
        return AwakeningTrial.start(player, elementId, false);
    }

    /** Called by the trial when the shadow falls: raises the tier, with the old celebration. */
    public static void grantTier(ServerPlayer player, ElementalProgression data, Element element, int tier) {
        String elementId = element.getId();
        data.setAwakenTier(elementId, tier);
        Component name = Component.translatable("element." + ElementalBG.MODID + "." + elementId)
                .withStyle(st -> st.withColor(element.getPrimaryColor()));
        Component tierName = Component.translatable("awaken." + ElementalBG.MODID + ".tier." + tier);
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.won", name, tierName)
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        Spell ult = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
        if (ult != null) {
            SpellFx.send(player.serverLevel(), ult, SpellFxPacket.FX_ULTIMATE_RELEASE, player.position(), player.getYRot(),
                    player.getXRot(), player.getId(), 0);
        }
        ElementalProgressionCapability.syncFull(player);
    }
}
