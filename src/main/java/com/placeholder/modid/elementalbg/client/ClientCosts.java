package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.element.ElementTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Mirror of the server's cost settings (sent inside every full progression sync), so the GUI
 * shows the prices the server will actually charge. Not player data: one global mirror,
 * cleared on logout. Falls back to the local config until the first sync arrives.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientCosts {
    private static boolean received;
    private static int roll;
    private static int fusion;
    private static int[] unlock = new int[0];

    private ClientCosts() {
    }

    static void read(CompoundTag tag) {
        if (tag.isEmpty()) {
            return;
        }
        roll = tag.getInt("Roll");
        fusion = tag.getInt("Fusion");
        unlock = tag.getIntArray("Unlock");
        received = true;
    }

    static void clear() {
        received = false;
        unlock = new int[0];
    }

    public static int rollCost() {
        return received ? roll : ElementalBGConfig.ROLL_COST_DIAMONDS.get();
    }

    public static int fusionCost() {
        return received ? fusion : ElementalBGConfig.FUSION_COST_DIAMONDS.get();
    }

    public static int spellUnlockCost(int index, ElementTier tier) {
        if (!received) {
            return ElementalBGConfig.spellUnlockCost(index, tier);
        }
        int base = index >= 0 && index < unlock.length ? unlock[index] : (index == 5 ? 120 : 100);
        return Math.max(0, Math.round(base * tier.getCostMultiplier()));
    }

}
