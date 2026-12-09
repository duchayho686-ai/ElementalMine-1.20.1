package com.placeholder.modid.elementalbg.explore;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * 0.19.0: the altar of a temple. Remembers its element, the guardian it woke (while that one lives the altar
 * stays quiet) and when it may be used again (one Minecraft day after a summon).
 */
public class AltarBlockEntity extends BlockEntity {
    public static final long COOLDOWN = 24000L;
    private String element = "fire";
    private long readyAt;
    private UUID guardian;

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(ElementalBGRegistries.ALTAR_BLOCK_ENTITY.get(), pos, state);
    }

    public String getElementId() {
        return element;
    }

    public Element getElement() {
        Element e = ElementRegistry.get(element);
        return e != null ? e : ElementRegistry.get("fire");
    }

    public void setElement(String id) {
        this.element = ElementRegistry.get(id) != null ? id : "fire";
        setChanged();
    }

    /** Right click on the server: wake the guardian, or tell the player why not. */
    public void activate(ServerLevel level, Player player) {
        Component name = Component.translatable("element." + ElementalBG.MODID + "." + element)
                .withStyle(st -> st.withColor(getElement().getPrimaryColor()));
        if (guardian != null) {
            Entity e = level.getEntity(guardian);
            if (e != null && e.isAlive()) {
                player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".altar.busy", name)
                        .withStyle(ChatFormatting.RED), true);
                return;
            }
            guardian = null;
        }
        long now = level.getGameTime();
        if (now < readyAt && !player.getAbilities().instabuild) {
            long min = Math.max(1L, (readyAt - now + 1199L) / 1200L);
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".altar.resting", name, min)
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BlockPos at = worldPosition.above();
        GuardianEntity g = ElementalBGRegistries.GUARDIAN.get().create(level);
        if (g == null) {
            return;
        }
        g.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, player.getYRot() + 180.0F, 0.0F);
        g.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.TRIGGERED, null, null);
        g.setElement(element);
        g.setTarget(player);
        level.addFreshEntity(g);
        guardian = g.getUUID();
        readyAt = now + COOLDOWN;
        setChanged();
        Spell ult = SpellRegistry.get(getElement(), ElementalProgression.ULTIMATE_INDEX);
        if (ult != null) {
            SpellFx.send(level, ult, SpellFxPacket.FX_STRIKE, Vec3.atBottomCenterOf(at), 0.0F, 0.0F, g.getId(), 1);
        }
        level.playSound(null, at, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8F, 1.3F);
        for (Player p : level.players()) {
            if (p.distanceToSqr(Vec3.atCenterOf(at)) < 48.0D * 48.0D) {
                p.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".altar.awaken", name)
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Element", element);
        tag.putLong("ReadyAt", readyAt);
        if (guardian != null) {
            tag.putUUID("Guardian", guardian);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Element")) {
            element = ElementRegistry.get(tag.getString("Element")) != null ? tag.getString("Element") : "fire";
        }
        readyAt = tag.getLong("ReadyAt");
        guardian = tag.hasUUID("Guardian") ? tag.getUUID("Guardian") : null;
    }

    /** Clients only need the element (altar sparks). */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Element", element);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
