package com.placeholder.modid.elementalbg.capability;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * 0.10.0 character stats (Mana, Power, HP, Recovery). Points come from vanilla XP levels
 * ({@link ElementalProgression#POINTS_PER_LEVEL} per level). Mana and Recovery are read by the
 * mana tick, Power by the damage multiplier hook, HP is a max-health attribute modifier with a
 * fixed id (re-applied on login, respawn and every change, never stacked).
 */
public final class PlayerStats {
    private static final UUID HP_MODIFIER = UUID.fromString("6f1d9a3e-2b7c-4c55-9a51-0e8b7d1c4a10");

    private PlayerStats() {
    }

    public static void applyHealth(ServerPlayer player, ElementalProgression data) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) {
            return;
        }
        float bonus = data.bonusHealth();
        AttributeModifier current = health.getModifier(HP_MODIFIER);
        if (current != null && current.getAmount() == bonus) {
            return;
        }
        if (current != null) {
            health.removeModifier(HP_MODIFIER);
        }
        if (bonus > 0.0F) {
            health.addPermanentModifier(new AttributeModifier(HP_MODIFIER, ElementalBG.MODID + ":stat_hp", bonus,
                    AttributeModifier.Operation.ADDITION));
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** Stats GUI "+" button. */
    public static boolean raise(ServerPlayer player, int stat) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null || !data.raiseStat(stat)) {
            return false;
        }
        if (stat == ElementalProgression.STAT_HP) {
            applyHealth(player, data);
            player.heal(ElementalProgression.HP_PER_POINT);
        }
        data.setMaxMana(data.maxManaFor(ElementalBGConfig.BASE_MAX_MANA.get().floatValue()));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ElementalBGRegistries.ELEMENT_UNLOCK.get(), SoundSource.PLAYERS, 0.5F, 1.6F + stat * 0.1F);
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    public static void reset(ServerPlayer player) {
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.resetStats();
            applyHealth(player, data);
            data.setMaxMana(data.maxManaFor(ElementalBGConfig.BASE_MAX_MANA.get().floatValue()));
        });
        ElementalProgressionCapability.syncFull(player);
    }

    static void announcePoints(ServerPlayer player, ElementalProgression data) {
        player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".stats.points",
                data.getStatPoints()).withStyle(ChatFormatting.AQUA), true);
    }
}
