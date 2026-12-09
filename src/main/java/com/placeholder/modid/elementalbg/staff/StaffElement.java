package com.placeholder.modid.elementalbg.staff;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;

import java.util.Locale;

/**
 * Các phép trượng (gộp từ mod 4 trượng). Mỗi phép gắn với 1 nguyên tố của {@link ElementRegistry}
 * (Lửa = fire, Băng = ice, Sét = storm, Đất = earth) để dùng chung màu, tên và icon.
 * Đây là phép riêng của vũ khí, không chiếm ô nào trong bộ 5 chiêu của nguyên tố.
 * Chỉ chứa số liệu thuần, dùng chung cho server (tính toán) và client (HUD, VFX).
 */
public enum StaffElement {
    //        bgElement  mana  cooldown damage range maxTargets r      g      b
    FIRE     ("fire",    20,   30,      6.0f,  8.0,  15,        1.00f, 0.45f, 0.10f),
    ICE      ("ice",     25,   60,      4.0f,  6.0,  20,        0.55f, 0.90f, 1.00f),
    LIGHTNING("storm",   35,   80,      8.0f,  32.0, 6,         0.75f, 0.75f, 1.00f),
    EARTH    ("earth",   30,   70,      7.0f,  10.0, 15,        0.55f, 0.38f, 0.20f);

    public final String bgElementId;
    public final int manaCost;
    public final int cooldownTicks;
    public final float damage;
    public final double range;
    public final int maxTargets;
    public final float red, green, blue;

    StaffElement(String bgElementId, int manaCost, int cooldownTicks, float damage, double range, int maxTargets,
                 float red, float green, float blue) {
        this.bgElementId = bgElementId;
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
        this.damage = damage;
        this.range = range;
        this.maxTargets = maxTargets;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    private static final StaffElement[] VALUES = values();

    public static StaffElement byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FIRE;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Khóa hồi chiêu trong {@code ElementalProgression} (không trùng với khóa chiêu "fire:0"). */
    public String cooldownKey() {
        return "staff/" + key();
    }

    public Element bgElement() {
        return ElementRegistry.get(bgElementId);
    }
}
