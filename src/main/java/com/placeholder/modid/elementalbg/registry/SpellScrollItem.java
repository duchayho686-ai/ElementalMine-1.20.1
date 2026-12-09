package com.placeholder.modid.elementalbg.registry;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.spell.SpellRef;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * A scroll bound to one spell ("Spell" tag = "elementId:index"). Using it unlocks that
 * spell for free if the player already owns the element. Blank scrolls do nothing.
 */
public class SpellScrollItem extends Item {
    public static final String TAG_SPELL = "Spell";

    public SpellScrollItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(Element element, int index) {
        ItemStack stack = new ItemStack(ElementalBGRegistries.SPELL_SCROLL.get());
        stack.getOrCreateTag().putString(TAG_SPELL, SpellRef.key(element.getId(), index));
        return stack;
    }

    @Nullable
    public static SpellRef getSpell(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? null : SpellRef.parse(tag.getString(TAG_SPELL));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        SpellRef ref = getSpell(stack);
        if (ref == null) {
            serverPlayer.displayClientMessage(msg("scroll.blank").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        Optional<ElementalProgression> data = ElementalProgressionCapability.get(serverPlayer);
        if (data.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        ElementalProgression progression = data.get();
        if (!progression.hasElement(ref.element().getId())) {
            serverPlayer.displayClientMessage(msg("spell.missing_element", ref.element().getDisplayName())
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!progression.unlockSpell(ref.element().getId(), ref.index())) {
            serverPlayer.displayClientMessage(msg("spell.already").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ElementalBGRegistries.ELEMENT_UNLOCK.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
        serverPlayer.displayClientMessage(msg("spell.unlocked", ref.index() + 1, ref.element().getDisplayName())
                .withStyle(ChatFormatting.GREEN), false);
        ElementalProgressionCapability.syncFull(serverPlayer);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public Component getName(ItemStack stack) {
        SpellRef ref = getSpell(stack);
        if (ref == null) {
            return super.getName(stack);
        }
        return Component.translatable("item." + ElementalBG.MODID + ".spell_scroll.bound",
                ref.element().getDisplayName(), ref.index() + 1);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSpell(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        SpellRef ref = getSpell(stack);
        if (ref == null) {
            tooltip.add(Component.translatable("item." + ElementalBG.MODID + ".spell_scroll.tooltip_blank")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(ref.element().getTier().getTranslationKey())
                    .withStyle(ChatFormatting.DARK_PURPLE));
            if (ref.isUltimate()) {
                tooltip.add(Component.translatable("item." + ElementalBG.MODID + ".spell_scroll.tooltip_ultimate")
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static net.minecraft.network.chat.MutableComponent msg(String key, Object... args) {
        return Component.translatable("message." + ElementalBG.MODID + "." + key, args);
    }
}
