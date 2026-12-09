package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;

/**
 * 0.10.0: per-spell on-hit mechanics ({@link SpellMechanic}), applied once per landed hit right
 * after the element trait. Server only, every branch bounded (bubble: one zone per target, chain:
 * 5 targets max and chained hits never chain again).
 */
public final class SpellMechanics {
    private static final int BUBBLE_MAX_TICKS = 70;

    private SpellMechanics() {
    }

    static void onHit(SpellContext ctx, LivingEntity target, @Nullable Entity direct, float dealt) {
        Spell spell = ctx.spell();
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
        switch (spell.getMechanic()) {
            case BUBBLE_PRISON -> {
                if (boss || !target.isAlive() || target.hasEffect(ElementalBGRegistries.BUBBLED.get())
                        || direct instanceof SpellZoneEntity) {
                    return;
                }
                int ticks = Math.min(BUBBLE_MAX_TICKS, Math.max(30, spell.getStatusTicks()));
                target.addEffect(new MobEffectInstance(ElementalBGRegistries.BUBBLED.get(), ticks, 0, false, true),
                        ctx.caster());
                SpellZoneEntity bubble = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                float r = Math.max(1.1F, target.getBbWidth() * 0.6F + target.getBbHeight() * 0.35F);
                bubble.configureAnchored(ctx.caster(), spell, ctx.damageMultiplier(), target, SpellShape.BUBBLE_PRISON,
                        ticks, r);
                ctx.level().addFreshEntity(bubble);
            }
            case CHAIN_LIGHTNING -> ElementTraits.chainLightning(ctx, target, dealt, 5, 0.7F);
            case ROOT_BIND -> {
                effect(ctx, target, ElementalBGRegistries.ROOTED.get(), Math.min(80, spell.getStatusTicks()), 0);
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(0.0D, Math.min(v.y, -0.2D), 0.0D);
                target.hurtMarked = true;
            }
            case LAUNCH -> {
                if (!boss) {
                    Vec3 v = target.getDeltaMovement();
                    target.setDeltaMovement(v.x * 0.3D, 1.05D, v.z * 0.3D);
                    target.hurtMarked = true;
                }
            }
            case STAGGER_UP -> {
                if (!boss) {
                    SpellDamage.impulse(target, 0.0D, 0.7D, 0.0D);
                }
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 20, 0);
            }
            case RESONANCE_STUN -> {
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
                effect(ctx, target, MobEffects.CONFUSION, 100, 0);
            }
            case SCORCH -> {
                target.setSecondsOnFire(Math.max(3, spell.getStatusTicks() / 20));
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), Math.max(60, spell.getStatusTicks()),
                        spell.isUltimate() ? 2 : 1);
            }
            case FREEZE, CRYSTAL_CAGE -> {
                if (boss || !target.isAlive() || direct instanceof SpellZoneEntity
                        || isEncased(target)) {
                    return;
                }
                boolean ice = spell.getMechanic() == SpellMechanic.FREEZE;
                int ticks = Math.min(ice ? 60 : 70, Math.max(30, spell.getStatusTicks()));
                effect(ctx, target, ElementalBGRegistries.STUNNED.get(), ticks, 0);
                effect(ctx, target, ElementalBGRegistries.FROZEN.get(), ticks, 1);
                if (ice) {
                    target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + ticks, 300));
                }
                SpellZoneEntity cage = new SpellZoneEntity(ElementalBGRegistries.SPELL_ZONE.get(), ctx.level());
                float r = Math.max(0.9F, target.getBbWidth() * 0.7F + target.getBbHeight() * 0.3F);
                cage.configureAnchored(ctx.caster(), spell, ctx.damageMultiplier(), target,
                        ice ? SpellShape.ICE_PRISON : SpellShape.CRYSTAL_CAGE, ticks, r);
                ctx.level().addFreshEntity(cage);
            }
            case SHARD_SPLIT -> ElementTraits.chainLightning(ctx, target, dealt, 3, 0.5F);
            case LIFESTEAL -> {
                ctx.caster().heal(dealt * 0.3F);
                drainMana(ctx.caster(), target, 4.0F);
            }
            case GRAVITY_PULL -> {
                // everything within 4 blocks of the hit point is dragged into it (6 enemies max)
                Vec3 c = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
                for (LivingEntity other : SpellTargeting.inSphere(ctx, c, 4.0D, 6)) {
                    if (other == target || other.getType().is(Tags.EntityTypes.BOSSES)) {
                        continue;
                    }
                    Vec3 to = c.subtract(other.position());
                    double d = to.length();
                    if (d > 0.8D) {
                        Vec3 v = to.scale(0.45D / d);
                        SpellDamage.impulse(other, v.x, 0.12D, v.z);
                    }
                }
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
            }
            case DAZZLE -> {
                effect(ctx, target, ElementalBGRegistries.DAZZLED.get(), Math.max(40, spell.getStatusTicks()), 0);
                effect(ctx, target, MobEffects.GLOWING, 80, 0);
            }
            case SHADOW_HOOK -> {
                if (!boss && target.isAlive()) {
                    Vec3 to = ctx.caster().position().subtract(target.position());
                    double d = to.length();
                    if (d > 2.5D) {
                        double s = Math.min(1.6D, 0.25D + d * 0.12D);
                        target.setDeltaMovement(to.x / d * s, 0.35D, to.z / d * s);
                        target.hurtMarked = true;
                    }
                }
                effect(ctx, target, MobEffects.DARKNESS, 60, 0);
            }
            case DISORIENT -> effect(ctx, target, ElementalBGRegistries.DISORIENTED.get(), Math.max(50, spell.getStatusTicks()), 0);
            case CHRONO_SLOW -> {
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, Math.max(60, spell.getStatusTicks()), 3);
                effect(ctx, target, MobEffects.DIG_SLOWDOWN, Math.max(60, spell.getStatusTicks()), 2);
            }
            case TRUE_DAMAGE -> trueDamage(ctx, target, spell.getDamage() * 0.35F * ctx.damageMultiplier());
            case EXECUTE -> {
                // bonus by missing health (up to +150% at 0 HP), and the victim cannot heal for a while
                if (target.isAlive()) {
                    float missing = 1.0F - target.getHealth() / Math.max(1.0F, target.getMaxHealth());
                    float bonus = dealt * missing * 1.5F;
                    if (!boss && target.getHealth() <= target.getMaxHealth() * 0.12F) {
                        bonus = Math.max(bonus, target.getHealth() + 1.0F);
                    }
                    trueDamage(ctx, target, bonus);
                }
                effect(ctx, target, ElementalBGRegistries.SOUL_SEAL.get(), Math.max(80, spell.getStatusTicks()), 0);
            }
            case CHAOS_RANDOM -> chaos(ctx, target, boss);
            case CORRODE -> corrode(ctx, target, spell.isUltimate() ? 1 : 0, spell.isUltimate() ? 6 : 3);
            case STICKY -> {
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, Math.max(60, spell.getStatusTicks()), 5);
                if (!boss) {
                    Vec3 v = target.getDeltaMovement();
                    target.setDeltaMovement(v.x * 0.2D, Math.min(v.y, 0.0D), v.z * 0.2D);
                    target.hurtMarked = true;
                }
            }
            default -> {
            }
        }
    }

    /**
     * 0.13.0: damage that ignores resistance, protection and absorption: health is taken directly
     * (the final blow goes through a normal hurt so death, drops and kill credit work).
     */
    public static void trueDamage(SpellContext ctx, LivingEntity target, float amount) {
        if (amount <= 0.0F || !target.isAlive() || target.isInvulnerable()
                || (target instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator()))) {
            return;
        }
        if (target.getHealth() > amount) {
            target.setHealth(target.getHealth() - amount);
        } else {
            target.invulnerableTime = 0;
            target.hurt(ctx.level().damageSources().indirectMagic(SpellDamage.attacker(ctx), SpellDamage.attacker(ctx)), Float.MAX_VALUE);
        }
    }

    /** 0.13.0 Chaos: one random effect per hit. */
    private static void chaos(SpellContext ctx, LivingEntity target, boolean boss) {
        int ticks = Math.max(60, ctx.spell().getStatusTicks());
        switch (target.getRandom().nextInt(7)) {
            case 0 -> {
                target.setSecondsOnFire(4);
                effect(ctx, target, ElementalBGRegistries.SCORCH.get(), ticks, 0);
            }
            case 1 -> {
                effect(ctx, target, MobEffects.MOVEMENT_SLOWDOWN, ticks, 3);
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, 300));
            }
            case 2 -> effect(ctx, target, ElementalBGRegistries.STUNNED.get(), 30, 0);
            case 3 -> {
                if (!boss) {
                    SpellDamage.impulse(target, 0.0D, 0.9D, 0.0D);
                }
            }
            case 4 -> effect(ctx, target, MobEffects.POISON, ticks, 1);
            case 5 -> effect(ctx, target, MobEffects.WEAKNESS, ticks, 1);
            default -> effect(ctx, target, MobEffects.LEVITATION, 30, 1);
        }
    }

    /** 0.13.0 Acid: armor points down and every worn armor piece loses durability. */
    public static void corrode(SpellContext ctx, LivingEntity target, int amplifier, int durability) {
        effect(ctx, target, ElementalBGRegistries.CORRODED.get(), Math.max(100, ctx.spell().getStatusTicks()), amplifier);
        for (net.minecraft.world.entity.EquipmentSlot slot : ARMOR_SLOTS) {
            net.minecraft.world.item.ItemStack stack = target.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem()) {
                stack.hurtAndBreak(durability, target, e -> e.broadcastBreakEvent(slot));
            }
        }
    }

    private static final net.minecraft.world.entity.EquipmentSlot[] ARMOR_SLOTS = {
            net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

    /** The FROZEN amplifier 1 marks an entity already locked in ice or crystal. */
    private static boolean isEncased(LivingEntity target) {
        MobEffectInstance frozen = target.getEffect(ElementalBGRegistries.FROZEN.get());
        return frozen != null && frozen.getAmplifier() >= 1;
    }

    /** 0.11.0 spirit: moves up to {@code amount} mana from a player target to the caster. */
    public static void drainMana(net.minecraft.server.level.ServerPlayer caster, LivingEntity target, float amount) {
        if (!(target instanceof net.minecraft.server.level.ServerPlayer victim)) {
            return;
        }
        com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(victim).ifPresent(v -> {
            float taken = Math.min(amount, v.getMana());
            if (taken > 0.0F && v.tryConsumeMana(taken, victim.level().getGameTime())) {
                com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability.get(caster)
                        .ifPresent(c -> c.gainMana(taken));
            }
        });
    }

    private static void effect(SpellContext ctx, LivingEntity target, net.minecraft.world.effect.MobEffect effect,
                               int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amplifier, false, true), ctx.caster());
    }
}
