package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.spell.archetype.MobilityDashArchetype;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Forge-bus combat hooks of the spell system (registered explicitly in the module bootstrap):
 * shield absorption + reflection, and fall immunity / landing slam after mobility spells.
 * Both are O(1) capability lookups, no scanning.
 */
public final class SpellCombatEvents {

    private SpellCombatEvents() {
    }

    /** Stunned or time-stopped attackers cannot deal direct damage (also blocks mob melee). */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && (attacker.hasEffect(ElementalBGRegistries.STUNNED.get())
                || attacker.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())
                || attacker.hasEffect(ElementalBGRegistries.BUBBLED.get()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            if (!data.hasShield(gameTime)) {
                return;
            }
            float incoming = event.getAmount();
            float left = data.absorbWithShield(incoming, gameTime);
            float absorbed = incoming - left;
            event.setAmount(left);
            if (left <= 0.0F) {
                event.setCanceled(true);
            }
            if (absorbed > 0.0F && data.getShieldReflect() > 0.0F && !source.is(DamageTypes.THORNS)
                    && source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                attacker.hurt(player.damageSources().thorns(player), absorbed * data.getShieldReflect());
            }
        });
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.setAirJumpUsed(false);
            if (!data.isFallImmune(gameTime)) {
                return;
            }
            String slam = data.getPendingSlam();
            if (!slam.isEmpty()) {
                data.setPendingSlam("");
                MobilityDashArchetype.slam(player, slam);
            }
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
        });
    }

    /**
     * 0.17.0: players who may fly (creative, or flight from another mod) never get a LivingFallEvent, only this
     * one, so the landing slam of a leap is fired from here too.
     */
    @SubscribeEvent
    public static void onFlyableFall(net.minecraftforge.event.entity.player.PlayerFlyableFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long gameTime = player.level().getGameTime();
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            if (!data.isFallImmune(gameTime)) {
                return;
            }
            String slam = data.getPendingSlam();
            if (!slam.isEmpty()) {
                data.setPendingSlam("");
                MobilityDashArchetype.slam(player, slam);
            }
        });
    }

    /**
     * 0.12.0 Phoenix: a player under the rebirth flame does not die; they rise at half health in a
     * burst of fire (once, the flame is used up).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()
                || !player.hasEffect(ElementalBGRegistries.REBIRTH.get())
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)
                || event.getSource().is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        event.setCanceled(true);
        player.removeEffect(ElementalBGRegistries.REBIRTH.get());
        player.setHealth(player.getMaxHealth() * 0.5F);
        player.clearFire();
        player.resetFallDistance();
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 60, 2, false, true));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200, 0, false, true));
        Spell flame = SpellRegistry.get(SpellRef.key("phoenix", ElementalProgression.ULTRA_INDEX));
        if (flame == null) {
            return;
        }
        SpellContext ctx = SpellContext.of(player, flame);
        net.minecraft.world.phys.Vec3 c = player.position().add(0.0D, 1.0D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, c, 7.0D, 12)) {
            SpellDamage.hurt(ctx, target, flame.getDamage() * 1.5F, null);
            target.setSecondsOnFire(5);
            SpellDamage.knockbackFrom(target, c, 1.4F);
        }
        SpellFx.send(ctx, com.placeholder.modid.elementalbg.network.SpellFxPacket.FX_ULTIMATE_RELEASE, player.position());
    }

    /** 0.13.0 Reaper: the soul seal blocks every kind of healing. */
    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(ElementalBGRegistries.SOUL_SEAL.get())) {
            event.setCanceled(true);
        }
    }
}
