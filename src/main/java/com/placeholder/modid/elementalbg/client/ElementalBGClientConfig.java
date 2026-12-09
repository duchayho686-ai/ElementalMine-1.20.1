package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * 0.22.0 client-only settings (elementalbg-client.toml): combat HUD layout and the cinematic effects. The K menu
 * Settings tab (0.23.0) edits the same values.
 */
public final class ElementalBGClientConfig {
    public enum Layout { HORIZONTAL, VERTICAL }

    public enum Theme { ELEMENT, GOLD, OBSIDIAN }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<Layout> HUD_LAYOUT;
    public static final ForgeConfigSpec.DoubleValue HUD_SCALE;
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_X;
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_Y;
    public static final ForgeConfigSpec.EnumValue<Theme> HUD_THEME;
    public static final ForgeConfigSpec.BooleanValue HUD_READY_SOUND;
    public static final ForgeConfigSpec.BooleanValue ULTRA_BANNER;
    public static final ForgeConfigSpec.BooleanValue ULTIMATE_DIM;
    public static final ForgeConfigSpec.BooleanValue POWER_UP_SCENE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Combat HUD (skill slots and liquid mana bar shown in combat mode)").push("hud");
        HUD_LAYOUT = b.comment("HORIZONTAL: bottom centre, VERTICAL: right edge").defineEnum("layout", Layout.HORIZONTAL);
        HUD_SCALE = b.comment("Size of the combat HUD").defineInRange("scale", 1.0D, 0.5D, 2.0D);
        HUD_OFFSET_X = b.comment("Move the HUD from its anchor, in GUI pixels").defineInRange("offsetX", 0, -2000, 2000);
        HUD_OFFSET_Y = b.defineInRange("offsetY", 0, -2000, 2000);
        HUD_THEME = b.comment("ELEMENT: frames take the colour of each skill's element, GOLD: gold frames, "
                + "OBSIDIAN: dark frames").defineEnum("theme", Theme.ELEMENT);
        HUD_READY_SOUND = b.comment("Soft chime when a skill with 5 s or more of cooldown is ready again")
                .define("readySound", true);
        b.pop();
        b.comment("Cinematic effects").push("cinematic");
        ULTRA_BANNER = b.comment("Banner with the skill name and your face when you cast an Ultra Ultimate")
                .define("ultraBanner", true);
        ULTIMATE_DIM = b.comment("Brief screen darkening and camera shake when an Ultimate or Ultra starts")
                .define("ultimateDim", true);
        POWER_UP_SCENE = b.comment("Element scene around players who switch combat mode on").define("powerUpScene", true);
        b.pop();
        SPEC = b.build();
    }

    private ElementalBGClientConfig() {
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, ElementalBG.MODID + "-client.toml");
    }

    /** Safe read: before the config file is loaded (very early frames) the defaults are used. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        try {
            return SPEC.isLoaded() ? value.get() : fallback;
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}
