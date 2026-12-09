package com.placeholder.modid.elementalbg.capability;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementTier;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.SpellRef;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Server-authoritative progression actions (roll, unlock spell, fuse, edit deck). Every
 * client request goes through here; the client never mutates its own state.
 */
public final class ProgressionActions {

    private ProgressionActions() {
    }

    // ------------------------------------------------------------------ starter

    /** 0.21.0: number of random elements a new player starts with (was 1). */
    public static final int STARTER_COUNT = 3;

    /**
     * 0.21.0: a new player gets {@link #STARTER_COUNT} different random elements from the Starter and Basic tiers
     * (fire, water, grass, wind, storm, earth, sound), each with skill 1 unlocked and put on deck slots 1..3.
     */
    public static void grantRandomStarter(ServerPlayer player, ElementalProgression data) {
        List<Element> pool = new ArrayList<>();
        pool.addAll(ElementRegistry.byTier(ElementTier.STARTER));
        pool.addAll(ElementRegistry.byTier(ElementTier.BASIC));
        pool.removeIf(e -> data.hasElement(e.getId()));
        if (pool.isEmpty()) {
            data.setStarterGranted(true);
            return;
        }
        java.util.Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong()));
        int n = Math.min(STARTER_COUNT, pool.size());
        MutableComponent names = Component.empty();
        for (int i = 0; i < n; i++) {
            Element e = pool.get(i);
            data.unlockElement(e.getId());
            data.unlockSpell(e.getId(), 0);
            if (i < ElementalProgression.DECK_SIZE && data.getDeckSlot(i).isEmpty()) {
                data.setDeckSlot(i, SpellRef.key(e.getId(), 0));
            }
            if (i > 0) {
                names.append(Component.literal(", "));
            }
            names.append(e.getDisplayName().copy().withStyle(st -> st.withColor(e.getPrimaryColor())));
        }
        data.setStarterGranted(true);
        player.displayClientMessage(msg("starter3", names).withStyle(ChatFormatting.AQUA), false);
    }

    // ------------------------------------------------------------------ roll

    public static boolean rollElement(ServerPlayer player) {
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        if (opt.isEmpty()) {
            return false;
        }
        ElementalProgression data = opt.get();
        int cost = ElementalBGConfig.ROLL_COST_DIAMONDS.get();
        if (data.getDiamonds() < cost) {
            fail(player, msg("roll.not_enough", cost, data.getDiamonds()));
            return false;
        }

        List<Element> basicPool = new ArrayList<>();
        basicPool.addAll(unownedRollable(data, ElementTier.STARTER));
        basicPool.addAll(unownedRollable(data, ElementTier.BASIC));
        // 0.21.0 milestones: Rare and Superior elements only enter the pool once total mastery is high enough
        int total = data.getTotalMasteryLevel();
        List<Element> rarePool = total >= ElementalProgression.RARE_TOTAL_LEVEL
                ? unownedRollable(data, ElementTier.RARE) : new ArrayList<>();
        List<Element> superiorPool = total >= ElementalProgression.SUPERIOR_TOTAL_LEVEL
                ? unownedRollable(data, ElementTier.SUPERIOR) : new ArrayList<>();

        int wBasic = basicPool.isEmpty() ? 0 : ElementalBGConfig.ROLL_WEIGHT_BASIC.get();
        int wRare = rarePool.isEmpty() ? 0 : ElementalBGConfig.ROLL_WEIGHT_RARE.get();
        int wSuperior = superiorPool.isEmpty() ? 0 : ElementalBGConfig.ROLL_WEIGHT_SUPERIOR.get();
        int weights = wBasic + wRare + wSuperior;
        if (weights <= 0) {
            fail(player, total < ElementalProgression.RARE_TOTAL_LEVEL
                    ? msg("roll.need_mastery", ElementalProgression.RARE_TOTAL_LEVEL, total) : msg("roll.exhausted"));
            return false;
        }

        RandomSource random = player.getRandom();
        int pick = random.nextInt(weights);
        List<Element> pool = pick < wBasic ? basicPool : (pick < wBasic + wRare ? rarePool : superiorPool);
        Element rolled = pool.get(random.nextInt(pool.size()));

        data.trySpendDiamonds(cost);
        data.unlockElement(rolled.getId());
        data.unlockSpell(rolled.getId(), 0);
        playSound(player, ElementalBGRegistries.ELEMENT_UNLOCK.get(), 1.0F);
        player.displayClientMessage(msg("roll.success", rolled.getDisplayName(),
                Component.translatable(rolled.getTier().getTranslationKey())).withStyle(ChatFormatting.GOLD), false);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    private static List<Element> unownedRollable(ElementalProgression data, ElementTier tier) {
        List<Element> result = new ArrayList<>();
        for (Element element : ElementRegistry.byTier(tier)) {
            if (element.isRollable() && !data.hasElement(element.getId())) {
                result.add(element);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ unlock spell

    public static boolean unlockSpell(ServerPlayer player, String elementId, int index) {
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        Element element = ElementRegistry.get(elementId);
        if (opt.isEmpty() || element == null || index < 0 || index >= ElementalProgression.SPELLS_PER_ELEMENT) {
            fail(player, msg("spell.invalid"));
            return false;
        }
        ElementalProgression data = opt.get();
        if (!data.hasElement(elementId)) {
            fail(player, msg("spell.missing_element", element.getDisplayName()));
            return false;
        }
        if (data.isSpellUnlocked(elementId, index)) {
            fail(player, msg("spell.already"));
            return false;
        }
        int need = ElementalProgression.spellMasteryLevel(index);
        if (!data.meetsSpellMilestone(elementId, index) && !player.getAbilities().instabuild) {
            fail(player, msg("spell.need_mastery", element.getDisplayName(), need, data.getMasteryLevel(elementId)));
            return false;
        }
        int cost = ElementalBGConfig.spellUnlockCost(index, element.getTier());
        if (!data.trySpendShards(cost)) {
            fail(player, msg("spell.not_enough_shards", cost, data.getShards()));
            return false;
        }
        data.unlockSpell(elementId, index);
        playSound(player, ElementalBGRegistries.ELEMENT_UNLOCK.get(), 1.3F);
        player.displayClientMessage(msg("spell.unlocked", index + 1, element.getDisplayName())
                .withStyle(ChatFormatting.GREEN), false);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    // ------------------------------------------------------------------ fusion

    public static boolean fuse(ServerPlayer player, String resultElementId) {
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        Element result = ElementRegistry.get(resultElementId);
        if (opt.isEmpty() || result == null) {
            fail(player, msg("unknown_element", resultElementId));
            return false;
        }
        if (!result.isFusion()) {
            fail(player, msg("fusion.not_fusion", result.getDisplayName()));
            return false;
        }
        ElementalProgression data = opt.get();
        if (data.hasElement(result.getId())) {
            fail(player, msg("fusion.already_owned", result.getDisplayName()));
            return false;
        }
        Element parentA = ElementRegistry.get(result.getParentA());
        Element parentB = ElementRegistry.get(result.getParentB());
        if (parentA == null || parentB == null || !data.hasElement(parentA.getId()) || !data.hasElement(parentB.getId())) {
            Component a = parentA != null ? parentA.getDisplayName() : Component.literal("?");
            Component b = parentB != null ? parentB.getDisplayName() : Component.literal("?");
            fail(player, msg("fusion.missing_parents", a, b));
            return false;
        }
        int lv = ElementalProgression.FUSION_PARENT_LEVEL;
        if ((data.getMasteryLevel(parentA.getId()) < lv || data.getMasteryLevel(parentB.getId()) < lv)
                && !player.getAbilities().instabuild) {
            fail(player, msg("fusion.need_mastery", parentA.getDisplayName(), parentB.getDisplayName(), lv));
            return false;
        }
        int cost = ElementalBGConfig.FUSION_COST_DIAMONDS.get();
        if (!data.trySpendDiamonds(cost)) {
            fail(player, msg("fusion.not_enough", cost, data.getDiamonds()));
            return false;
        }
        data.unlockElement(result.getId());
        data.unlockSpell(result.getId(), 0);
        playSound(player, ElementalBGRegistries.FUSION_COMPLETE.get(), 1.0F);
        player.displayClientMessage(msg("fusion.success", parentA.getDisplayName(), parentB.getDisplayName(),
                result.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    // ------------------------------------------------------------------ deck

    public static boolean setDeckSlot(ServerPlayer player, int slot, String spellKey) {
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        if (opt.isEmpty() || slot < 0 || slot >= ElementalProgression.DECK_SIZE) {
            return false;
        }
        ElementalProgression data = opt.get();
        if (spellKey == null || spellKey.isEmpty()) {
            data.setDeckSlot(slot, "");
            player.displayClientMessage(msg("deck.cleared", slot + 1), true);
            ElementalProgressionCapability.syncFull(player);
            return true;
        }
        SpellRef ref = SpellRef.parse(spellKey);
        if (ref == null) {
            fail(player, msg("spell.invalid"));
            return false;
        }
        if (!data.isSpellUnlocked(ref.element().getId(), ref.index())) {
            fail(player, msg("deck.locked"));
            return false;
        }
        data.setDeckSlot(slot, ref.key());
        player.displayClientMessage(msg("deck.set", slot + 1, ref.element().getDisplayName(), ref.index() + 1), true);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    // ------------------------------------------------------------------ admin / testing (used by /elm in phase 4)

    public static void unlockEverything(ServerPlayer player) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            for (Element element : ElementRegistry.all()) {
                data.unlockElement(element.getId());
                data.unlockAllSpells(element.getId());
            }
            data.setStarterGranted(true);
        });
        ElementalProgressionCapability.syncFull(player);
    }

    public static void setCombatMode(ServerPlayer player, boolean enabled) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            boolean was = data.isCombatMode();
            data.setCombatMode(enabled);
            // 0.22.0: power-up and element aura scene when combat mode turns on
            com.placeholder.modid.elementalbg.spell.CombatFlair.onCombatMode(player, data, was, enabled);
        });
    }

    /**
     * Mid-air jump while in combat mode. Movement itself is client-side (like vanilla jumping);
     * the server validates state, pays the mana and resets fall distance.
     */
    public static void doubleJump(ServerPlayer player) {
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        if (opt.isEmpty()) {
            return;
        }
        ElementalProgression data = opt.get();
        if (!data.isCombatMode() || data.isAirJumpUsed() || player.onGround() || player.isPassenger()
                || player.isFallFlying() || player.getAbilities().flying || player.isInWater() || player.isInLava()) {
            return;
        }
        // 0.10.0: the mana bar only goes down when a skill is used, so the double jump is free
        data.setAirJumpUsed(true);
        player.fallDistance = 0.0F;
        player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                player.getX(), player.getY(), player.getZ(), 6, 0.3D, 0.05D, 0.3D, 0.02D);
    }

    /** /elm reset: wipes the player's progression (and re-grants a starter when enabled). */
    public static void resetProgression(ServerPlayer player) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.resetAll();
            if (ElementalBGConfig.GRANT_STARTER_ON_FIRST_JOIN.get()) {
                grantRandomStarter(player, data);
            }
        });
        ElementalProgressionCapability.syncFull(player);
    }

    /** /elm element: grants one element with all 6 spells. */
    public static void grantElement(ServerPlayer player, Element element) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.unlockElement(element.getId());
            data.unlockAllSpells(element.getId());
            data.setStarterGranted(true);
        });
        ElementalProgressionCapability.syncFull(player);
    }

    // ------------------------------------------------------------------ helpers

    private static MutableComponent msg(String key, Object... args) {
        return Component.translatable("message." + ElementalBG.MODID + "." + key, args);
    }

    private static void fail(ServerPlayer player, MutableComponent message) {
        player.displayClientMessage(message.withStyle(ChatFormatting.RED), true);
    }

    private static void playSound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.9F, pitch);
    }
}
