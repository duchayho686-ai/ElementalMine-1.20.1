package com.placeholder.modid.elementalbg.staff;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Trượng nguyên tố: chuột phải dùng phép riêng của trượng; cầm trượng thì phím R dùng phép đang chọn. */
public class ElementStaffItem extends Item {
    private final StaffElement element;

    public ElementStaffItem(StaffElement element, Properties properties) {
        super(properties);
        this.element = element;
    }

    public StaffElement getElement() {
        return element;
    }

    public static boolean isHoldingStaff(Player player) {
        return player.getMainHandItem().getItem() instanceof ElementStaffItem
                || player.getOffhandItem().getItem() instanceof ElementStaffItem;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            StaffSpellCaster.tryCast(serverPlayer, element);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String prefix = "staff." + ElementalBG.MODID + "." + element.key();
        tooltip.add(Component.translatable(prefix + ".name").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(prefix + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip." + ElementalBG.MODID + ".staff_stats", element.manaCost,
                String.format(Locale.ROOT, "%.1f", element.cooldownTicks / 20.0),
                String.format(Locale.ROOT, "%.0f", element.damage)).withStyle(ChatFormatting.DARK_AQUA));
    }
}
