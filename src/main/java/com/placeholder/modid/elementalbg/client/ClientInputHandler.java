package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.gui.ElementMenuScreen;
import com.placeholder.modid.elementalbg.client.gui.ElementWheelScreen;
import com.placeholder.modid.elementalbg.client.hud.SkillHud;
import com.placeholder.modid.elementalbg.network.CastSpellPacket;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.ProgressionActionPacket;
import com.placeholder.modid.elementalbg.network.StaffActionPacket;
import com.placeholder.modid.elementalbg.network.ToggleCombatModePacket;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.staff.ElementStaffItem;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Đọc phím mỗi tick client (chỉ consumeClick, rất nhẹ). Mỗi lần nhấn gửi tối đa 1 gói tin nhỏ;
 * phím thi triển bị khóa 5 tick ở client để không spam gói tin. Server vẫn kiểm tra lại tất cả.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientInputHandler {
    /** Bật/tắt bảng kỹ năng. Chỉ là tùy chọn giao diện client, không phải dữ liệu nhân vật. */
    private static boolean skillHudVisible = true;
    private static int castLockTicks = 0;
    /** Khóa riêng cho phím 1-5 (chế độ chiến đấu), tránh spam gói tin khi giữ phím. */
    private static int spellLockTicks = 0;
    private static boolean jumpWasDown;
    private static final double DOUBLE_JUMP_VELOCITY = 0.62D;

    private ClientInputHandler() {}

    public static boolean isSkillHudVisible() {
        return skillHudVisible;
    }

    /**
     * Đầu tick client (trước khi vanilla xử lý phím): khi đang ở chế độ chiến đấu, phím 1-5 bị
     * "nuốt" ở đây nên không đổi ô đồ, thay vào đó gửi 1 gói CastSpellPacket (1 byte).
     */
    static void onClientTickStart() {
        CombatHands.swallowSwapKey();
        ClientMotion.tick();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || mc.getOverlay() != null) {
            releaseHeld();
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null || !data.isCombatMode()) {
            releaseHeld();
            return;
        }
        KeyMapping[] hotbar = mc.options.keyHotbarSlots;
        // 0.14.0: a held movement skill ends as soon as its key is let go
        if (heldSlot >= 0 && (heldSlot >= hotbar.length || !hotbar[heldSlot].isDown())) {
            releaseHeld();
        }
        int pressedSlot = -1;
        for (int i = 0; i < hotbar.length; i++) {
            // every hotbar key is swallowed in combat mode: 1-5 cast, 6-9 do nothing (no slot change)
            while (hotbar[i].consumeClick()) {
                // key auto-repeat while a movement skill is held must not cast it again (e.g. after mana runs out)
                if (i < ElementalProgression.DECK_SIZE && i != heldSlot) {
                    pressedSlot = i;
                } else if (i == com.placeholder.modid.elementalbg.domain.DomainSkill.SLOT) {
                    pressedSlot = i;
                }
            }
        }
        if (pressedSlot >= 0) {
            castDeckSlot(player, data, pressedSlot);
        }
    }

    private static void castDeckSlot(LocalPlayer player, ElementalProgression data, int slot) {
        if (spellLockTicks > 0) {
            return;
        }
        if (slot == com.placeholder.modid.elementalbg.domain.DomainSkill.SLOT) {
            // 0.26.0: the Domain; the server checks everything, the client only spares a packet when it is locked
            com.placeholder.modid.elementalbg.element.Element de =
                    com.placeholder.modid.elementalbg.domain.DomainSkill.element(player, data);
            if (de == null) {
                player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".domain.locked")
                        .withStyle(ChatFormatting.RED), true);
            } else {
                com.placeholder.modid.elementalbg.client.hud.HudFx.onDomainPress();
                ElementalBGNetwork.sendToServer(new CastSpellPacket(slot));
            }
            spellLockTicks = 4;
            return;
        }
        String key = data.getDeckSlot(slot);
        Spell spell = SpellRegistry.get(key);
        if (spell == null) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".cast.empty_slot", slot + 1)
                    .withStyle(ChatFormatting.RED), true);
            spellLockTicks = 4;
            return;
        }
        int remaining = data.getCooldownRemaining(spell.getId(), player.level().getGameTime());
        if (remaining > 0) {
            // Đã biết chắc server sẽ từ chối: không gửi gói tin, chỉ báo ở client.
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".cast.cooldown",
                    String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0F)).withStyle(ChatFormatting.RED), true);
            spellLockTicks = 4;
            return;
        }
        boolean affordable = player.getAbilities().instabuild || data.getMana() >= spell.getManaCost();
        com.placeholder.modid.elementalbg.client.hud.HudFx.onPress(slot, spell, affordable, data.getMana(), data.getMaxMana());
        ElementalBGNetwork.sendToServer(new CastSpellPacket(slot));
        spellLockTicks = 4;
        if (com.placeholder.modid.elementalbg.spell.MobilityChannel.channels(spell)) {
            heldSlot = slot;
        }
    }

    /** Deck slot of the movement skill whose key is being held, or -1. */
    private static int heldSlot = -1;

    private static void releaseHeld() {
        if (heldSlot < 0) {
            return;
        }
        ElementalBGNetwork.sendToServer(CastSpellPacket.release(heldSlot));
        heldSlot = -1;
        ClientMotion.stopChannel();
    }

    static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (castLockTicks > 0) {
            castLockTicks--;
        }
        if (spellLockTicks > 0) {
            spellLockTicks--;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            jumpWasDown = false;
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        while (ModKeys.COMBAT_MODE.consumeClick()) {
            if (data != null) {
                toggleCombatMode(player, data);
            }
        }
        while (ModKeys.STATS_MENU.consumeClick()) {
            mc.setScreen(new ElementMenuScreen(ElementMenuScreen.TAB_STATS));
            return;
        }
        while (ModKeys.ELEMENT_MENU.consumeClick()) {
            mc.setScreen(new ElementMenuScreen());
            return;
        }
        if (data != null) {
            tickDoubleJump(mc, player, data);
        }
        while (ModKeys.TOGGLE_HUD.consumeClick()) {
            skillHudVisible = !skillHudVisible;
            player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID
                    + (skillHudVisible ? ".hud_on" : ".hud_off")), true);
        }
        while (ModKeys.WHEEL.consumeClick()) {
            mc.setScreen(new ElementWheelScreen());
            return;
        }
        while (ModKeys.NEXT.consumeClick()) {
            StaffElement current = selected(player);
            select(StaffElement.byId((current.ordinal() + 1) % StaffElement.values().length));
        }
        boolean castPressed = false;
        while (ModKeys.CAST.consumeClick()) {
            castPressed = true;
        }
        if (castPressed && castLockTicks == 0) {
            if (!ElementStaffItem.isHoldingStaff(player)) {
                player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID + ".staff.need_staff"), true);
            } else {
                ElementalBGNetwork.sendToServer(StaffActionPacket.castSelected());
                castLockTicks = 5;
            }
        }
    }

    static void reset() {
        heldSlot = -1;
        castLockTicks = 0;
        spellLockTicks = 0;
        jumpWasDown = false;
    }

    /** Đổi ngay ở client để HUD phản hồi tức thì; server lưu lại trạng thái để kiểm tra khi tung chiêu. */
    public static void toggleCombatMode(LocalPlayer player, ElementalProgression data) {
        boolean enabled = !data.isCombatMode();
        data.setCombatMode(enabled);
        ElementalBGNetwork.sendToServer(new ToggleCombatModePacket(enabled));
        player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID
                + (enabled ? ".combat.on" : ".combat.off")).withStyle(enabled ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
    }

    /**
     * Nhảy kép (chỉ ở chế độ chiến đấu): nhấn phím nhảy lần nữa khi đang trên không. Chuyển động
     * do client tự áp (như cú nhảy vanilla), server kiểm tra lại và trừ thể lực.
     */
    private static void tickDoubleJump(Minecraft mc, LocalPlayer player, ElementalProgression data) {
        boolean jumpDown = mc.options.keyJump.isDown();
        boolean pressedNow = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;
        if (player.onGround()) {
            data.setAirJumpUsed(false);
            return;
        }
        if (!pressedNow || !data.isCombatMode() || data.isAirJumpUsed() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying || player.isInWater() || player.isInLava() || player.onClimbable()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x * 1.15D, DOUBLE_JUMP_VELOCITY, motion.z * 1.15D);
        player.fallDistance = 0.0F;
        data.setAirJumpUsed(true);
        ElementalBGNetwork.sendToServer(ProgressionActionPacket.doubleJump());
        for (int i = 0; i < 5; i++) {
            player.level().addParticle(ParticleTypes.CLOUD, player.getX() + (i - 2) * 0.15D, player.getY(),
                    player.getZ(), 0.0D, -0.05D, 0.0D);
        }
    }

    public static StaffElement selected(Player player) {
        return ElementalProgressionCapability.get(player)
                .map(data -> data.getSelectedStaff())
                .orElse(StaffElement.FIRE);
    }

    /** Đổi lựa chọn ngay ở client để HUD phản hồi tức thì, rồi gửi yêu cầu cho server. */
    public static void select(StaffElement element) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        boolean changed = ElementalProgressionCapability.get(player)
                .map(data -> data.setSelectedStaff(element)).orElse(false);
        if (changed) {
            ElementalBGNetwork.sendToServer(StaffActionPacket.select(element));
        }
        player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID + ".staff.selected",
                SkillHud.staffName(element).copy().withStyle(s -> s.withColor(SkillHud.color(element)))), true);
    }
}
