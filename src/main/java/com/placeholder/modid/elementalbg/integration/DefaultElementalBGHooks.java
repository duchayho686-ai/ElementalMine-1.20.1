package com.placeholder.modid.elementalbg.integration;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * Default hooks backed by the module's own mana pool stored in
 * {@link ElementalProgression}. Creative players cast for free.
 */
public class DefaultElementalBGHooks implements IElementalBGHooks {

    @Override
    public boolean canCastSpell(ServerPlayer player, Spell spell) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (player.hasEffect(ElementalBGRegistries.STUNNED.get())
                || player.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())
                || player.hasEffect(ElementalBGRegistries.BUBBLED.get())) {
            return false;
        }
        Optional<ElementalProgression> data = ElementalProgressionCapability.get(player);
        if (data.isEmpty()) {
            return false;
        }
        ElementalProgression progression = data.get();
        if (!progression.isSpellUnlocked(spell.getElement().getId(), spell.getIndex())) {
            return false;
        }
        if (progression.isOnCooldown(spell.getId(), player.level().getGameTime())
                && !com.placeholder.modid.elementalbg.spell.ElmGameRules.noCooldown(player)) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            return true;
        }
        return progression.getMana() >= com.placeholder.modid.elementalbg.spell.Mastery.manaCost(progression, spell);
    }

    @Override
    public boolean consumeMana(ServerPlayer player, float amount) {
        if (amount <= 0.0F || player.getAbilities().instabuild) {
            return true;
        }
        long gameTime = player.level().getGameTime();
        return ElementalProgressionCapability.get(player)
                .map(data -> data.tryConsumeMana(amount, gameTime))
                .orElse(false);
    }

    /** 0.8.0: there is no stamina pool any more, so this always succeeds (kept for API compatibility). */
    @Override
    public boolean consumeStamina(ServerPlayer player, float amount) {
        return true;
    }

    @Override
    public float getDamageMultiplier(ServerPlayer player) {
        float multiplier = 1.0F;
        MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        if (strength != null) {
            multiplier += 0.2F * (strength.getAmplifier() + 1);
        }
        MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);
        if (weakness != null) {
            multiplier -= 0.2F * (weakness.getAmplifier() + 1);
        }
        // 0.10.0 Power stat
        multiplier *= ElementalProgressionCapability.get(player).map(ElementalProgression::powerMultiplier).orElse(1.0F);
        return Math.max(0.1F, multiplier);
    }

    @Override
    public boolean isAllyOrProtected(ServerPlayer caster, LivingEntity target) {
        if (target == caster || !target.isAlive() || target.isInvulnerable()) {
            return true;
        }
        if (caster instanceof com.placeholder.modid.elementalbg.trial.ShadowPuppet puppet) {
            return com.placeholder.modid.elementalbg.trial.ShadowPuppet.protects(puppet, target); // 0.24.0
        }
        if (target instanceof com.placeholder.modid.elementalbg.trial.ElementShadowEntity shadow
                && !caster.getUUID().equals(shadow.getOwnerUuid())) {
            return true; // 0.24.0: an awakening trial is a duel; others' spells pass through the shadow
        }
        if (target instanceof ArmorStand) {
            return true;
        }
        if (caster.isAlliedTo(target)) {
            return true;
        }
        if (target instanceof OwnableEntity ownable) {
            UUID owner = ownable.getOwnerUUID();
            if (owner != null && owner.equals(caster.getUUID())) {
                return true;
            }
        }
        if (target instanceof Player targetPlayer) {
            if (targetPlayer.isCreative() || targetPlayer.isSpectator()) {
                return true;
            }
            if (!caster.server.isPvpAllowed() || !caster.canHarmPlayer(targetPlayer)) {
                return true;
            }
        }
        return false;
    }
}
