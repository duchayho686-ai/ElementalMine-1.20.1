package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.integration.ElementalBGHooks;
import com.placeholder.modid.elementalbg.integration.IElementalBGHooks;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellCooldownPacket;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.archetype.SpellArchetypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Locale;
import java.util.Optional;

/**
 * Server-side cast pipeline: validate, pay, start cooldown, (charge), execute the archetype.
 */
public final class SpellCaster {

    private SpellCaster() {
    }

    /** Entry point of {@code CastSpellPacket}: cast the spell sitting in deck slot 0..4. */
    public static void tryCastSlot(ServerPlayer player, int slot) {
        if (slot == com.placeholder.modid.elementalbg.domain.DomainSkill.SLOT) {
            // 0.26.0: key 7 opens the Domain
            com.placeholder.modid.elementalbg.domain.DomainSkill.tryCast(player);
            return;
        }
        if (slot < 0 || slot >= ElementalProgression.DECK_SIZE) {
            return;
        }
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        if (opt.isEmpty()) {
            return;
        }
        ElementalProgression data = opt.get();
        if (!data.isCombatMode()) {
            fail(player, msg("cast.not_combat"));
            return;
        }
        String key = data.getDeckSlot(slot);
        if (key.isEmpty()) {
            fail(player, msg("cast.empty_slot", slot + 1));
            return;
        }
        Spell spell = SpellRegistry.get(key);
        if (spell == null) {
            fail(player, msg("cast.unknown"));
            return;
        }
        tryCast(player, data, spell);
    }

    public static boolean tryCast(ServerPlayer player, ElementalProgression data, Spell spell) {
        long gameTime = player.level().getGameTime();
        boolean channel = MobilityChannel.channels(spell);
        if (channel && data.isChanneling()) {
            // already moving: the held key repeating or a second movement skill
            return false;
        }
        if (data.isCharging()) {
            // a short wind-up is silently ignored (the player just pressed twice); an ultimate says why
            Spell charging = SpellRegistry.get(data.getChargingSpell());
            if (charging != null && charging.getArchetype().requiresCharge()) {
                fail(player, msg("cast.charging"));
            }
            return false;
        }
        boolean noCooldown = ElmGameRules.noCooldown(player);
        if (!noCooldown && data.isOnCooldown(spell.getId(), gameTime)) {
            float seconds = data.getCooldownRemaining(spell.getId(), gameTime) / 20.0F;
            fail(player, msg("cast.cooldown", String.format(Locale.ROOT, "%.1f", seconds)));
            return false;
        }
        IElementalBGHooks hooks = ElementalBGHooks.get();
        boolean creative = player.getAbilities().instabuild;
        float cost = Mastery.manaCost(data, spell);
        if (!creative && data.getMana() < cost) {
            fail(player, msg("cast.no_mana", Math.round(cost), Math.round(data.getMana())));
            return false;
        }
        if (!hooks.canCastSpell(player, spell)) {
            fail(player, msg("cast.blocked"));
            return false;
        }
        if (!hooks.consumeMana(player, cost)) {
            fail(player, msg("cast.no_mana", Math.round(cost), Math.round(data.getMana())));
            return false;
        }

        if (channel) {
            // 0.14.0: held movement: the cooldown starts when the key is let go (MobilityChannel.stop)
            data.setChannelReleaseRequested(false);
        } else if (!noCooldown) {
            int cd = Mastery.cooldown(data, spell);
            data.setCooldown(spell.getId(), gameTime, cd);
            ElementalBGNetwork.sendToPlayer(player, new SpellCooldownPacket(spell.getId(), cd));
        }
        ElementalProgressionCapability.syncStats(player, data);

        int windup = windupTicks(spell);
        if (windup > 0) {
            data.startCharge(spell.getId(), gameTime + windup);
            if (spell.getArchetype().requiresCharge()) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, windup, 3, false, false));
            }
            // one packet: the client plays the whole "gather power" stage glued to the caster
            SpellFx.send(player.serverLevel(), spell, SpellFxPacket.FX_CHARGE, player.position(),
                    player.getYRot(), player.getXRot(), player.getId(), windup);
            return true;
        }
        execute(player, spell);
        return true;
    }

    /**
     * Test / demo cast: no cost and no cooldown, but the normal wind-up so all three VFX stages
     * (charge, release, hit) play exactly like a real cast.
     */
    public static void castFree(ServerPlayer player, ElementalProgression data, Spell spell) {
        data.clearCharge();
        if (data.isChanneling()) {
            return;
        }
        // a test cast of a held movement skill behaves like a quick tap
        data.setChannelReleaseRequested(MobilityChannel.channels(spell));
        int windup = windupTicks(spell);
        if (windup <= 0) {
            execute(player, spell);
            return;
        }
        data.startCharge(spell.getId(), player.level().getGameTime() + windup);
        SpellFx.send(player.serverLevel(), spell, SpellFxPacket.FX_CHARGE, player.position(),
                player.getYRot(), player.getXRot(), player.getId(), windup);
    }

    /**
     * Charge time before the spell fires: the spell's own charge (ultimates) or a short wind-up
     * per archetype so every spell has a visible "gather power" stage.
     */
    public static int windupTicks(Spell spell) {
        if (spell.getChargeTicks() > 0) {
            return spell.getChargeTicks();
        }
        int base = switch (spell.getArchetype()) {
            case PROJECTILE_BARRAGE -> 6;
            case BEAM_RAY -> 7;
            case AOE_ZONE -> 8;
            case MOBILITY_DASH -> 3;
            case SHIELD_COUNTER -> 5;
            case ULTIMATE_CATASTROPHE -> 10;
        };
        return (int) Math.round(base * ElementalBGConfig.CAST_WINDUP_SCALE.get());
    }

    /** Called every player tick while charging: releases or interrupts the wind-up / ultimate charge. */
    public static void tickCharge(ServerPlayer player, ElementalProgression data, long gameTime) {
        if (!data.isCharging()) {
            return;
        }
        Spell spell = SpellRegistry.get(data.getChargingSpell());
        if (spell == null) {
            data.clearCharge();
            return;
        }
        if (!player.isAlive() || player.isSpectator()
                || player.hasEffect(ElementalBGRegistries.STUNNED.get())
                || player.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())) {
            data.clearCharge();
            if (spell.getArchetype().requiresCharge()) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            fail(player, msg("cast.interrupted"));
            return;
        }
        if (gameTime >= data.getChargeEndTick()) {
            data.clearCharge();
            execute(player, spell);
        }
    }

    /** Runs the archetype without any cost / cooldown checks (also used by tests and commands). */
    public static void execute(ServerPlayer player, Spell spell) {
        SpellContext ctx = SpellContext.of(player, spell);
        ElementReactions.onCast(player, spell);
        SpellArchetypes.get(spell.getArchetype()).execute(ctx);
        // 0.20.0: every spell also calls its summon (attack / control / support / avatar)
        Summons.onCast(player, spell);
        if (!spell.getArchetype().requiresCharge()) {
            SpellFx.send(ctx, SpellFxPacket.FX_CAST, ctx.eye().add(ctx.look().scale(0.8D)).add(0.0D, -0.3D, 0.0D));
        }
    }

    private static MutableComponent msg(String key, Object... args) {
        return Component.translatable("message." + ElementalBG.MODID + "." + key, args);
    }

    private static void fail(ServerPlayer player, MutableComponent message) {
        player.displayClientMessage(message.withStyle(ChatFormatting.RED), true);
    }
}
