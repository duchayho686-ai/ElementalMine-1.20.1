package com.placeholder.modid.elementalbg;

import com.placeholder.modid.elementalbg.element.ElementTier;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

public final class ElementalBGConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.DoubleValue BASE_MAX_MANA;
    public static final ForgeConfigSpec.DoubleValue MANA_REGEN_PER_SECOND;
    public static final ForgeConfigSpec.IntValue MANA_REGEN_DELAY_TICKS;

    public static final ForgeConfigSpec.DoubleValue SHARD_DROP_CHANCE;
    public static final ForgeConfigSpec.IntValue SHARD_DROP_MIN;
    public static final ForgeConfigSpec.IntValue SHARD_DROP_MAX;
    public static final ForgeConfigSpec.DoubleValue ELITE_DIAMOND_CHANCE;
    public static final ForgeConfigSpec.DoubleValue ELITE_MIN_MAX_HEALTH;
    public static final ForgeConfigSpec.IntValue BOSS_SHARD_DROP;
    public static final ForgeConfigSpec.IntValue BOSS_DIAMOND_DROP;

    public static final ForgeConfigSpec.BooleanValue GRANT_STARTER_ON_FIRST_JOIN;
    public static final ForgeConfigSpec.IntValue ROLL_COST_DIAMONDS;
    public static final ForgeConfigSpec.IntValue FUSION_COST_DIAMONDS;
    public static final ForgeConfigSpec.IntValue ROLL_WEIGHT_BASIC;
    public static final ForgeConfigSpec.IntValue ROLL_WEIGHT_RARE;
    public static final ForgeConfigSpec.IntValue ROLL_WEIGHT_SUPERIOR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> SPELL_UNLOCK_SHARD_COSTS;

    public static final ForgeConfigSpec.BooleanValue ALLOW_PLAYER_TEST_COMMANDS;
    public static final ForgeConfigSpec.DoubleValue CAST_WINDUP_SCALE;

    public static final ForgeConfigSpec.BooleanValue TERRAIN_EFFECTS;
    public static final ForgeConfigSpec.IntValue BLOCK_OPS_PER_TICK;
    public static final ForgeConfigSpec.IntValue BLOCK_RESTORES_PER_TICK;
    public static final ForgeConfigSpec.IntValue TERRAIN_RESTORE_SECONDS;
    public static final ForgeConfigSpec.IntValue MAX_QUEUED_BLOCK_OPS;
    public static final ForgeConfigSpec.BooleanValue USE_PHOTON;
    public static final ForgeConfigSpec.BooleanValue GATES_ENABLED;
    public static final ForgeConfigSpec.IntValue GATE_INTERVAL_MINUTES;
    public static final ForgeConfigSpec.IntValue GATE_LIFE_MINUTES;
    public static final ForgeConfigSpec.IntValue GATE_WARNING_MINUTES;
    public static final ForgeConfigSpec.IntValue GATES_MIN;
    public static final ForgeConfigSpec.IntValue GATES_MAX;
    public static final ForgeConfigSpec.IntValue GATE_DUEL_SECONDS;
    public static final ForgeConfigSpec.BooleanValue PHOTON_BLOOM;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Built-in mana pool (used by DefaultElementalBGHooks). 0.8.0: there is no stamina bar any more").push("stats");
        BASE_MAX_MANA = b.defineInRange("baseMaxMana", 100.0D, 1.0D, 10000.0D);
        MANA_REGEN_PER_SECOND = b.defineInRange("manaRegenPerSecond", 6.0D, 0.0D, 1000.0D);
        MANA_REGEN_DELAY_TICKS = b.comment("Ticks after spending mana before it regenerates")
                .defineInRange("manaRegenDelayTicks", 20, 0, 1200);
        b.pop();

        b.comment("Elemental Shard / Diamond drops").push("drops");
        SHARD_DROP_CHANCE = b.defineInRange("shardDropChance", 0.30D, 0.0D, 1.0D);
        SHARD_DROP_MIN = b.defineInRange("shardDropMin", 1, 0, 64);
        SHARD_DROP_MAX = b.defineInRange("shardDropMax", 3, 0, 64);
        ELITE_DIAMOND_CHANCE = b.comment("Chance that a hostile mob with at least eliteMinMaxHealth max health drops a diamond")
                .defineInRange("eliteDiamondChance", 0.08D, 0.0D, 1.0D);
        ELITE_MIN_MAX_HEALTH = b.defineInRange("eliteMinMaxHealth", 40.0D, 1.0D, 100000.0D);
        BOSS_SHARD_DROP = b.defineInRange("bossShardDrop", 24, 0, 640);
        BOSS_DIAMOND_DROP = b.defineInRange("bossDiamondDrop", 3, 0, 64);
        b.pop();

        b.comment("Progression costs").push("progression");
        GRANT_STARTER_ON_FIRST_JOIN = b.define("grantStarterOnFirstJoin", true);
        ROLL_COST_DIAMONDS = b.defineInRange("rollCostDiamonds", 3, 0, 1000);
        FUSION_COST_DIAMONDS = b.defineInRange("fusionCostDiamonds", 5, 0, 1000);
        ROLL_WEIGHT_BASIC = b.comment("Roll weight of Starter + Basic elements").defineInRange("rollWeightBasic", 60, 0, 1000);
        ROLL_WEIGHT_RARE = b.defineInRange("rollWeightRare", 30, 0, 1000);
        ROLL_WEIGHT_SUPERIOR = b.comment("Only non-fusion Superior elements can be rolled").defineInRange("rollWeightSuperior", 10, 0, 1000);
        SPELL_UNLOCK_SHARD_COSTS = b.comment("Base shard cost of spells 1..6 (multiplied by the element tier multiplier).",
                        "Spell 6 is the Ultra Ultimate (0.10.0); a list with only 5 values uses 120 for it")
                .defineList("spellUnlockShardCosts", List.of(0, 10, 20, 35, 75, 120), o -> o instanceof Integer i && i >= 0);
        b.pop();

        b.comment("Combat mode").push("combat");
        ALLOW_PLAYER_TEST_COMMANDS = b.comment("Let non-op players use /elm unlockall, /elm element, /elm refill and /elm resetcd (testing)")
                .define("allowPlayerTestCommands", false);
        CAST_WINDUP_SCALE = b.comment("Multiplier of the short wind-up (charge VFX) of non-ultimate spells.",
                        "Base: projectile 6, beam 7, area 8, mobility 3, shield 5 ticks. 0 = cast instantly.")
                .defineInRange("castWindupScale", 1.0D, 0.0D, 3.0D);
        b.pop();

        b.comment("Temporary terrain (craters, walls, pillars). Every change is queued, applied in batches with",
                "flag 2 (UPDATE_CLIENTS) and restored later; pending restores survive restarts (SavedData).").push("terrain");
        TERRAIN_EFFECTS = b.define("terrainEffects", true);
        BLOCK_OPS_PER_TICK = b.comment("Block changes applied per level tick").defineInRange("blockOpsPerTick", 96, 1, 4096);
        BLOCK_RESTORES_PER_TICK = b.comment("Blocks restored per restore pass (every 10 ticks)")
                .defineInRange("blockRestoresPerPass", 128, 1, 8192);
        TERRAIN_RESTORE_SECONDS = b.comment("Default lifetime of craters before they are restored")
                .defineInRange("terrainRestoreSeconds", 30, 1, 3600);
        MAX_QUEUED_BLOCK_OPS = b.comment("Hard cap of queued block changes per dimension (extra changes are dropped)")
                .defineInRange("maxQueuedBlockOps", 20000, 100, 1000000);
        b.pop();

        b.comment("0.25.0 element gates: round portals open near every player in the Overworld; inside, a duel with",
                "yourself wielding the gate's element in its own realm. Win = you own that element").push("gates");
        GATES_ENABLED = b.define("gatesEnabled", true);
        GATE_INTERVAL_MINUTES = b.comment("Minutes between two waves of gates").defineInRange("gateIntervalMinutes", 10, 1, 240);
        GATE_LIFE_MINUTES = b.comment("Minutes a gate stays open").defineInRange("gateLifeMinutes", 10, 1, 240);
        GATE_WARNING_MINUTES = b.comment("Minutes before a wave when the anonymous warning is shown (0 = no warning)")
                .defineInRange("gateWarningMinutes", 5, 0, 60);
        GATES_MIN = b.comment("Gates per player per wave (random between min and max)").defineInRange("gatesMin", 2, 1, 6);
        GATES_MAX = b.defineInRange("gatesMax", 3, 1, 6);
        GATE_DUEL_SECONDS = b.comment("Time limit of a gate duel").defineInRange("gateDuelSeconds", 180, 30, 1200);
        b.pop();

        b.comment("0.8.0 client VFX (read by the client only)").push("vfx");
        USE_PHOTON = b.comment("Element particles rendered by Photon (glowing emitters with bloom).",
                        "false = the older Lodestone particles")
                .define("usePhoton", true);
        PHOTON_BLOOM = b.comment("Bloom glow on Photon particles. Turn off on very weak GPUs or if a shader pack",
                        "already adds bloom")
                .define("photonBloom", true);
        b.pop();

        SPEC = b.build();
    }

    private ElementalBGConfig() {
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, ElementalBG.MODID + "-common.toml");
    }

    /** Server costs mirrored to the client GUI with every full sync (COMMON config is not synced by Forge). */
    public static net.minecraft.nbt.CompoundTag writeCostsTag() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("Roll", ROLL_COST_DIAMONDS.get());
        tag.putInt("Fusion", FUSION_COST_DIAMONDS.get());
        List<? extends Integer> costs = SPELL_UNLOCK_SHARD_COSTS.get();
        int[] base = new int[6];
        for (int i = 0; i < base.length; i++) {
            base[i] = baseUnlockCost(costs, i);
        }
        tag.putIntArray("Unlock", base);
        return tag;
    }

    public static int spellUnlockCost(int spellIndex, ElementTier tier) {
        List<? extends Integer> costs = SPELL_UNLOCK_SHARD_COSTS.get();
        return Math.max(0, Math.round(baseUnlockCost(costs, spellIndex) * tier.getCostMultiplier()));
    }

    private static int baseUnlockCost(List<? extends Integer> costs, int spellIndex) {
        if (spellIndex >= 0 && spellIndex < costs.size()) {
            return costs.get(spellIndex);
        }
        return spellIndex == 5 ? 120 : 100;
    }
}
