package com.placeholder.modid.elementalbg.trial;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.Mastery;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 0.24.0: the awakening trial. Pressing Awaken (or Enlighten / Transcend) on the Mastery tab offers the diamonds and
 * calls up the element's {@link ElementShadowEntity} a few steps ahead. Beat it within {@link #TIME_LIMIT} ticks to
 * rise one tier. The trial is lost when the player dies, leaves the {@link #ARENA_RADIUS}-block arena, changes
 * dimension, logs out or runs out of time; then the element can be tried again after one in-game day.
 * <p>State lives in the player's persistent data (tag {@link #KEY}), checked twice a second; no static maps.
 */
public final class AwakeningTrial {
    public static final String KEY = "elm_trial";
    public static final int TIME_LIMIT = 20 * 180;
    public static final double ARENA_RADIUS = 28.0D;
    public static final long RETRY_TICKS = 24000L;
    /** Ticks a player may spend outside the ring before the trial is lost. */
    public static final int OUTSIDE_TICKS = 100;

    private AwakeningTrial() {
    }

    // ------------------------------------------------------------------ start

    /**
     * Starts the trial for the next tier of an element. {@code free} (op command) skips mastery, diamonds and the
     * waiting day. Returns false and tells the player why when it can not start.
     */
    public static boolean start(ServerPlayer player, String elementId, boolean free) {
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        Element element = ElementRegistry.get(elementId);
        if (data == null || element == null) {
            return false;
        }
        if (active(player) != null || player.getPersistentData().contains(com.placeholder.modid.elementalbg.gate.GateDuel.KEY)
                || com.placeholder.modid.elementalbg.gate.GateRealm.isRealm(player.level())) {
            fail(player, Component.translatable("message." + ElementalBG.MODID + ".trial.busy"));
            return false;
        }
        int tier = data.getAwakenTier(elementId);
        long now = player.level().getGameTime();
        if (free) {
            if (!data.hasElement(elementId) || tier >= ElementalProgression.AWAKEN_MAX) {
                fail(player, Component.translatable("message." + ElementalBG.MODID + ".trial.max"));
                return false;
            }
        } else {
            Component why = Mastery.awakenBlocker(data, elementId, now);
            if (why != null) {
                fail(player, why);
                return false;
            }
        }
        ServerLevel level = player.serverLevel();
        ElementShadowEntity shadow = ElementalBGRegistries.ELEMENT_SHADOW.get().create(level);
        if (shadow == null) {
            return false;
        }
        if (!free && !data.trySpendDiamonds(Mastery.TIER_COST[tier])) {
            return false;
        }
        Vec3 at = spawnSpot(player);
        shadow.moveTo(at.x, at.y, at.z, player.getYRot() + 180.0F, 0.0F);
        shadow.setup(player, element, tier + 1);
        level.addFreshEntity(shadow);

        CompoundTag t = new CompoundTag();
        t.putString("el", elementId);
        t.putInt("tier", tier + 1);
        t.putUUID("shadow", shadow.getUUID());
        t.putLong("end", now + TIME_LIMIT);
        t.putDouble("cx", player.getX());
        t.putDouble("cy", player.getY());
        t.putDouble("cz", player.getZ());
        t.putString("dim", level.dimension().location().toString());
        player.getPersistentData().put(KEY, t);

        Spell ult = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
        if (ult != null) {
            SpellFx.send(level, ult, SpellFxPacket.FX_AURA_SCENE, shadow.position(), shadow.getYRot(), 0.0F, shadow.getId(), 0);
        }
        level.playSound(null, shadow.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.6F);
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.begin", name(element),
                tierName(tier + 1), TIME_LIMIT / 1200).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        ElementalProgressionCapability.syncFull(player);
        return true;
    }

    /** About 7 blocks ahead of the player, on the ground, never inside a wall. */
    private static Vec3 spawnSpot(ServerPlayer player) {
        Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        look = look.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
        Vec3 eye = player.getEyePosition();
        BlockHitResult wall = player.level().clip(new ClipContext(eye, eye.add(look.scale(7.0D)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 ahead = wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(7.0D)) : wall.getLocation().subtract(look.scale(1.0D));
        BlockHitResult ground = player.level().clip(new ClipContext(ahead, ahead.add(0.0D, -8.0D, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        return ground.getType() == HitResult.Type.MISS ? new Vec3(ahead.x, player.getY(), ahead.z) : ground.getLocation();
    }

    // ------------------------------------------------------------------ state

    @Nullable
    public static CompoundTag active(@Nullable ServerPlayer player) {
        if (player == null) {
            return null;
        }
        CompoundTag tag = player.getPersistentData();
        return tag.contains(KEY) ? tag.getCompound(KEY) : null;
    }

    /** True while this shadow is the live opponent of its owner's trial. */
    public static boolean ownsShadow(@Nullable ServerPlayer owner, ElementShadowEntity shadow) {
        CompoundTag t = active(owner);
        return t != null && owner.isAlive() && t.hasUUID("shadow") && t.getUUID("shadow").equals(shadow.getUUID());
    }

    // ------------------------------------------------------------------ results

    static void onShadowDown(ElementShadowEntity shadow) {
        UUID ownerId = shadow.getOwnerUuid();
        if (ownerId == null || !(shadow.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (!ownsShadow(owner, shadow)) {
            return;
        }
        CompoundTag t = active(owner);
        owner.getPersistentData().remove(KEY);
        Element element = ElementRegistry.get(t.getString("el"));
        ElementalProgression data = ElementalProgressionCapability.get(owner).orElse(null);
        if (element == null || data == null) {
            return;
        }
        int tier = Math.max(data.getAwakenTier(element.getId()) + 1, t.getInt("tier"));
        Mastery.grantTier(owner, data, element, Math.min(ElementalProgression.AWAKEN_MAX, tier));
        AwakenLooks.refresh(owner);
    }

    /** Ends the trial as lost: the shadow fades and the element waits one in-game day. */
    public static void lose(ServerPlayer player, String reasonKey) {
        CompoundTag t = active(player);
        if (t == null) {
            return;
        }
        player.getPersistentData().remove(KEY);
        if (t.hasUUID("shadow") && player.server != null) {
            for (ServerLevel level : player.server.getAllLevels()) {
                if (level.getEntity(t.getUUID("shadow")) instanceof ElementShadowEntity shadow) {
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, shadow.getX(), shadow.getY() + 1.0D,
                            shadow.getZ(), 30, 0.4D, 0.8D, 0.4D, 0.03D);
                    shadow.discard();
                    break;
                }
            }
        }
        Element element = ElementRegistry.get(t.getString("el"));
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (element == null || data == null) {
            return;
        }
        data.setTrialReadyTick(element.getId(), player.level().getGameTime() + RETRY_TICKS);
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.lost", name(element),
                Component.translatable("message." + ElementalBG.MODID + ".trial.reason." + reasonKey))
                .withStyle(ChatFormatting.RED));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        ElementalProgressionCapability.syncFull(player);
    }

    /** /elm trial reset: clears the trial and every waiting day (op, for tests). */
    public static void reset(ServerPlayer player) {
        if (active(player) != null) {
            lose(player, "cancel");
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            for (Element e : ElementRegistry.all()) {
                data.setTrialReadyTick(e.getId(), 0L);
            }
            ElementalProgressionCapability.syncFull(player);
        });
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        CompoundTag t = active(player);
        if (t == null) {
            return;
        }
        long now = player.level().getGameTime();
        if (!player.serverLevel().dimension().location().toString().equals(t.getString("dim"))) {
            lose(player, "left");
            return;
        }
        double dx = player.getX() - t.getDouble("cx");
        double dz = player.getZ() - t.getDouble("cz");
        double d2 = dx * dx + dz * dz;
        if (d2 > ARENA_RADIUS * ARENA_RADIUS) {
            // outside the ring: pulled back toward the centre; lost after 5 s outside or when far away (pearl, teleport)
            int out = t.getInt("out") + 10;
            t.putInt("out", out);
            if (out > OUTSIDE_TICKS || d2 > (ARENA_RADIUS + 16.0D) * (ARENA_RADIUS + 16.0D)) {
                lose(player, "left");
                return;
            }
            double d = Math.sqrt(d2);
            player.setDeltaMovement(-dx / d * 0.7D, 0.25D, -dz / d * 0.7D);
            player.hurtMarked = true;
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.outside",
                    (OUTSIDE_TICKS - out) / 20 + 1).withStyle(ChatFormatting.RED), true);
        } else if (t.contains("out")) {
            t.remove("out");
        }
        if (now > t.getLong("end")) {
            lose(player, "time");
            return;
        }
        if (!(t.hasUUID("shadow") && player.serverLevel().getEntity(t.getUUID("shadow")) instanceof ElementShadowEntity s
                && s.isAlive())) {
            lose(player, "gone");
            return;
        }
        long left = t.getLong("end") - now;
        if (left == 600 || left == 200) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.time_left", left / 20)
                    .withStyle(ChatFormatting.GOLD), true);
        } else if (d2 <= ARENA_RADIUS * ARENA_RADIUS && d2 > (ARENA_RADIUS - 5.0D) * (ARENA_RADIUS - 5.0D)) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.edge")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        if (player.tickCount % 20 == 0) {
            ringParticles(player, t);
        }
    }

    /** A thin ring of the arena edge, only around the player (8 points, server particles to that player). */
    private static void ringParticles(ServerPlayer player, CompoundTag t) {
        double cx = t.getDouble("cx");
        double cz = t.getDouble("cz");
        double a0 = Math.atan2(player.getZ() - cz, player.getX() - cx);
        for (int i = -4; i < 4; i++) {
            double a = a0 + i * 0.09D;
            double x = cx + Math.cos(a) * ARENA_RADIUS;
            double z = cz + Math.sin(a) * ARENA_RADIUS;
            player.serverLevel().sendParticles(player, net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, false, x,
                    player.getY() + 0.5D, z, 3, 0.05D, 0.6D, 0.05D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && active(player) != null) {
            lose(player, "death");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && active(player) != null) {
            lose(player, "logout");
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // a crash mid-trial leaves the tag behind (the shadow is never saved): count it as lost
        if (event.getEntity() instanceof ServerPlayer player && active(player) != null) {
            lose(player, "logout");
        }
    }

    // ------------------------------------------------------------------ text

    static Component name(Element element) {
        return Component.translatable("element." + ElementalBG.MODID + "." + element.getId())
                .withStyle(st -> st.withColor(element.getPrimaryColor()));
    }

    public static Component tierName(int tier) {
        return Component.translatable("awaken." + ElementalBG.MODID + ".tier." + tier);
    }

    private static void fail(ServerPlayer player, Component why) {
        player.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
        player.sendSystemMessage(why.copy().withStyle(ChatFormatting.RED));
    }
}
