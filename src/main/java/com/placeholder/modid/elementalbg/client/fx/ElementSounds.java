package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.EnumMap;
import java.util.function.Supplier;

/**
 * 0.22.0: each element nature has its own sound set for casting, hitting, the combat slash and the combat mode
 * power-up. Every cue is two layered vanilla sounds with tuned pitch and volume (no extra download), played
 * locally by the client that draws the matching effect.
 */
@OnlyIn(Dist.CLIENT)
public final class ElementSounds {
    public enum Cue { CAST, IMPACT, SLASH, POWER }

    private record Layer(Supplier<SoundEvent> sound, float pitch, float volume) {
    }

    private record Set(Layer[] cast, Layer[] impact, Layer[] slash, Layer[] power) {
        Layer[] get(Cue cue) {
            return switch (cue) {
                case CAST -> cast;
                case IMPACT -> impact;
                case SLASH -> slash;
                case POWER -> power;
            };
        }
    }

    private static final EnumMap<ElementNature, Set> SETS = new EnumMap<>(ElementNature.class);

    private static Layer l(Supplier<SoundEvent> s, float pitch, float volume) {
        return new Layer(s, pitch, volume);
    }

    private static Layer[] of(Layer... layers) {
        return layers;
    }

    private static final Supplier<SoundEvent> SWEEP = () -> SoundEvents.PLAYER_ATTACK_SWEEP;

    static {
        SETS.put(ElementNature.BLAZE, new Set(
                of(l(() -> SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F), l(() -> SoundEvents.BLAZE_SHOOT, 1.2F, 0.35F)),
                of(l(() -> SoundEvents.GENERIC_EXPLODE, 1.4F, 0.4F), l(() -> SoundEvents.FIRE_AMBIENT, 1.0F, 0.9F)),
                of(l(SWEEP, 0.9F, 0.7F), l(() -> SoundEvents.FIRECHARGE_USE, 1.5F, 0.4F)),
                of(l(() -> SoundEvents.BLAZE_SHOOT, 0.7F, 0.6F), l(() -> SoundEvents.FIRE_AMBIENT, 0.8F, 1.0F))));
        SETS.put(ElementNature.MAGMA, new Set(
                of(l(() -> SoundEvents.BUCKET_EMPTY_LAVA, 0.9F, 0.7F), l(() -> SoundEvents.LAVA_POP, 0.8F, 0.6F)),
                of(l(() -> SoundEvents.LAVA_EXTINGUISH, 0.8F, 0.5F), l(() -> SoundEvents.GENERIC_EXPLODE, 0.8F, 0.35F)),
                of(l(SWEEP, 0.75F, 0.7F), l(() -> SoundEvents.LAVA_POP, 1.2F, 0.7F)),
                of(l(() -> SoundEvents.LAVA_AMBIENT, 0.8F, 1.0F), l(() -> SoundEvents.BUCKET_EMPTY_LAVA, 0.6F, 0.7F))));
        SETS.put(ElementNature.TIDE, new Set(
                of(l(() -> SoundEvents.BUCKET_EMPTY, 1.2F, 0.6F), l(() -> SoundEvents.GENERIC_SPLASH, 1.3F, 0.35F)),
                of(l(() -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.5F), l(() -> SoundEvents.GENERIC_SPLASH, 0.8F, 0.4F)),
                of(l(SWEEP, 1.25F, 0.7F), l(() -> SoundEvents.GENERIC_SPLASH, 1.5F, 0.35F)),
                of(l(() -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.7F, 0.6F), l(() -> SoundEvents.CONDUIT_ACTIVATE, 1.4F, 0.5F))));
        SETS.put(ElementNature.VERDANT, new Set(
                of(l(() -> SoundEvents.AZALEA_LEAVES_BREAK, 1.0F, 0.9F), l(() -> SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.3F, 0.5F)),
                of(l(() -> SoundEvents.ROOTED_DIRT_BREAK, 0.9F, 0.8F), l(() -> SoundEvents.AZALEA_BREAK, 1.0F, 0.7F)),
                of(l(SWEEP, 1.1F, 0.7F), l(() -> SoundEvents.GRASS_BREAK, 1.3F, 0.8F)),
                of(l(() -> SoundEvents.FLOWERING_AZALEA_PLACE, 0.8F, 1.0F), l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F, 0.5F))));
        SETS.put(ElementNature.GALE, new Set(
                of(l(() -> SoundEvents.PHANTOM_FLAP, 1.4F, 0.8F), l(() -> SoundEvents.ENDER_DRAGON_FLAP, 1.6F, 0.25F)),
                of(l(() -> SoundEvents.PHANTOM_SWOOP, 1.4F, 0.5F), l(() -> SoundEvents.PHANTOM_FLAP, 0.8F, 0.6F)),
                of(l(SWEEP, 1.5F, 0.8F), l(() -> SoundEvents.PHANTOM_FLAP, 1.8F, 0.5F)),
                of(l(() -> SoundEvents.ENDER_DRAGON_FLAP, 0.9F, 0.6F), l(() -> SoundEvents.PHANTOM_SWOOP, 0.8F, 0.5F))));
        SETS.put(ElementNature.THUNDER, new Set(
                of(l(() -> SoundEvents.LIGHTNING_BOLT_IMPACT, 1.7F, 0.45F), l(() -> SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.3F)),
                of(l(() -> SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F, 0.6F), l(() -> SoundEvents.LIGHTNING_BOLT_THUNDER, 1.8F, 0.15F)),
                of(l(SWEEP, 1.3F, 0.7F), l(() -> SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 0.35F)),
                of(l(() -> SoundEvents.LIGHTNING_BOLT_THUNDER, 1.3F, 0.3F), l(() -> SoundEvents.LIGHTNING_BOLT_IMPACT, 0.9F, 0.6F))));
        SETS.put(ElementNature.STONE, new Set(
                of(l(() -> SoundEvents.STONE_BREAK, 0.7F, 0.9F), l(() -> SoundEvents.DEEPSLATE_PLACE, 0.6F, 0.8F)),
                of(l(() -> SoundEvents.DEEPSLATE_BREAK, 0.6F, 0.9F), l(() -> SoundEvents.GENERIC_EXPLODE, 0.7F, 0.3F)),
                of(l(() -> SoundEvents.PLAYER_ATTACK_STRONG, 0.7F, 0.8F), l(() -> SoundEvents.STONE_HIT, 0.6F, 0.9F)),
                of(l(() -> SoundEvents.DEEPSLATE_BREAK, 0.5F, 1.0F), l(() -> SoundEvents.ANVIL_LAND, 0.5F, 0.25F))));
        SETS.put(ElementNature.FROST, new Set(
                of(l(() -> SoundEvents.POWDER_SNOW_PLACE, 1.2F, 0.9F), l(() -> SoundEvents.GLASS_BREAK, 1.7F, 0.3F)),
                of(l(() -> SoundEvents.GLASS_BREAK, 1.1F, 0.6F), l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.6F)),
                of(l(SWEEP, 1.3F, 0.7F), l(() -> SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5F, 0.6F)),
                of(l(() -> SoundEvents.POWDER_SNOW_BREAK, 0.7F, 1.0F), l(() -> SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 0.6F))));
        SETS.put(ElementNature.CRYSTAL, new Set(
                of(l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.8F), l(() -> SoundEvents.AMETHYST_CLUSTER_PLACE, 1.2F, 0.7F)),
                of(l(() -> SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.8F), l(() -> SoundEvents.GLASS_BREAK, 1.4F, 0.3F)),
                of(l(SWEEP, 1.4F, 0.7F), l(() -> SoundEvents.AMETHYST_BLOCK_HIT, 1.6F, 0.9F)),
                of(l(() -> SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.9F), l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 0.8F))));
        SETS.put(ElementNature.ECHO, new Set(
                of(l(() -> SoundEvents.NOTE_BLOCK_BELL.value(), 1.4F, 0.6F), l(() -> SoundEvents.NOTE_BLOCK_PLING.value(), 1.8F, 0.4F)),
                of(l(() -> SoundEvents.WARDEN_SONIC_BOOM, 1.7F, 0.25F), l(() -> SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F, 0.7F)),
                of(l(SWEEP, 1.2F, 0.7F), l(() -> SoundEvents.NOTE_BLOCK_PLING.value(), 1.3F, 0.5F)),
                of(l(() -> SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8F, 0.8F), l(() -> SoundEvents.WARDEN_SONIC_CHARGE, 1.6F, 0.3F))));
        SETS.put(ElementNature.RADIANT, new Set(
                of(l(() -> SoundEvents.BEACON_ACTIVATE, 1.8F, 0.35F), l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 1.9F, 0.5F)),
                of(l(() -> SoundEvents.BEACON_POWER_SELECT, 1.6F, 0.5F), l(() -> SoundEvents.AMETHYST_BLOCK_RESONATE, 1.8F, 0.5F)),
                of(l(SWEEP, 1.4F, 0.7F), l(() -> SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.6F)),
                of(l(() -> SoundEvents.BEACON_ACTIVATE, 1.2F, 0.6F), l(() -> SoundEvents.TOTEM_USE, 1.6F, 0.25F))));
        SETS.put(ElementNature.SHADOW, new Set(
                of(l(() -> SoundEvents.WITHER_SHOOT, 1.3F, 0.3F), l(() -> SoundEvents.SCULK_CATALYST_BLOOM, 0.8F, 0.9F)),
                of(l(() -> SoundEvents.ENDERMAN_TELEPORT, 0.6F, 0.5F), l(() -> SoundEvents.SCULK_BLOCK_BREAK, 0.6F, 0.8F)),
                of(l(SWEEP, 0.8F, 0.7F), l(() -> SoundEvents.WITHER_SHOOT, 1.7F, 0.2F)),
                of(l(() -> SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.3F, 0.25F), l(() -> SoundEvents.SCULK_CATALYST_BLOOM, 0.6F, 1.0F))));
        SETS.put(ElementNature.VOID, new Set(
                of(l(() -> SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F), l(() -> SoundEvents.END_PORTAL_FRAME_FILL, 0.8F, 0.7F)),
                of(l(() -> SoundEvents.ENDER_EYE_DEATH, 0.7F, 0.8F), l(() -> SoundEvents.CHORUS_FRUIT_TELEPORT, 0.6F, 0.5F)),
                of(l(SWEEP, 0.9F, 0.7F), l(() -> SoundEvents.CHORUS_FRUIT_TELEPORT, 1.4F, 0.4F)),
                of(l(() -> SoundEvents.END_PORTAL_SPAWN, 1.6F, 0.15F), l(() -> SoundEvents.END_PORTAL_FRAME_FILL, 0.6F, 0.9F))));
        SETS.put(ElementNature.CHRONO, new Set(
                of(l(() -> SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5F, 0.6F), l(() -> SoundEvents.NOTE_BLOCK_HAT.value(), 1.2F, 0.6F)),
                of(l(() -> SoundEvents.BELL_BLOCK, 1.3F, 0.4F), l(() -> SoundEvents.NOTE_BLOCK_HAT.value(), 0.8F, 0.7F)),
                of(l(SWEEP, 1.2F, 0.7F), l(() -> SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F, 0.6F)),
                of(l(() -> SoundEvents.BELL_RESONATE, 1.2F, 0.6F), l(() -> SoundEvents.BELL_BLOCK, 0.8F, 0.5F))));
        SETS.put(ElementNature.CORROSIVE, new Set(
                of(l(() -> SoundEvents.SLIME_SQUISH, 1.2F, 0.8F), l(() -> SoundEvents.BREWING_STAND_BREW, 1.4F, 0.5F)),
                of(l(() -> SoundEvents.SLIME_BLOCK_BREAK, 0.9F, 0.8F), l(() -> SoundEvents.FIRE_EXTINGUISH, 1.3F, 0.3F)),
                of(l(SWEEP, 1.0F, 0.7F), l(() -> SoundEvents.SLIME_SQUISH_SMALL, 1.3F, 0.8F)),
                of(l(() -> SoundEvents.BREWING_STAND_BREW, 0.8F, 0.9F), l(() -> SoundEvents.SLIME_JUMP, 0.6F, 0.7F))));
        SETS.put(ElementNature.SPIRIT, new Set(
                of(l(() -> SoundEvents.ALLAY_THROW, 1.2F, 0.6F), l(() -> SoundEvents.SOUL_ESCAPE, 1.2F, 0.8F)),
                of(l(() -> SoundEvents.SOUL_ESCAPE, 0.8F, 0.9F), l(() -> SoundEvents.ALLAY_HURT, 1.4F, 0.2F)),
                of(l(SWEEP, 1.3F, 0.7F), l(() -> SoundEvents.SOUL_ESCAPE, 1.6F, 0.8F)),
                of(l(() -> SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.9F, 0.6F), l(() -> SoundEvents.SOUL_ESCAPE, 0.6F, 1.0F))));
        SETS.put(ElementNature.ARCANE, new Set(
                of(l(() -> SoundEvents.ILLUSIONER_CAST_SPELL, 1.2F, 0.5F), l(() -> SoundEvents.EVOKER_CAST_SPELL, 1.4F, 0.3F)),
                of(l(() -> SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 0.8F), l(() -> SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.2F, 0.4F)),
                of(l(SWEEP, 1.1F, 0.7F), l(() -> SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.6F, 0.4F)),
                of(l(() -> SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.0F, 0.6F), l(() -> SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 1.0F))));
    }

    private ElementSounds() {
    }

    /** Plays the cue at a world position; {@code volume} scales every layer, pitch varies a little each time. */
    public static void play(ClientLevel level, ElementNature nature, Cue cue, double x, double y, double z, float volume) {
        Set set = SETS.get(nature);
        if (set == null || level == null) {
            return;
        }
        float jitter = 0.94F + level.random.nextFloat() * 0.12F;
        for (Layer layer : set.get(cue)) {
            level.playLocalSound(x, y, z, layer.sound().get(), SoundSource.PLAYERS, layer.volume() * volume,
                    layer.pitch() * jitter, false);
        }
    }
}
