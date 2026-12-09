package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * 0.22.0: combat-mode flair sent from the server, one packet per event: the power-up and element aura scene when
 * combat mode turns on, and an element-styled slash on melee attacks while it is on. Both use the deck's main
 * element (the element with most spells in the deck; a tie goes to the one in the higher slot).
 */
public final class CombatFlair {
    private static final String KEY_AURA = "elm_aura_t";
    private static final String KEY_SLASH_N = "elm_slash_n";
    private static final String KEY_SLASH_T = "elm_slash_t";
    private static final int AURA_COOLDOWN = 60;
    private static final int SLASH_MIN_GAP = 4;

    private CombatFlair() {
    }

    /** The spell that stands for the deck's main element (its highest deck slot), or null for an empty deck. */
    @Nullable
    public static Spell deckLead(ElementalProgression data) {
        String[] deck = data.getDeck();
        Spell[] spells = new Spell[deck.length];
        for (int i = 0; i < deck.length; i++) {
            spells[i] = deck[i] == null || deck[i].isEmpty() ? null : SpellRegistry.get(deck[i]);
        }
        Spell best = null;
        int bestCount = 0;
        for (int i = deck.length - 1; i >= 0; i--) {
            if (spells[i] == null) {
                continue;
            }
            int c = 0;
            for (Spell s : spells) {
                if (s != null && s.getElement() == spells[i].getElement()) {
                    c++;
                }
            }
            if (c > bestCount) {
                best = spells[i];
                bestCount = c;
            }
        }
        return best;
    }

    /** Called when the server turns combat mode on or off for a player. */
    public static void onCombatMode(ServerPlayer player, ElementalProgression data, boolean wasOn, boolean on) {
        if (!on || wasOn || player.isSpectator()) {
            return;
        }
        long now = player.level().getGameTime();
        CompoundTag tag = player.getPersistentData();
        if (now < tag.getLong(KEY_AURA)) {
            return;
        }
        Spell lead = deckLead(data);
        if (lead == null) {
            return;
        }
        tag.putLong(KEY_AURA, now + AURA_COOLDOWN);
        SpellFx.send(player.serverLevel(), lead, SpellFxPacket.FX_AURA_SCENE, player.position(), player.getYRot(), 0.0F,
                player.getId(), 0);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity)) {
            return;
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            if (!data.isCombatMode()) {
                return;
            }
            long now = player.level().getGameTime();
            CompoundTag tag = player.getPersistentData();
            if (now < tag.getLong(KEY_SLASH_T)) {
                return;
            }
            Spell lead = deckLead(data);
            if (lead == null) {
                return;
            }
            tag.putLong(KEY_SLASH_T, now + SLASH_MIN_GAP);
            int n = (tag.getInt(KEY_SLASH_N) + 1) & 0xFF;
            tag.putInt(KEY_SLASH_N, n);
            Vec3 at = player.position().add(0.0D, player.getBbHeight() * 0.62D, 0.0D);
            SpellFx.send(player.serverLevel(), lead, SpellFxPacket.FX_SLASH, at, player.getYRot(), player.getXRot(),
                    player.getId(), n);
        });
    }
}
