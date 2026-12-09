package com.placeholder.modid.elementalbg.capability;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SyncProgressionPacket;
import com.placeholder.modid.elementalbg.network.SyncStatsPacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Capability token, provider and sync helpers for {@link ElementalProgression}.
 */
public final class ElementalProgressionCapability {
    public static final Capability<ElementalProgression> PROGRESSION = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final ResourceLocation KEY = ElementalBG.id("progression");

    private ElementalProgressionCapability() {
    }

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(ElementalProgression.class);
    }

    public static Optional<ElementalProgression> get(Player player) {
        return player.getCapability(PROGRESSION).resolve();
    }

    /** Full state (elements, deck, wallet, cooldowns). Send only on change, never per tick. */
    public static void syncFull(ServerPlayer player) {
        get(player).ifPresent(data -> {
            CompoundTag tag = data.writeSyncTag(player.level().getGameTime());
            tag.put("Costs", ElementalBGConfig.writeCostsTag());
            ElementalBGNetwork.sendToPlayer(player, new SyncProgressionPacket(tag));
            ElementalBGNetwork.sendToPlayer(player, new SyncStatsPacket(data.getMana(), data.getMaxMana()));
            data.markStatsSynced();
        });
    }

    /** 8-byte mana packet. */
    public static void syncStats(ServerPlayer player, ElementalProgression data) {
        ElementalBGNetwork.sendToPlayer(player, new SyncStatsPacket(data.getMana(), data.getMaxMana()));
        data.markStatsSynced();
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final ElementalProgression data = new ElementalProgression();
        private final LazyOptional<ElementalProgression> optional = LazyOptional.of(() -> data);

        @Nonnull
        @Override
        public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
            return PROGRESSION.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            data.load(tag);
        }
    }
}
