package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.RealmEnvPacket;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.trial.AwakeningTrial;
import com.placeholder.modid.elementalbg.trial.ElementShadowEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.UUID;

/**
 * 0.25.0: the duel behind an element gate. Entering a gate builds an island of the element's nature in the gate realm
 * and takes the player there; after a short intro the player's own Element Shadow appears wielding the gate's element
 * (power by rarity: Starter / Basic tier 1, Fusion / Rare tier 2, Superior tier 3). Win: the player owns the element
 * (already owned: diamonds and shards) and the gate closes. Lose (health would reach 0, fall off the island, time out,
 * log out): the player is sent back unharmed (no death, no item loss) and can not enter that gate again.
 * <p>State: persistent data {@link #KEY} (duel) and {@link #RET} (where to go back), checked every tick only while set.
 */
public final class GateDuel {
    public static final String KEY = "elm_gate";
    public static final String RET = "elm_gate_ret";
    private static final int INTRO = 50;

    private GateDuel() {
    }

    // ------------------------------------------------------------------ enter

    public static void enter(ServerPlayer player, ElementGateEntity gate) {
        CompoundTag pd = player.getPersistentData();
        if (pd.contains(KEY) || GateRealm.isRealm(player.level())) {
            return;
        }
        long now = player.level().getGameTime();
        if (AwakeningTrial.active(player) != null || gate.hasLost(player.getUUID())) {
            if (now >= pd.getLong("elm_gate_msg")) {
                pd.putLong("elm_gate_msg", now + 60);
                player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID
                        + (gate.hasLost(player.getUUID()) ? ".gate.lost_here" : ".trial.busy")).withStyle(ChatFormatting.RED), true);
            }
            return;
        }
        ServerLevel realm = GateRealm.level(player.server);
        if (realm == null) {
            return;
        }
        Element element = gate.getElement();
        int slot = GateRealm.open(realm, ElementNature.of(element.getId()));
        if (slot < 0) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.full")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        CompoundTag ret = new CompoundTag();
        ret.putString("dim", player.level().dimension().location().toString());
        ret.putDouble("x", player.getX());
        ret.putDouble("y", player.getY());
        ret.putDouble("z", player.getZ());
        ret.putFloat("yaw", player.getYRot());
        // step back out of the ring so nobody walks straight in again
        var back = player.position().subtract(gate.center()).multiply(1.0D, 0.0D, 1.0D);
        if (back.lengthSqr() > 1.0E-4D) {
            back = back.normalize().scale(2.5D);
            ret.putDouble("x", player.getX() + back.x);
            ret.putDouble("z", player.getZ() + back.z);
        }
        pd.put(RET, ret);

        long rnow = realm.getGameTime();
        CompoundTag t = new CompoundTag();
        t.putString("el", element.getId());
        t.putInt("slot", slot);
        t.putUUID("gate", gate.getUUID());
        t.putLong("spawn", rnow + INTRO);
        t.putLong("end", rnow + INTRO + ElementalBGConfig.GATE_DUEL_SECONDS.get() * 20L);
        t.putLong("hn", rnow + INTRO + 120);
        pd.put(KEY, t);

        BlockPos c = GateRealm.center(slot);
        player.stopRiding();
        player.teleportTo(realm, c.getX() + 0.5D, c.getY() + 1.0D, c.getZ() - 7.5D, 0.0F, 0.0F);
        player.fallDistance = 0.0F;
        player.clearFire();
        ElementalBGNetwork.sendToPlayer(player, new RealmEnvPacket(element.getNetworkIndex()));
        realm.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.4F, 1.6F);
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.enter", name(element),
                ElementalBGConfig.GATE_DUEL_SECONDS.get() / 60).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag pd = player.getPersistentData();
        if (!pd.contains(KEY)) {
            if (pd.contains(RET) && GateRealm.isRealm(player.level()) && player.tickCount % 20 == 0) {
                exit(player); // stray in the realm without a duel (crash, relog): send back
            }
            return;
        }
        CompoundTag t = pd.getCompound(KEY);
        if (!GateRealm.isRealm(player.level())) {
            lose(player, "left");
            return;
        }
        ServerLevel realm = player.serverLevel();
        long now = realm.getGameTime();
        if (t.getLong("back") > 0) {
            if (now >= t.getLong("back")) {
                finish(player, t);
            }
            return;
        }
        BlockPos c = GateRealm.center(t.getInt("slot"));
        Element element = ElementRegistry.get(t.getString("el"));
        if (element == null) {
            lose(player, "gone");
            return;
        }
        if (!t.hasUUID("shadow")) {
            if (now >= t.getLong("spawn")) {
                spawnShadow(player, realm, t, element, c);
            } else if (now == t.getLong("spawn") - INTRO + 5) {
                player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.intro")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
            return;
        }
        if (player.getY() < c.getY() - 8) {
            lose(player, "fell");
            return;
        }
        if (now > t.getLong("end")) {
            lose(player, "time");
            return;
        }
        if (player.tickCount % 10 == 0 && !(realm.getEntity(t.getUUID("shadow")) instanceof ElementShadowEntity s && s.isAlive())) {
            lose(player, "gone");
            return;
        }
        long left = t.getLong("end") - now;
        if (left == 1200 || left == 600 || left == 200) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".trial.time_left", left / 20)
                    .withStyle(ChatFormatting.GOLD), true);
        }
        GateHazards.tick(player, t, ElementNature.of(element.getId()), c, now);
    }

    private static void spawnShadow(ServerPlayer player, ServerLevel realm, CompoundTag t, Element element, BlockPos c) {
        ElementShadowEntity shadow = ElementalBGRegistries.ELEMENT_SHADOW.get().create(realm);
        if (shadow == null) {
            lose(player, "gone");
            return;
        }
        shadow.moveTo(c.getX() + 0.5D, c.getY() + 1.0D, c.getZ() + 8.5D, 180.0F, 0.0F);
        shadow.setGateMode(true);
        shadow.setup(player, element, tierFor(element));
        realm.addFreshEntity(shadow);
        t.putUUID("shadow", shadow.getUUID());
        Spell ult = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
        if (ult != null) {
            SpellFx.send(realm, ult, SpellFxPacket.FX_AURA_SCENE, shadow.position(), 180.0F, 0.0F, shadow.getId(), 0);
        }
        realm.playSound(null, shadow.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5F, 1.7F);
        player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.fight", name(element))
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
    }

    /** Duel power of a gate element by rarity (1..3; health also grows with rarity inside the shadow). */
    public static int tierFor(Element element) {
        return switch (element.getTier()) {
            case STARTER, BASIC -> 1;
            case COMMON_FUSION, RARE -> 2;
            case SUPERIOR -> 3;
        };
    }

    // ------------------------------------------------------------------ results

    public static boolean ownsShadow(@Nullable ServerPlayer owner, ElementShadowEntity shadow) {
        if (owner == null || !owner.isAlive()) {
            return false;
        }
        CompoundTag pd = owner.getPersistentData();
        if (!pd.contains(KEY)) {
            return false;
        }
        CompoundTag t = pd.getCompound(KEY);
        return t.hasUUID("shadow") && t.getUUID("shadow").equals(shadow.getUUID()) && t.getLong("back") == 0;
    }

    public static void onShadowDown(ElementShadowEntity shadow) {
        UUID ownerId = shadow.getOwnerUuid();
        if (ownerId == null || !(shadow.level() instanceof ServerLevel realm)) {
            return;
        }
        ServerPlayer owner = realm.getServer().getPlayerList().getPlayer(ownerId);
        if (!ownsShadow(owner, shadow)) {
            return;
        }
        CompoundTag t = owner.getPersistentData().getCompound(KEY);
        Element element = ElementRegistry.get(t.getString("el"));
        ElementalProgression data = ElementalProgressionCapability.get(owner).orElse(null);
        if (element == null || data == null) {
            return;
        }
        if (!data.hasElement(element.getId())) {
            data.unlockElement(element.getId());
            data.unlockSpell(element.getId(), 0);
            owner.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.won", name(element))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            data.addDiamonds(3);
            data.addShards(30);
            owner.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.won_owned", name(element), 3, 30)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        ElementalProgressionCapability.syncFull(owner);
        Spell ult = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
        if (ult != null) {
            SpellFx.send(realm, ult, SpellFxPacket.FX_ULTIMATE_RELEASE, owner.position(), owner.getYRot(), 0.0F, owner.getId(), 0);
        }
        realm.playSound(null, owner.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        t.putBoolean("won", true);
        t.putLong("back", realm.getGameTime() + 80);
        ElementGateEntity gate = findGate(owner.server, t);
        if (gate != null) {
            gate.collapse();
        }
    }

    /** Ends the duel as lost: the shadow fades, the player is sent back and can not use that gate again. */
    public static void lose(ServerPlayer player, String reason) {
        CompoundTag pd = player.getPersistentData();
        if (!pd.contains(KEY)) {
            return;
        }
        CompoundTag t = pd.getCompound(KEY);
        ElementGateEntity gate = findGate(player.server, t);
        if (gate != null) {
            gate.markLost(player.getUUID());
        }
        discardShadow(player, t);
        Element element = ElementRegistry.get(t.getString("el"));
        if (element != null) {
            player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.lost", name(element),
                    Component.translatable("message." + ElementalBG.MODID + ".gate.reason." + reason)).withStyle(ChatFormatting.RED));
        }
        heal(player);
        finish(player, t);
    }

    private static void finish(ServerPlayer player, CompoundTag t) {
        player.getPersistentData().remove(KEY);
        GateRealm.release(player.server, t.getInt("slot"));
        exit(player);
    }

    private static void discardShadow(ServerPlayer player, CompoundTag t) {
        ServerLevel realm = GateRealm.level(player.server);
        if (realm != null && t.hasUUID("shadow") && realm.getEntity(t.getUUID("shadow")) instanceof ElementShadowEntity s) {
            realm.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1.0D, s.getZ(), 30,
                    0.4D, 0.8D, 0.4D, 0.03D);
            s.discard();
        }
    }

    private static void heal(ServerPlayer player) {
        for (MobEffectInstance e : new ArrayList<>(player.getActiveEffects())) {
            if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                player.removeEffect(e.getEffect());
            }
        }
        player.clearFire();
        player.setTicksFrozen(0);
        if (player.getHealth() < 6.0F) {
            player.setHealth(6.0F);
        }
    }

    /** Sends the player back where they entered (or to the world spawn). */
    public static void exit(ServerPlayer player) {
        CompoundTag pd = player.getPersistentData();
        CompoundTag ret = pd.getCompound(RET);
        pd.remove(RET);
        ServerLevel to = null;
        if (ret.contains("dim")) {
            ResourceLocation id = ResourceLocation.tryParse(ret.getString("dim"));
            if (id != null) {
                to = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            }
        }
        double x;
        double y;
        double z;
        float yaw;
        if (to == null || GateRealm.isRealm(to)) {
            to = player.server.overworld();
            BlockPos s = to.getSharedSpawnPos();
            x = s.getX() + 0.5D;
            y = s.getY();
            z = s.getZ() + 0.5D;
            yaw = 0.0F;
        } else {
            x = ret.getDouble("x");
            y = ret.getDouble("y");
            z = ret.getDouble("z");
            yaw = ret.getFloat("yaw");
        }
        player.fallDistance = 0.0F;
        player.teleportTo(to, x, y, z, yaw, 0.0F);
        player.fallDistance = 0.0F;
        ElementalBGNetwork.sendToPlayer(player, new RealmEnvPacket(-1));
    }

    @Nullable
    private static ElementGateEntity findGate(MinecraftServer server, CompoundTag t) {
        if (!t.hasUUID("gate")) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(t.getUUID("gate")) instanceof ElementGateEntity g) {
                return g;
            }
        }
        return null;
    }

    static Component name(Element element) {
        return Component.translatable("element." + ElementalBG.MODID + "." + element.getId())
                .withStyle(st -> st.withColor(element.getPrimaryColor()));
    }

    // ------------------------------------------------------------------ events

    /** The realm's floor is decoration: magma blocks do not burn feet there (the hazards are the realm's own damage). */
    @SubscribeEvent
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide && GateRealm.isRealm(event.getEntity().level())
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR)) {
            event.setCanceled(true);
        }
    }

    /** Most damage a duelling player can take per second, by shadow tier (after armour; spells, burning and hazards together). */
    private static final float[] DUEL_DPS_CAP = {0.0F, 1.2F, 1.7F, 2.2F};

    /**
     * Duels (gate and awakening trial) cap the damage a player takes per second. Spell hits reset invulnerability so
     * that streams can tick, and with burning on top a fire stream could take a full health bar in 4 seconds.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void onDuelDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag pd = player.getPersistentData();
        int tier;
        if (pd.contains(KEY)) {
            Element e = ElementRegistry.get(pd.getCompound(KEY).getString("el"));
            tier = e == null ? 1 : tierFor(e);
        } else {
            CompoundTag trial = AwakeningTrial.active(player);
            if (trial == null) {
                return;
            }
            tier = Mth.clamp(trial.getInt("tier"), 1, 3);
        }
        long now = player.level().getGameTime();
        if (now - pd.getLong("elm_dmg_t") >= 20) {
            pd.putLong("elm_dmg_t", now);
            pd.putFloat("elm_dmg_s", 0.0F);
        }
        float used = pd.getFloat("elm_dmg_s");
        float amount = Math.min(event.getAmount(), Math.max(0.0F, DUEL_DPS_CAP[tier] - used));
        if (amount <= 0.0F) {
            event.setCanceled(true);
            return;
        }
        pd.putFloat("elm_dmg_s", used + amount);
        event.setAmount(amount);
    }

    /** Gate duellists take 40% knockback (vanilla hit knockback included), so a spell stream cannot sweep them off the island. */
    @SubscribeEvent
    public static void onKnockback(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().contains(KEY)) {
            event.setStrength(event.getStrength() * 0.4F);
        }
    }

    /**
     * Edge guard: near the island's rim, a push that the server gave this tick (spells, zones, knockback) loses its
     * outward part, so the shadow cannot sweep a player into the void. Walking off is still possible: the player's own
     * movement is never marked by the server.
     */
    @SubscribeEvent
    public static void onRealmTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || !GateRealm.isRealm(event.level)) {
            return;
        }
        for (net.minecraft.world.entity.player.Player p : event.level.players()) {
            if (!p.hurtMarked || !p.getPersistentData().contains(KEY)) {
                continue;
            }
            BlockPos c = GateRealm.center(p.getPersistentData().getCompound(KEY).getInt("slot"));
            double ox = p.getX() - (c.getX() + 0.5D);
            double oz = p.getZ() - (c.getZ() + 0.5D);
            double d = Math.sqrt(ox * ox + oz * oz);
            if (d < ArenaBuilder.RADIUS - 6 || d < 1.0E-3D) {
                continue;
            }
            net.minecraft.world.phys.Vec3 v = p.getDeltaMovement();
            double out = (v.x * ox + v.z * oz) / d;
            if (out > 0.0D) {
                double k = d > ArenaBuilder.RADIUS - 3 ? 1.6D : 1.0D;
                p.setDeltaMovement(v.x - ox / d * out * k, Math.min(v.y, 0.4D), v.z - oz / d * out * k);
            }
        }
    }


    /** Nobody dies in the realm: a fatal blow ends the duel as lost instead. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && GateRealm.isRealm(player.level())) {
            event.setCanceled(true);
            player.setHealth(1.0F);
            if (player.getPersistentData().contains(KEY)) {
                lose(player, "defeat");
            } else {
                heal(player);
                exit(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().contains(KEY)) {
            CompoundTag t = player.getPersistentData().getCompound(KEY);
            ElementGateEntity gate = findGate(player.server, t);
            if (gate != null) {
                gate.markLost(player.getUUID());
            }
            discardShadow(player, t);
            GateRealm.release(player.server, t.getInt("slot"));
            player.getPersistentData().remove(KEY); // RET stays: the next login sends the player back
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().remove(KEY);
            if (GateRealm.isRealm(player.level())) {
                heal(player);
                exit(player);
            }
        }
    }

    /** The islands are not for building: survival players can not break or place blocks in the realm. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level l && GateRealm.isRealm(l) && !event.getPlayer().isCreative()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level l && GateRealm.isRealm(l) && event.getEntity() instanceof Player p && !p.isCreative()) {
            event.setCanceled(true);
        }
    }
}
