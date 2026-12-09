package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

/**
 * 0.25.0: the look of an element's gate and realm per {@link ElementNature}: the realm's sky colour and the particles
 * that swirl in the gate and drift through the realm (vanilla particle types, so every nature is easy to tell apart).
 * Shared by server and client (pure data).
 */
public final class GateStyle {
    private GateStyle() {
    }

    /** Sky / fog colour of the realm (0xRRGGBB). */
    public static int sky(ElementNature n) {
        return switch (n) {
            case BLAZE -> 0x7A2A12;
            case MAGMA -> 0x3E1208;
            case TIDE -> 0x1F5A86;
            case VERDANT -> 0x7DB872;
            case GALE -> 0xB4CFDD;
            case THUNDER -> 0x2B3048;
            case STONE -> 0x806E58;
            case FROST -> 0xC6DEEC;
            case CRYSTAL -> 0xB08ADB;
            case ECHO -> 0x2C3A4A;
            case RADIANT -> 0xF3E7B4;
            case SHADOW -> 0x150B1E;
            case VOID -> 0x07040F;
            case CHRONO -> 0x3D3456;
            case CORROSIVE -> 0x46621D;
            case SPIRIT -> 0x1E4049;
            case ARCANE -> 0x412262;
        };
    }

    /** One particle of the nature (gate swirl and realm weather). */
    public static ParticleOptions particle(ElementNature n, RandomSource r) {
        boolean alt = r.nextInt(3) == 0;
        return switch (n) {
            case BLAZE -> alt ? ParticleTypes.LAVA : ParticleTypes.FLAME;
            case MAGMA -> alt ? ParticleTypes.LARGE_SMOKE : ParticleTypes.LAVA;
            case TIDE -> alt ? ParticleTypes.BUBBLE_POP : ParticleTypes.FALLING_WATER;
            case VERDANT -> alt ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.CHERRY_LEAVES;
            case GALE -> alt ? ParticleTypes.POOF : ParticleTypes.CLOUD;
            case THUNDER -> alt ? ParticleTypes.FALLING_WATER : ParticleTypes.ELECTRIC_SPARK;
            case STONE -> new BlockParticleOption(ParticleTypes.FALLING_DUST, alt ? Blocks.GRAVEL.defaultBlockState()
                    : Blocks.COARSE_DIRT.defaultBlockState());
            case FROST -> alt ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.SNOWFLAKE;
            case CRYSTAL -> alt ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD;
            case ECHO -> alt ? ParticleTypes.NOTE : ParticleTypes.SCULK_SOUL;
            case RADIANT -> alt ? ParticleTypes.GLOW : ParticleTypes.END_ROD;
            case SHADOW -> alt ? ParticleTypes.SQUID_INK : ParticleTypes.SMOKE;
            case VOID -> alt ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL;
            case CHRONO -> alt ? ParticleTypes.WAX_OFF : ParticleTypes.ENCHANT;
            case CORROSIVE -> alt ? ParticleTypes.ITEM_SLIME : ParticleTypes.FALLING_SPORE_BLOSSOM;
            case SPIRIT -> alt ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL;
            case ARCANE -> alt ? ParticleTypes.WITCH : ParticleTypes.ENCHANT;
        };
    }

    /** True when the realm's weather particles fall from above (rain, snow, leaves, dust); false = they rise or drift. */
    public static boolean falls(ElementNature n) {
        return switch (n) {
            case TIDE, VERDANT, THUNDER, STONE, FROST, CORROSIVE -> true;
            default -> false;
        };
    }
}
