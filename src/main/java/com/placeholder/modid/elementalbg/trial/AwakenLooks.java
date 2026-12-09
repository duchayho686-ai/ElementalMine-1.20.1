package com.placeholder.modid.elementalbg.trial;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.AwakenLookPacket;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.spell.CombatFlair;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 0.24.0: the look of an awakened fighter, decided on the server once a second. In combat mode the player shows the
 * awakening of the deck's main element when it is awakened, otherwise of the highest-tier awakened element in the
 * deck: tier 1 glowing eyes, tier 2 adds a trail, tier 3 adds a rising aura. The result is one int in the player's
 * persistent data ({@link #KEY}: element index * 4 + tier, -1 for none) and one small packet when it changes or when
 * another player starts seeing this one.
 */
public final class AwakenLooks {
    public static final String KEY = "elm_look";

    private AwakenLooks() {
    }

    /** element network index * 4 + tier, or -1. */
    public static int compute(ServerPlayer player) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null || !data.isCombatMode() || player.isSpectator()) {
            return -1;
        }
        Spell lead = CombatFlair.deckLead(data);
        if (lead != null && data.getAwakenTier(lead.getElement().getId()) > 0) {
            return pack(lead.getElement(), data.getAwakenTier(lead.getElement().getId()));
        }
        Element best = null;
        int bestTier = 0;
        for (String id : data.getDeck()) {
            Spell s = id == null || id.isEmpty() ? null : SpellRegistry.get(id);
            if (s != null && data.getAwakenTier(s.getElement().getId()) > bestTier) {
                best = s.getElement();
                bestTier = data.getAwakenTier(best.getId());
            }
        }
        return best == null ? -1 : pack(best, bestTier);
    }

    private static int pack(Element e, int tier) {
        return e.getNetworkIndex() * 4 + tier;
    }

    public static void refresh(ServerPlayer player) {
        int look = compute(player);
        var tag = player.getPersistentData();
        int old = tag.contains(KEY) ? tag.getInt(KEY) : -1;
        if (old != look) {
            tag.putInt(KEY, look);
            ElementalBGNetwork.sendToTrackingAndSelf(player, new AwakenLookPacket(player.getId(), look));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 7) {
            refresh(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            var tag = seen.getPersistentData();
            int look = tag.contains(KEY) ? tag.getInt(KEY) : -1;
            if (look >= 0) {
                ElementalBGNetwork.sendToPlayer(viewer, new AwakenLookPacket(seen.getId(), look));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        event.getEntity().getPersistentData().remove(KEY); // resend after a relog
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        event.getEntity().getPersistentData().remove(KEY);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        event.getEntity().getPersistentData().remove(KEY);
    }
}
