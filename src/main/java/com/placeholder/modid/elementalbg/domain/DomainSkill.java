package com.placeholder.modid.elementalbg.domain;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.integration.ElementalBGHooks;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellCooldownPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.CombatFlair;
import com.placeholder.modid.elementalbg.spell.ElmGameRules;
import com.placeholder.modid.elementalbg.spell.Mastery;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.trial.AwakeningTrial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 0.26.0: the Domain, 7th skill (key 7 in combat mode). Opens with any element at awakening tier 3 (Transcend). The
 * element is the one picked in the K menu, else the deck's lead element when it is transcended, else the first
 * transcended element of the deck, else any transcended element.
 * <p>
 * Pressing 7 pays mana, starts the shared cooldown and spawns a {@link DomainEntity} that forms over 1.5 s; the entity
 * runs everything else (trap, sure hits, floor, collapse). The Domain's {@link Spell} object is built per element but
 * never registered: it only feeds damage scaling, statuses and FX colours through the normal spell helpers.
 */
public final class DomainSkill {
    /** Cooldown key in the capability (one Domain at a time, whatever the element). */
    public static final String COOLDOWN_KEY = "elm:domain";
    public static final int SLOT = 6;
    public static final int COOLDOWN_TICKS = 4800;
    public static final float MANA = 80.0F;
    public static final float RADIUS = 12.0F;
    public static final int DURATION = 300;
    /** Caster's spell damage inside their own Domain. */
    public static final float CASTER_BONUS = 1.2F;
    /** persistentData: game tick the caster was last seen inside their own Domain. */
    static final String INSIDE = "elm_domain_in";

    private static final Map<String, Spell> SPELLS = new HashMap<>();

    private DomainSkill() {
    }

    /** The element key 7 would open, or null when no element is transcended. */
    @Nullable
    public static Element element(Player player, ElementalProgression data) {
        String chosen = data.getDomainElement();
        if (!chosen.isEmpty() && data.hasElement(chosen) && data.getAwakenTier(chosen) >= ElementalProgression.AWAKEN_MAX) {
            return ElementRegistry.get(chosen);
        }
        Spell lead = CombatFlair.deckLead(data);
        if (lead != null && data.getAwakenTier(lead.getElement().getId()) >= ElementalProgression.AWAKEN_MAX) {
            return lead.getElement();
        }
        for (String id : data.getDeck()) {
            Spell s = id == null || id.isEmpty() ? null : SpellRegistry.get(id);
            if (s != null && data.getAwakenTier(s.getElement().getId()) >= ElementalProgression.AWAKEN_MAX) {
                return s.getElement();
            }
        }
        for (Element e : ElementRegistry.all()) {
            if (data.hasElement(e.getId()) && data.getAwakenTier(e.getId()) >= ElementalProgression.AWAKEN_MAX) {
                return e;
            }
        }
        return null;
    }

    /** The (unregistered) spell describing this element's Domain. */
    public static synchronized Spell spell(Element element) {
        return SPELLS.computeIfAbsent(element.getId(), id -> Spell.builder(element, SLOT, "domain",
                        SpellArchetype.ULTIMATE_CATASTROPHE)
                .damage(3.0F).radius(RADIUS).duration(DURATION).cooldown(COOLDOWN_TICKS).mana(MANA)
                .knockback(0.0F).statusTicks(60).build());
    }

    /** Key 7 on the server. */
    public static void tryCast(ServerPlayer player) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        if (!data.isCombatMode()) {
            fail(player, msg("cast.not_combat"));
            return;
        }
        Element element = element(player, data);
        if (element == null) {
            fail(player, msg("domain.locked"));
            return;
        }
        if (data.isCharging() || AwakeningTrial.active(player) != null) {
            fail(player, msg("domain.busy"));
            return;
        }
        if (DomainEntity.ownedBy(player) != null) {
            fail(player, msg("domain.already"));
            return;
        }
        long now = player.level().getGameTime();
        boolean noCooldown = ElmGameRules.noCooldown(player);
        if (!noCooldown && data.isOnCooldown(COOLDOWN_KEY, now)) {
            float s = data.getCooldownRemaining(COOLDOWN_KEY, now) / 20.0F;
            fail(player, msg("cast.cooldown", String.format(Locale.ROOT, "%.1f", s)));
            return;
        }
        Spell spell = spell(element);
        float cost = Mastery.manaCost(data, spell);
        boolean creative = player.getAbilities().instabuild;
        if (!creative && data.getMana() < cost) {
            fail(player, msg("cast.no_mana", Math.round(cost), Math.round(data.getMana())));
            return;
        }
        // the Domain is not a deck spell (index 6 is never "unlocked"), so only the status checks of canCastSpell apply
        if (!player.isAlive() || player.isSpectator() || player.hasEffect(ElementalBGRegistries.STUNNED.get())
                || player.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())
                || player.hasEffect(ElementalBGRegistries.BUBBLED.get())
                || !ElementalBGHooks.get().consumeMana(player, cost)) {
            fail(player, msg("cast.blocked"));
            return;
        }
        if (!noCooldown) {
            int cd = Mastery.cooldown(data, spell);
            data.setCooldown(COOLDOWN_KEY, now, cd);
            ElementalBGNetwork.sendToPlayer(player, new SpellCooldownPacket(COOLDOWN_KEY, cd));
        }
        ElementalProgressionCapability.syncStats(player, data);
        open(player, element);
    }

    /** Spawns the Domain (no cost / checks; also used by the test command). */
    public static void open(ServerPlayer player, Element element) {
        DomainEntity old = DomainEntity.ownedBy(player);
        if (old != null) {
            old.collapse(false);
        }
        DomainEntity d = ElementalBGRegistries.DOMAIN.get().create(player.serverLevel());
        if (d == null) {
            return;
        }
        d.moveTo(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
        d.setup(player, element, strength(player, element));
        player.serverLevel().addFreshEntity(d);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DomainEntity.FORM, 2, false, false));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4F, 0.6F);
        player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".domain.open",
                name(element)).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
    }

    /** K menu "Use as Domain": the element must be owned and transcended. */
    public static boolean choose(ServerPlayer player, String elementId) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        Element element = ElementRegistry.get(elementId);
        if (data == null || element == null || !data.hasElement(elementId)
                || data.getAwakenTier(elementId) < ElementalProgression.AWAKEN_MAX) {
            if (data != null) {
                fail(player, msg("domain.locked"));
            }
            return false;
        }
        data.setDomainElement(elementId);
        ElementalProgressionCapability.syncFull(player);
        player.displayClientMessage(msg("domain.picked", name(element)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    /** Clash strength: mastery level + 10 per awakening tier + 8 per rarity step. */
    static int strength(ServerPlayer player, Element element) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        int m = data == null ? 0 : data.getMasteryLevel(element.getId()) + data.getAwakenTier(element.getId()) * 10;
        return m + element.getTier().ordinal() * 8;
    }

    /** Domain name, e.g. "Thunderhead Court". */
    public static MutableComponent name(Element element) {
        return Component.translatable(key(element));
    }

    /** What the Domain does inside (one line). */
    public static MutableComponent desc(Element element) {
        return Component.translatable(key(element) + ".desc");
    }

    private static String key(Element element) {
        return "domain." + ElementalBG.MODID + "."
                + com.placeholder.modid.elementalbg.spell.ElementNature.of(element.getId()).name().toLowerCase(Locale.ROOT);
    }

    /** Spell damage multiplier of a caster standing in their own Domain. */
    public static float casterBonus(ServerPlayer caster) {
        return caster.level().getGameTime() - caster.getPersistentData().getLong(INSIDE) <= 2 ? CASTER_BONUS : 1.0F;
    }

    /** The caster does not burn their feet on their own fire floor. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && casterBonus(p) > 1.0F
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR)) {
            event.setCanceled(true);
        }
    }

    private static MutableComponent msg(String key, Object... args) {
        return Component.translatable("message." + ElementalBG.MODID + "." + key, args);
    }

    private static void fail(ServerPlayer player, MutableComponent message) {
        player.displayClientMessage(message.withStyle(ChatFormatting.RED), true);
    }

}
