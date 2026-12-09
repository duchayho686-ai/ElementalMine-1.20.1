package com.placeholder.modid.elementalbg.capability;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.SpellCaster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

/**
 * Forge-bus handlers of the progression capability. Registered explicitly in
 * {@code ElementalBGModule.bootstrap} (static methods).
 */
public final class ElementalProgressionEvents {
    /** Regen runs every REGEN_INTERVAL ticks, never every tick. */
    private static final int REGEN_INTERVAL = 4;
    /** Mana packets are considered every STATS_SYNC_INTERVAL ticks and only sent on change. */
    private static final int STATS_SYNC_INTERVAL = 8;
    private static final int PRUNE_INTERVAL = 200;

    private ElementalProgressionEvents() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(ElementalProgressionCapability.KEY, new ElementalProgressionCapability.Provider());
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        ElementalProgressionCapability.get(original).ifPresent(oldData ->
                ElementalProgressionCapability.get(event.getEntity()).ifPresent(newData ->
                        newData.copyFrom(oldData, event.isWasDeath())));
        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            data.setMaxMana(data.maxManaFor(ElementalBGConfig.BASE_MAX_MANA.get().floatValue()));
            data.rewardLevels(player.experienceLevel);
            PlayerStats.applyHealth(player, data);
            data.pruneCooldowns(player.level().getGameTime());
            if (!data.isStarterGranted() && ElementalBGConfig.GRANT_STARTER_ON_FIRST_JOIN.get()) {
                ProgressionActions.grantRandomStarter(player, data);
            }
        });
        ElementalProgressionCapability.syncFull(player);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ElementalProgressionCapability.get(player).ifPresent(data -> {
                PlayerStats.applyHealth(player, data);
                player.setHealth(player.getMaxHealth());
            });
            ElementalProgressionCapability.syncFull(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ElementalProgressionCapability.syncFull(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        // wind-ups are short (3-8 ticks): resolve them every tick, the rest stays throttled
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            if (data.isCharging()) {
                SpellCaster.tickCharge(player, data, player.level().getGameTime());
            }
            if (data.isChanneling()) {
                com.placeholder.modid.elementalbg.spell.MobilityChannel.tick(player, data, player.level().getGameTime());
            }
            // 0.22.0: a frost deck freezes water under the player's steps in combat mode
            com.placeholder.modid.elementalbg.spell.WorldReactions.frostWalk(player, data);
        });
        if (player.tickCount % REGEN_INTERVAL != 0) {
            return;
        }
        ElementalProgressionCapability.get(player).ifPresent(data -> {
            long gameTime = player.level().getGameTime();
            data.setMaxMana(data.maxManaFor(ElementalBGConfig.BASE_MAX_MANA.get().floatValue()));
            if (player.tickCount % com.placeholder.modid.elementalbg.spell.TerrainResonance.INTERVAL == 0) {
                // 0.20.0: terrain resonance of awakened deck elements (one cheap block scan a second)
                com.placeholder.modid.elementalbg.spell.TerrainResonance.tick(player, data);
            }
            if (player.tickCount % 20 == 0 && data.rewardLevels(player.experienceLevel) > 0) {
                PlayerStats.announcePoints(player, data);
                ElementalProgressionCapability.syncFull(player);
            } else if (player.tickCount % 60 == 0 && data.takeMasteryDirty()) {
                // 0.18.0: mastery xp reaches the client at most every 3 s (level-ups sync at once)
                ElementalProgressionCapability.syncFull(player);
            }
            data.regenerate(REGEN_INTERVAL / 20.0F, gameTime,
                    ElementalBGConfig.MANA_REGEN_PER_SECOND.get().floatValue(),
                    ElementalBGConfig.MANA_REGEN_DELAY_TICKS.get());
            data.recordHistory(player.level(), player.getX(), player.getY(), player.getZ(), player.getHealth(), gameTime);
            if (data.isAirJumpUsed() && player.onGround()) {
                data.setAirJumpUsed(false);
            }
            if (player.tickCount % STATS_SYNC_INTERVAL == 0 && data.needsStatsSync()) {
                ElementalProgressionCapability.syncStats(player, data);
            }
            if (player.tickCount % PRUNE_INTERVAL == 0) {
                data.pruneCooldowns(gameTime);
            }
        });
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || killer instanceof FakePlayer) {
            return;
        }
        boolean boss = victim.getType().is(Tags.EntityTypes.BOSSES);
        if (!boss && !(victim instanceof Enemy)) {
            return;
        }
        RandomSource random = victim.getRandom();
        int shards = 0;
        int diamonds = 0;
        if (boss) {
            shards = ElementalBGConfig.BOSS_SHARD_DROP.get();
            diamonds = ElementalBGConfig.BOSS_DIAMOND_DROP.get();
        } else {
            if (random.nextDouble() < ElementalBGConfig.SHARD_DROP_CHANCE.get()) {
                int min = ElementalBGConfig.SHARD_DROP_MIN.get();
                int max = Math.max(min, ElementalBGConfig.SHARD_DROP_MAX.get());
                shards = min + random.nextInt(max - min + 1);
            }
            if (victim.getMaxHealth() >= ElementalBGConfig.ELITE_MIN_MAX_HEALTH.get()
                    && random.nextDouble() < ElementalBGConfig.ELITE_DIAMOND_CHANCE.get()) {
                diamonds = 1;
            }
        }
        addDrop(event, victim, ElementalBGRegistries.ELEMENTAL_SHARD.get(), shards);
        addDrop(event, victim, ElementalBGRegistries.ELEMENTAL_DIAMOND.get(), diamonds);
    }

    private static void addDrop(LivingDropsEvent event, LivingEntity victim, Item item, int count) {
        int remaining = count;
        int maxStack = Math.max(1, new ItemStack(item).getMaxStackSize());
        while (remaining > 0) {
            int n = Math.min(maxStack, remaining);
            remaining -= n;
            ItemEntity drop = new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.5D, victim.getZ(),
                    new ItemStack(item, n));
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
    }
}
