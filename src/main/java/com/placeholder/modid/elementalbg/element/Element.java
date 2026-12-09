package com.placeholder.modid.elementalbg.element;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Immutable element definition. Elements are plain data (not a Forge registry) so the
 * module never collides with other mods' registries; they are identified by a short
 * lowercase id and a stable network index.
 */
public final class Element {
    private final String id;
    private final int networkIndex;
    private final ElementTier tier;
    private final int primaryColor;
    private final int secondaryColor;
    private final ElementStatus status;
    @Nullable
    private final String parentA;
    @Nullable
    private final String parentB;
    private final ResourceLocation iconTexture;

    Element(String id, int networkIndex, ElementTier tier, int primaryColor, int secondaryColor,
            ElementStatus status, @Nullable String parentA, @Nullable String parentB) {
        this.id = Objects.requireNonNull(id);
        this.networkIndex = networkIndex;
        this.tier = Objects.requireNonNull(tier);
        this.primaryColor = primaryColor & 0xFFFFFF;
        this.secondaryColor = secondaryColor & 0xFFFFFF;
        this.status = Objects.requireNonNull(status);
        this.parentA = parentA;
        this.parentB = parentB;
        this.iconTexture = ElementalBG.id("textures/gui/element/" + id + ".png");
    }

    public String getId() {
        return id;
    }

    public int getNetworkIndex() {
        return networkIndex;
    }

    public ElementTier getTier() {
        return tier;
    }

    public int getPrimaryColor() {
        return primaryColor;
    }

    public int getSecondaryColor() {
        return secondaryColor;
    }

    public float primaryRed() {
        return ((primaryColor >> 16) & 0xFF) / 255.0F;
    }

    public float primaryGreen() {
        return ((primaryColor >> 8) & 0xFF) / 255.0F;
    }

    public float primaryBlue() {
        return (primaryColor & 0xFF) / 255.0F;
    }

    public float secondaryRed() {
        return ((secondaryColor >> 16) & 0xFF) / 255.0F;
    }

    public float secondaryGreen() {
        return ((secondaryColor >> 8) & 0xFF) / 255.0F;
    }

    public float secondaryBlue() {
        return (secondaryColor & 0xFF) / 255.0F;
    }

    public ElementStatus getStatus() {
        return status;
    }

    public boolean isFusion() {
        return parentA != null && parentB != null;
    }

    @Nullable
    public String getParentA() {
        return parentA;
    }

    @Nullable
    public String getParentB() {
        return parentB;
    }

    /** Rolled elements: every non-fusion element can come out of a diamond roll. */
    public boolean isRollable() {
        return !isFusion();
    }

    public ResourceLocation getIconTexture() {
        return iconTexture;
    }

    public String getTranslationKey() {
        return "element." + ElementalBG.MODID + "." + id;
    }

    public MutableComponent getDisplayName() {
        return Component.translatable(getTranslationKey())
                .withStyle(style -> style.withColor(TextColor.fromRgb(primaryColor)));
    }

    @Override
    public String toString() {
        return "Element[" + id + "]";
    }
}
