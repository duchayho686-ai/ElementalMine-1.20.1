package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Phím bấm (đổi được trong Tùy chọn > Điều khiển > Phím tắt > ElementalMine). */
@OnlyIn(Dist.CLIENT)
public final class ModKeys {
    public static final String CATEGORY = "key.categories." + ElementalBG.MODID;

    public static final KeyMapping CAST = key("cast", GLFW.GLFW_KEY_R);
    public static final KeyMapping WHEEL = key("wheel", GLFW.GLFW_KEY_G);
    public static final KeyMapping NEXT = key("next", GLFW.GLFW_KEY_V);
    public static final KeyMapping TOGGLE_HUD = key("toggle_hud", GLFW.GLFW_KEY_H);
    /** Bật/tắt chế độ chiến đấu: phím 1-5 tung 5 chiêu trong bộ chiêu thay vì đổi ô đồ. */
    public static final KeyMapping COMBAT_MODE = key("combat_mode", GLFW.GLFW_KEY_LEFT_ALT);
    /** Bảng Nguyên Tố & Dung Hợp. */
    public static final KeyMapping ELEMENT_MENU = key("element_menu", GLFW.GLFW_KEY_K);
    /** 0.10.0: bảng Chỉ Số (Mana, Power, HP, Recovery). */
    public static final KeyMapping STATS_MENU = key("stats_menu", GLFW.GLFW_KEY_J);

    private ModKeys() {}

    private static KeyMapping key(String name, int glfwKey) {
        return new KeyMapping("key." + ElementalBG.MODID + "." + name,
                KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, glfwKey, CATEGORY);
    }

    static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(CAST);
        event.register(WHEEL);
        event.register(NEXT);
        event.register(TOGGLE_HUD);
        event.register(COMBAT_MODE);
        event.register(ELEMENT_MENU);
        event.register(STATS_MENU);
    }
}
