package com.placeholder.modid.elementalbg.explore;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.capability.ProgressionActions;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Mastery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 0.19.0: Element Core, dropped by a guardian (and rarely found in temples). Use it: an element you lack is
 * unlocked with all its spells; an element you have gains {@link #MASTERY_XP} mastery xp.
 */
public class ElementCoreItem extends Item {
    /** 0.21.0: scaled with the 100-level mastery (was 800). */
    public static final int MASTERY_XP = 4000;
    private static final String TAG = "Element";

    public ElementCoreItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(String elementId) {
        ItemStack stack = new ItemStack(ElementalBGRegistries.ELEMENT_CORE.get());
        stack.getOrCreateTag().putString(TAG, elementId);
        return stack;
    }

    @Nullable
    public static Element element(ItemStack stack) {
        return stack.hasTag() ? ElementRegistry.get(stack.getTag().getString(TAG)) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        Element e = element(stack);
        if (e == null) {
            return super.getName(stack);
        }
        return Component.translatable("item." + ElementalBG.MODID + ".element_core.named",
                Component.translatable("element." + ElementalBG.MODID + "." + e.getId()))
                .withStyle(st -> st.withColor(e.getPrimaryColor()));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item." + ElementalBG.MODID + ".element_core.desc", MASTERY_XP)
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Element e = element(stack);
        if (e == null) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(stack);
        }
        ElementalProgression data = ElementalProgressionCapability.get(sp).orElse(null);
        if (data == null) {
            return InteractionResultHolder.fail(stack);
        }
        Component name = Component.translatable("element." + ElementalBG.MODID + "." + e.getId())
                .withStyle(st -> st.withColor(e.getPrimaryColor()));
        if (!data.hasElement(e.getId())) {
            ProgressionActions.grantElement(sp, e);
            sp.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".core.unlocked", name)
                    .withStyle(ChatFormatting.GOLD));
        } else {
            Mastery.gain(sp, data, e, MASTERY_XP);
            sp.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".core.mastery", name, MASTERY_XP)
                    .withStyle(ChatFormatting.GOLD));
            ElementalProgressionCapability.syncFull(sp);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }
}
