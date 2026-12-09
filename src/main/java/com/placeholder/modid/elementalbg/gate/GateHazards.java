package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/**
 * 0.25.0: the realm itself fights the visitor. Every 4.5-7 s a hazard of the element's nature is marked under the
 * player (a ring of particles for 1.5 s); whoever is still inside when it lands takes it: fire geysers, tidal surges,
 * thorns, gusts, lightning, falling rocks, ice spikes, crystal rain, sonic booms, holy beams, shadow tendrils, gravity
 * rifts, time locks, acid, soul drain; Arcane picks a random one each time. Only the player is hit (the shadow is at
 * home here). State: three numbers in the duel tag; server particles only.
 */
public final class GateHazards {
    private static final int TELEGRAPH = 30;
    private static final double RADIUS = 2.3D;

    private GateHazards() {
    }

    static void tick(ServerPlayer player, CompoundTag t, ElementNature nature, BlockPos c, long now) {
        ServerLevel level = player.serverLevel();
        if (t.contains("st")) {
            double x = t.getDouble("sx");
            double z = t.getDouble("sz");
            long at = t.getLong("st");
            ElementNature n = ElementNature.values()[t.getByte("sn")];
            if (now >= at) {
                t.remove("st");
                land(level, player, n, x, c.getY() + 1.0D, z);
            } else if ((at - now) % 5 == 0) {
                ring(level, n, x, c.getY() + 1.05D, z, (at - now) / (double) TELEGRAPH);
            }
            return;
        }
        if (now < t.getLong("hn")) {
            return;
        }
        t.putLong("hn", now + 90 + player.getRandom().nextInt(50));
        ElementNature n = nature == ElementNature.ARCANE
                ? ElementNature.values()[player.getRandom().nextInt(ElementNature.values().length - 1)] : nature;
        t.putDouble("sx", player.getX());
        t.putDouble("sz", player.getZ());
        t.putLong("st", now + TELEGRAPH);
        t.putByte("sn", (byte) n.ordinal());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), warnSound(n), SoundSource.HOSTILE, 0.8F, 1.2F);
    }

    private static void ring(ServerLevel level, ElementNature n, double x, double y, double z, double left) {
        int col = GateStyle.sky(n) | 0x404040;
        Vector3f rgb = new Vector3f(((col >> 16) & 255) / 255.0F, ((col >> 8) & 255) / 255.0F, (col & 255) / 255.0F);
        DustParticleOptions dust = new DustParticleOptions(rgb, 1.4F);
        double r = RADIUS * (0.6D + 0.4D * left);
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2.0D / 14.0D;
            level.sendParticles(dust, x + Math.cos(a) * r, y, z + Math.sin(a) * r, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void land(ServerLevel level, ServerPlayer p, ElementNature n, double x, double y, double z) {
        ParticleOptions burst = burst(n);
        level.sendParticles(burst, x, y + 0.6D, z, 24, 0.9D, 0.8D, 0.9D, 0.05D);
        level.playSound(null, x, y, z, landSound(n), SoundSource.HOSTILE, 1.0F, 1.0F);
        if (n == ElementNature.THUNDER) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(x, y, z);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        double dx = p.getX() - x;
        double dz = p.getZ() - z;
        if (dx * dx + dz * dz > RADIUS * RADIUS || Math.abs(p.getY() - y) > 3.0D || !p.isAlive()) {
            return;
        }
        float dmg = switch (n) {
            case THUNDER -> 5.0F;
            case BLAZE, MAGMA, STONE, CRYSTAL, RADIANT -> 4.0F;
            case TIDE, VERDANT, FROST, ECHO, SHADOW, VOID -> 3.0F;
            default -> 2.0F;
        };
        p.hurt(level.damageSources().magic(), dmg);
        switch (n) {
            case BLAZE -> p.setSecondsOnFire(3);
            case MAGMA -> p.setSecondsOnFire(4);
            case TIDE -> {
                effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
                push(p, 0.0D, 0.6D, 0.0D);
            }
            case VERDANT -> effect(p, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
            case GALE -> {
                double a = p.getRandom().nextDouble() * Math.PI * 2.0D;
                push(p, Math.cos(a) * 0.7D, 0.7D, Math.sin(a) * 0.7D);
            }
            case STONE -> effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            case FROST -> {
                p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + 100));
                effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            }
            case ECHO -> effect(p, MobEffects.CONFUSION, 70, 0);
            case RADIANT -> effect(p, MobEffects.BLINDNESS, 25, 0);
            case SHADOW -> effect(p, MobEffects.DARKNESS, 70, 0);
            case VOID -> {
                effect(p, MobEffects.LEVITATION, 20, 0);
                effect(p, MobEffects.SLOW_FALLING, 80, 0);
            }
            case CHRONO -> {
                effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                effect(p, MobEffects.DIG_SLOWDOWN, 60, 1);
            }
            case CORROSIVE -> {
                effect(p, MobEffects.POISON, 60, 0);
                effect(p, MobEffects.WEAKNESS, 60, 0);
            }
            case SPIRIT -> {
                effect(p, MobEffects.WITHER, 40, 0);
                ElementalProgressionCapability.get(p).ifPresent(d -> d.tryConsumeMana(Math.min(15.0F, d.getMana()), level.getGameTime()));
            }
            default -> {
            }
        }
    }

    private static void effect(ServerPlayer p, MobEffect e, int ticks, int amp) {
        p.addEffect(new MobEffectInstance(e, ticks, amp, false, true));
    }

    private static void push(ServerPlayer p, double x, double y, double z) {
        p.push(x, y, z);
        p.hurtMarked = true;
    }

    private static ParticleOptions burst(ElementNature n) {
        return switch (n) {
            case BLAZE -> ParticleTypes.FLAME;
            case MAGMA -> ParticleTypes.LAVA;
            case TIDE -> ParticleTypes.SPLASH;
            case VERDANT -> ParticleTypes.COMPOSTER;
            case GALE -> ParticleTypes.CLOUD;
            case THUNDER -> ParticleTypes.ELECTRIC_SPARK;
            case STONE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
            case FROST -> ParticleTypes.SNOWFLAKE;
            case CRYSTAL -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState());
            case ECHO -> ParticleTypes.SONIC_BOOM;
            case RADIANT -> ParticleTypes.END_ROD;
            case SHADOW -> ParticleTypes.SQUID_INK;
            case VOID -> ParticleTypes.REVERSE_PORTAL;
            case CHRONO -> ParticleTypes.ENCHANT;
            case CORROSIVE -> ParticleTypes.ITEM_SLIME;
            case SPIRIT -> ParticleTypes.SOUL;
            case ARCANE -> ParticleTypes.WITCH;
        };
    }

    private static SoundEvent warnSound(ElementNature n) {
        return switch (n) {
            case BLAZE, MAGMA -> SoundEvents.FIRECHARGE_USE;
            case THUNDER -> SoundEvents.BEACON_POWER_SELECT;
            case FROST, CRYSTAL -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case ECHO -> SoundEvents.WARDEN_SONIC_CHARGE;
            default -> SoundEvents.ILLUSIONER_PREPARE_MIRROR;
        };
    }

    private static SoundEvent landSound(ElementNature n) {
        return switch (n) {
            case BLAZE, MAGMA -> SoundEvents.BLAZE_SHOOT;
            case TIDE -> SoundEvents.GENERIC_SPLASH;
            case THUNDER -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case STONE -> SoundEvents.STONE_BREAK;
            case FROST, CRYSTAL -> SoundEvents.GLASS_BREAK;
            case ECHO -> SoundEvents.WARDEN_SONIC_BOOM;
            case GALE -> SoundEvents.PHANTOM_FLAP;
            default -> SoundEvents.EVOKER_CAST_SPELL;
        };
    }
}
