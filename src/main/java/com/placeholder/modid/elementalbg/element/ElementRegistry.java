package com.placeholder.modid.elementalbg.element;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data registry of the 34 elements. Insertion order defines the network index, so the
 * order below must stay identical on client and server (it is code, so it always is).
 */
public final class ElementRegistry {
    private static final Map<String, Element> BY_ID = new LinkedHashMap<>();
    private static final List<Element> BY_INDEX = new ArrayList<>();
    private static final Map<ElementTier, List<Element>> BY_TIER = new EnumMap<>(ElementTier.class);
    private static boolean frozen;

    private ElementRegistry() {
    }

    public static synchronized void bootstrap() {
        if (frozen) {
            return;
        }
        // ---- Starter (3)
        register("fire", ElementTier.STARTER, 0xFF5A1F, 0xFFD23F, ElementStatus.BURN);
        register("water", ElementTier.STARTER, 0x2E8BFF, 0x9FE3FF, ElementStatus.SOAK);
        register("grass", ElementTier.STARTER, 0x3FBF3F, 0xB5F27A, ElementStatus.ROOT);
        // ---- Basic (4)
        register("wind", ElementTier.BASIC, 0xBFF4FF, 0x7FE0F0, ElementStatus.KNOCKBACK);
        register("storm", ElementTier.BASIC, 0x3FA9FF, 0x9FE8FF, ElementStatus.SHOCK);
        register("earth", ElementTier.BASIC, 0x8B5A2B, 0xC9A26B, ElementStatus.STAGGER);
        register("sound", ElementTier.BASIC, 0xE86BFF, 0xFFC2F5, ElementStatus.DEAFEN);
        // ---- Common Fusion (6)
        fusion("lava", ElementTier.COMMON_FUSION, 0xFF3B00, 0x7A1E00, ElementStatus.BURN, "fire", "earth");
        fusion("ice", ElementTier.COMMON_FUSION, 0xA8E6FF, 0xFFFFFF, ElementStatus.FREEZE, "water", "wind");
        fusion("nature", ElementTier.COMMON_FUSION, 0x2E9E4F, 0xF2E85C, ElementStatus.ROOT, "grass", "storm");
        fusion("plasma", ElementTier.COMMON_FUSION, 0xFF3DF2, 0x7A2BFF, ElementStatus.SHOCK, "fire", "storm");
        fusion("crystal", ElementTier.COMMON_FUSION, 0x7FF0FF, 0xD9A8FF, ElementStatus.PIERCE, "water", "earth");
        fusion("spirit", ElementTier.COMMON_FUSION, 0x9CFFD9, 0xE7FFF6, ElementStatus.HEAL, "grass", "wind");
        // ---- Rare (7)
        register("gravity", ElementTier.RARE, 0x5B2A86, 0x1A0B2E, ElementStatus.CRUSH);
        register("light", ElementTier.RARE, 0xFFF7C2, 0xFFD54A, ElementStatus.RADIANCE);
        register("darkness", ElementTier.RARE, 0x2B1B3D, 0x6A2C91, ElementStatus.BLIND);
        register("nightmare", ElementTier.RARE, 0x8A0F3C, 0x1B0010, ElementStatus.FEAR);
        register("time", ElementTier.RARE, 0xE8C66A, 0x5A4A2A, ElementStatus.SLOW);
        register("phoenix", ElementTier.RARE, 0xFF7A1A, 0xFFE14A, ElementStatus.BURN);
        register("dragon", ElementTier.RARE, 0xC0262D, 0xFFB000, ElementStatus.BLAST);
        // ---- Superior (14)
        fusion("void", ElementTier.SUPERIOR, 0x14001F, 0xB07CFF, ElementStatus.ERASE, "light", "darkness");
        fusion("spectrum", ElementTier.SUPERIOR, 0xFF5CA8, 0x5CE1FF, ElementStatus.CONFUSE, "crystal", "light");
        fusion("space", ElementTier.SUPERIOR, 0x0B1340, 0x8F7BFF, ElementStatus.CRUSH, "gravity", "void");
        fusion("reaper", ElementTier.SUPERIOR, 0x3A3A3A, 0x9B0000, ElementStatus.LIFESTEAL, "darkness", "nightmare");
        fusion("chaos", ElementTier.SUPERIOR, 0xD41E6A, 0x2BFF9E, ElementStatus.CONFUSE, "plasma", "spirit");
        register("aurora", ElementTier.SUPERIOR, 0x4DFFB8, 0xB266FF, ElementStatus.FREEZE);
        register("explosion", ElementTier.SUPERIOR, 0xFF8A00, 0xFF2A00, ElementStatus.BLAST);
        register("illusion", ElementTier.SUPERIOR, 0xC59BFF, 0xFFFFFF, ElementStatus.CONFUSE);
        register("acid", ElementTier.SUPERIOR, 0xA6FF00, 0x3B5E00, ElementStatus.CORRODE);
        register("angel", ElementTier.SUPERIOR, 0xFFFFFF, 0xFFE8A3, ElementStatus.HEAL);
        register("slime", ElementTier.SUPERIOR, 0x6BFF6B, 0x1E8C3A, ElementStatus.STICKY);
        register("technology", ElementTier.SUPERIOR, 0x00E5FF, 0x3C3C50, ElementStatus.SHOCK);
        register("creation", ElementTier.SUPERIOR, 0xFFD6F0, 0xA6F0FF, ElementStatus.ROOT);
        register("solar", ElementTier.SUPERIOR, 0xFFB300, 0xFF4500, ElementStatus.BURN);

        validateFusions();
        for (ElementTier tier : ElementTier.values()) {
            BY_TIER.computeIfAbsent(tier, t -> new ArrayList<>());
            BY_TIER.put(tier, Collections.unmodifiableList(BY_TIER.get(tier)));
        }
        frozen = true;
    }

    private static void register(String id, ElementTier tier, int primary, int secondary, ElementStatus status) {
        add(new Element(id, BY_INDEX.size(), tier, primary, secondary, status, null, null));
    }

    private static void fusion(String id, ElementTier tier, int primary, int secondary, ElementStatus status,
                               String parentA, String parentB) {
        add(new Element(id, BY_INDEX.size(), tier, primary, secondary, status, parentA, parentB));
    }

    private static void add(Element element) {
        if (BY_ID.putIfAbsent(element.getId(), element) != null) {
            throw new IllegalStateException("Duplicate element id " + element.getId());
        }
        BY_INDEX.add(element);
        BY_TIER.computeIfAbsent(element.getTier(), t -> new ArrayList<>()).add(element);
    }

    private static void validateFusions() {
        for (Element element : BY_INDEX) {
            if (element.isFusion()) {
                if (!BY_ID.containsKey(element.getParentA()) || !BY_ID.containsKey(element.getParentB())) {
                    throw new IllegalStateException("Fusion " + element.getId() + " references an unknown parent");
                }
            }
        }
    }

    @Nullable
    public static Element get(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    @Nullable
    public static Element byIndex(int index) {
        return index >= 0 && index < BY_INDEX.size() ? BY_INDEX.get(index) : null;
    }

    public static Collection<Element> all() {
        return Collections.unmodifiableList(BY_INDEX);
    }

    public static List<Element> byTier(ElementTier tier) {
        return BY_TIER.getOrDefault(tier, List.of());
    }

    public static int size() {
        return BY_INDEX.size();
    }

    /** Finds the fusion result of two parents (order independent), or null. */
    @Nullable
    public static Element findFusion(String a, String b) {
        for (Element element : BY_INDEX) {
            if (!element.isFusion()) {
                continue;
            }
            String pa = element.getParentA();
            String pb = element.getParentB();
            if ((pa.equals(a) && pb.equals(b)) || (pa.equals(b) && pb.equals(a))) {
                return element;
            }
        }
        return null;
    }
}
