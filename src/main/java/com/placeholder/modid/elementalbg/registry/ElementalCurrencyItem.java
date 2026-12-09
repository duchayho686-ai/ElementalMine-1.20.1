package com.placeholder.modid.elementalbg.registry;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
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
import java.util.Optional;

/**
 * Physical Elemental Shard / Diamond. Right click deposits one item into the player's
 * progression wallet, sneak + right click deposits the whole stack.
 */
public class ElementalCurrencyItem extends Item {
    public enum Kind {
        SHARD,
        DIAMOND
    }

    private final Kind kind;

    public ElementalCurrencyItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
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
        Optional<ElementalProgression> data = ElementalProgressionCapability.get(serverPlayer);
        if (data.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        int amount = player.isShiftKeyDown() ? stack.getCount() : 1;
        ElementalProgression progression = data.get();
        int total;
        String key;
        if (kind == Kind.SHARD) {
            progression.addShards(amount);
            total = progression.getShards();
            key = "message." + ElementalBG.MODID + ".currency.shards";
        } else {
            progression.addDiamonds(amount);
            total = progression.getDiamonds();
            key = "message." + ElementalBG.MODID + ".currency.diamonds";
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(amount);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, kind == Kind.DIAMOND ? 1.4F : 1.0F);
        serverPlayer.displayClientMessage(Component.translatable(key, amount, total), true);
        ElementalProgressionCapability.syncFull(serverPlayer);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind == Kind.DIAMOND;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "item." + ElementalBG.MODID + "." + (kind == Kind.SHARD ? "elemental_shard" : "elemental_diamond");
        tooltip.add(Component.translatable(base + ".tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + ElementalBG.MODID + ".currency.tooltip_use")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
