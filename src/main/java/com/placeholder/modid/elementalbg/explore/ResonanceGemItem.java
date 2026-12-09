package com.placeholder.modid.elementalbg.explore;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 0.19.0: Resonance Gem, a rare find (temple chests, guardians). Carried in the off hand it adds
 * {@link #BONUS} to every spell's damage. Read by {@code Mastery.damageFactor}.
 */
public class ResonanceGemItem extends Item {
    public static final float BONUS = 0.10F;

    public ResonanceGemItem(Properties properties) {
        super(properties);
    }

    public static boolean held(Player player) {
        return player.getOffhandItem().is(ElementalBGRegistries.RESONANCE_GEM.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item." + ElementalBG.MODID + ".resonance_gem.desc").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
