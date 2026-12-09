package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 0.22.0: animation state of the combat HUD, counted in client ticks (independent of FPS, so Dynamic FPS does not
 * change the timings). Key presses, "ready again" flashes, out-of-mana shakes, the slow "mana just spent" trail,
 * the full-mana flash and the slide in / out when combat mode toggles. Only fixed-size arrays, nothing per player.
 */
@OnlyIn(Dist.CLIENT)
public final class HudFx {
    public static final int SLOTS = ElementalProgression.DECK_SIZE;
    public static final int PRESS_TICKS = 7;
    public static final int READY_TICKS = 12;
    public static final int NO_MANA_TICKS = 10;
    public static final int ENTER_TICKS = 5;
    public static final int FULL_FLASH_TICKS = 12;
    private static final int LOST_DELAY = 10;

    static int ticks;
    static final int[] press = new int[SLOTS];
    static final int[] ready = new int[SLOTS];
    static final int[] noMana = new int[SLOTS];
    private static final int[] prevRemaining = new int[SLOTS];
    private static final String[] prevSpell = new String[SLOTS];
    /** Tick of the last combat mode change and the mode after it. */
    static int toggleTick = -100;
    /** 0.26.0: Domain slot (key 7) press and ready flash. */
    static int domainPress = -100;
    static int domainReady = -100;
    private static int prevDomainRemaining;
    static boolean shown;
    /** Mana value drawn as the pale "just spent" trail; it waits a moment, then slides down to the real value. */
    static float lagMana = -1.0F;
    private static int lagHoldUntil;
    private static float prevMana = -1.0F;
    static int fullFlash = -100;
    /** Mana cost marker after a failed cast (fraction of the bar) and when it was set. */
    static float needFrac;
    static int needTick = -100;

    private HudFx() {
    }

    public static void tick() {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        boolean combat = data.isCombatMode() && !player.isSpectator();
        if (combat != shown) {
            shown = combat;
            toggleTick = ticks;
        }
        long now = mc.level.getGameTime();
        boolean chime = ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_READY_SOUND, true);
        for (int i = 0; i < SLOTS; i++) {
            String key = data.getDeckSlot(i);
            Spell spell = SpellRegistry.get(key);
            int remaining = spell == null ? 0 : data.getCooldownRemaining(spell.getId(), now);
            if (key != null && key.equals(prevSpell[i]) && prevRemaining[i] > 0 && remaining == 0 && combat) {
                ready[i] = ticks;
                if (chime && spell.getCooldownTicks() >= 100) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME,
                            1.6F + 0.1F * i, 0.45F));
                }
            }
            prevRemaining[i] = remaining;
            prevSpell[i] = key;
        }
        int dRemaining = data.getCooldownRemaining(com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_KEY, now);
        if (prevDomainRemaining > 0 && dRemaining == 0 && combat) {
            domainReady = ticks;
            if (chime) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.55F));
            }
        }
        prevDomainRemaining = dRemaining;
        float mana = data.getMana();
        float max = Math.max(1.0F, data.getMaxMana());
        if (lagMana < 0.0F || mana > lagMana) {
            lagMana = mana;
        } else if (mana < prevMana - 0.01F) {
            lagHoldUntil = ticks + LOST_DELAY;
        } else if (ticks >= lagHoldUntil) {
            lagMana = Math.max(mana, lagMana - max * 0.03F);
        }
        if (prevMana >= 0.0F && prevMana < max - 0.01F && mana >= max - 0.01F) {
            fullFlash = ticks;
        }
        prevMana = mana;
    }

    /** Key 1-6 pressed in combat mode. {@code affordable} false shakes the slot and marks the cost on the bar. */
    public static void onPress(int slot, Spell spell, boolean affordable, float mana, float maxMana) {
        if (slot < 0 || slot >= SLOTS) {
            return;
        }
        if (affordable) {
            press[slot] = ticks;
        } else {
            noMana[slot] = ticks;
            needTick = ticks;
            needFrac = spell == null ? 0.0F : Math.min(1.0F, spell.getManaCost() / Math.max(1.0F, maxMana));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(),
                    0.6F, 0.4F));
        }
    }

    /** 0.26.0: key 7 pressed with a Domain available. */
    public static void onDomainPress() {
        domainPress = ticks;
    }

    /** 0 (just happened) to 1 (over), or 1 when it never happened. */
    static float progress(int start, int length, float partial) {
        float t = (ticks - start + partial) / length;
        return t < 0.0F ? 1.0F : Math.min(1.0F, t);
    }

    /** Visibility of the HUD (slides in after combat mode turns on, out after it turns off). */
    static float visibility(float partial) {
        float t = progress(toggleTick, ENTER_TICKS, partial);
        float eased = 1.0F - (1.0F - t) * (1.0F - t);
        return shown ? eased : 1.0F - eased;
    }

    public static void reset() {
        ticks = 0;
        toggleTick = -100;
        shown = false;
        lagMana = -1.0F;
        prevMana = -1.0F;
        fullFlash = -100;
        needTick = -100;
        domainPress = -100;
        domainReady = -100;
        prevDomainRemaining = 0;
        for (int i = 0; i < SLOTS; i++) {
            press[i] = -100;
            ready[i] = -100;
            noMana[i] = -100;
            prevRemaining[i] = 0;
            prevSpell[i] = null;
        }
    }

    static {
        reset();
    }
}
