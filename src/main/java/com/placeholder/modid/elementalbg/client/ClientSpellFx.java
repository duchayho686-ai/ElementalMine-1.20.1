package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.client.fx.ElementSounds;
import com.placeholder.modid.elementalbg.spell.ElementNature;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * Sound + a small capped vanilla particle accent for each {@link SpellFxPacket}. The real visuals
 * (charge / release / hit) are drawn by {@code client.fx.VfxManager} from the same packet.
 * <ul>
 *     <li>Unit circle is precomputed (no sin/cos per effect).</li>
 *     <li>At most {@value #MAX_PARTICLES_PER_EFFECT} particles per effect and
 *     {@value #MAX_PARTICLES_PER_TICK} per client tick across all effects.</li>
 *     <li>Nothing is spawned farther than 48 blocks from the camera player.</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public final class ClientSpellFx {
    private static final int RING_POINTS = 24;
    private static final float[] RING_COS = new float[RING_POINTS];
    private static final float[] RING_SIN = new float[RING_POINTS];
    private static final int MAX_PARTICLES_PER_EFFECT = 12;
    private static final int MAX_PARTICLES_PER_TICK = 40;
    private static final double MAX_DISTANCE_SQR = 48.0D * 48.0D;

    private static int budget = MAX_PARTICLES_PER_TICK;

    static {
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = (Math.PI * 2.0D * i) / RING_POINTS;
            RING_COS[i] = (float) Math.cos(angle);
            RING_SIN[i] = (float) Math.sin(angle);
        }
    }

    private ClientSpellFx() {
    }

    static void onClientTick() {
        budget = MAX_PARTICLES_PER_TICK;
    }

    static void clear() {
        budget = MAX_PARTICLES_PER_TICK;
    }

    public static void play(SpellFxPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            return;
        }
        Element element = ElementRegistry.byIndex(msg.elementIndex());
        if (element == null) {
            return;
        }
        Spell spell = SpellRegistry.get(element, msg.spellIndex());
        boolean ultimate = spell != null && spell.getArchetype().requiresCharge();
        if (msg.fxType() == SpellFxPacket.FX_CHARGE && !ultimate) {
            // short wind-up: a soft cue only, the cast sound follows a few ticks later
            if (player.distanceToSqr(msg.x(), msg.y(), msg.z()) <= MAX_DISTANCE_SQR) {
                level.playLocalSound(msg.x(), msg.y(), msg.z(), ElementalBGRegistries.SPELL_CAST.get(), SoundSource.PLAYERS,
                        0.3F, 1.6F + level.random.nextFloat() * 0.2F, false);
            }
            return;
        }
        if (player.distanceToSqr(msg.x(), msg.y(), msg.z()) > MAX_DISTANCE_SQR) {
            return;
        }

        playSound(level, msg, element);
        if (msg.fxType() >= SpellFxPacket.FX_AURA_SCENE) {
            // 0.22.0 flair packets draw their own effect (VfxManager): no generic dust ring
            return;
        }

        int count = Math.min(MAX_PARTICLES_PER_EFFECT, budget);
        if (count <= 0) {
            return;
        }
        budget -= count;

        float radius;
        float scale;
        switch (msg.fxType()) {
            case SpellFxPacket.FX_IMPACT -> {
                radius = 1.2F;
                scale = 1.4F;
            }
            case SpellFxPacket.FX_CHARGE -> {
                radius = 2.5F;
                scale = 1.8F;
            }
            case SpellFxPacket.FX_ULTIMATE_RELEASE -> {
                radius = 3.5F;
                scale = 2.2F;
            }
            default -> {
                radius = 0.6F;
                scale = 1.0F;
            }
        }

        Vector3f c1 = new Vector3f(element.primaryRed(), element.primaryGreen(), element.primaryBlue());
        Vector3f c2 = new Vector3f(element.secondaryRed(), element.secondaryGreen(), element.secondaryBlue());
        if ("gravity".equals(element.getId())) {
            // 0.27.0: gravity VFX palette (violet + magenta rim); the near-black secondary showed as dark squares
            c1 = rgb(com.placeholder.modid.elementalbg.client.vfx.GravityForms.PRIMARY);
            c2 = rgb(com.placeholder.modid.elementalbg.client.vfx.GravityForms.RIM);
        }
        DustParticleOptions primary = new DustParticleOptions(c1, Mth.clamp(scale, 0.1F, 4.0F));
        DustParticleOptions secondary = new DustParticleOptions(c2, Mth.clamp(scale * 0.7F, 0.1F, 4.0F));

        int step = Math.max(1, RING_POINTS / count);
        int spawned = 0;
        for (int i = 0; i < RING_POINTS && spawned < count; i += step, spawned++) {
            double px = msg.x() + RING_COS[i] * radius;
            double pz = msg.z() + RING_SIN[i] * radius;
            double vx = RING_COS[i] * 0.05D;
            double vz = RING_SIN[i] * 0.05D;
            if ((spawned & 3) == 3) {
                level.addParticle(ElementalBGRegistries.ELEMENT_SPARK.get(), px, msg.y() + 0.1D, pz, vx, 0.04D, vz);
            } else {
                level.addParticle((spawned & 1) == 0 ? primary : secondary, px, msg.y() + 0.1D, pz, vx, 0.02D, vz);
            }
        }
    }

    private static Vector3f rgb(int c) {
        return new Vector3f(((c >> 16) & 0xFF) / 255.0F, ((c >> 8) & 0xFF) / 255.0F, (c & 0xFF) / 255.0F);
    }

    /**
     * 0.22.0: the shared spell sound is layered with the element's own sound set ({@link ElementSounds}): cast,
     * impact, slash and power-up cues per element nature.
     */
    private static void playSound(ClientLevel level, SpellFxPacket msg, Element element) {
        ElementNature nature = ElementNature.of(element.getId());
        float pitch = 0.9F + level.random.nextFloat() * 0.2F;
        double x = msg.x();
        double y = msg.y();
        double z = msg.z();
        switch (msg.fxType()) {
            case SpellFxPacket.FX_CAST -> {
                level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_CAST.get(), SoundSource.PLAYERS, 0.45F, pitch, false);
                ElementSounds.play(level, nature, ElementSounds.Cue.CAST, x, y, z, 0.85F);
            }
            case SpellFxPacket.FX_IMPACT, SpellFxPacket.FX_STRIKE -> {
                level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_IMPACT.get(), SoundSource.PLAYERS, 0.5F, pitch, false);
                ElementSounds.play(level, nature, ElementSounds.Cue.IMPACT, x, y, z, 0.9F);
            }
            case SpellFxPacket.FX_CHARGE -> {
                level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_ULTIMATE.get(), SoundSource.PLAYERS, 0.7F, pitch, false);
                ElementSounds.play(level, nature, ElementSounds.Cue.POWER, x, y, z, 0.7F);
            }
            case SpellFxPacket.FX_ULTIMATE_RELEASE -> {
                level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_ULTIMATE.get(), SoundSource.PLAYERS, 0.8F, pitch, false);
                ElementSounds.play(level, nature, ElementSounds.Cue.IMPACT, x, y, z, 1.3F);
            }
            case SpellFxPacket.FX_AURA_SCENE -> {
                level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_ULTIMATE.get(), SoundSource.PLAYERS, 0.45F, 1.2F, false);
                ElementSounds.play(level, nature, ElementSounds.Cue.POWER, x, y, z, 1.0F);
            }
            case SpellFxPacket.FX_SLASH -> ElementSounds.play(level, nature, ElementSounds.Cue.SLASH, x, y, z, 0.8F);
            case SpellFxPacket.FX_GRASS_FIRE -> {
                level.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 0.7F, false);
                level.playLocalSound(x, y, z, net.minecraft.sounds.SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.8F, false);
            }
            default -> level.playLocalSound(x, y, z, ElementalBGRegistries.SPELL_CAST.get(), SoundSource.PLAYERS, 0.8F, pitch,
                    false);
        }
    }
}
