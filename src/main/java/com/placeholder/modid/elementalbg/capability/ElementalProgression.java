package com.placeholder.modid.elementalbg.capability;

import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import com.placeholder.modid.elementalbg.spell.SpellRef;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Per-player progression state (attached as a Forge capability, never kept in a static map):
 * unlocked elements + per-element spell masks, the 6-slot deck, wallet, mana, stats (0.10.0),
 * spell cooldowns and combat mode.
 */
public final class ElementalProgression {
    public static final int DECK_SIZE = 6;
    public static final int SPELLS_PER_ELEMENT = 6;
    public static final int ULTIMATE_INDEX = 4;
    /** 0.10.0: 6th skill of every element. */
    public static final int ULTRA_INDEX = 5;

    // ------------------------------------------------------------------ 0.10.0 stats
    public static final int STAT_MANA = 0;
    public static final int STAT_POWER = 1;
    public static final int STAT_HP = 2;
    public static final int STAT_RECOVERY = 3;
    public static final int STAT_COUNT = 4;
    public static final int MAX_STAT_LEVEL = 50;
    public static final int POINTS_PER_LEVEL = 2;
    public static final float MANA_PER_POINT = 10.0F;
    public static final float POWER_PER_POINT = 0.03F;
    public static final float HP_PER_POINT = 2.0F;
    public static final float RECOVERY_PER_POINT = 0.12F;
    private static final int FULL_MASK = (1 << SPELLS_PER_ELEMENT) - 1;
    private static final float STATS_SYNC_EPSILON = 0.5F;

    /** elementId -> bitmask of unlocked spells. Presence of the key = element unlocked. */
    private final LinkedHashMap<String, Integer> elements = new LinkedHashMap<>();
    private final String[] deck = new String[DECK_SIZE];
    /** spellId -> absolute game time at which the cooldown ends. */
    private final HashMap<String, Long> cooldownEnds = new HashMap<>();

    private int shards;
    private int diamonds;
    private float mana = 100.0F;
    private float maxMana = 100.0F;
    private boolean combatMode;
    private boolean starterGranted;
    /** Phép trượng đang chọn trên bảng chọn nguyên tố (phím R dùng phép này). */
    private int selectedStaff;
    private final int[] stats = new int[STAT_COUNT];
    /**
     * 0.18.0 element mastery: element id -> {xp, perk choices (2 bits per tier), awakening tier, trial ready tick}.
     * 0.24.0: index 2 holds the awakening tier 0..3 (old saves stored 0/1, which reads as tier 1), index 3 the game
     * tick from which the awakening trial of that element may be tried again after a loss.
     */
    private final Map<String, int[]> mastery = new HashMap<>();
    private boolean masteryDirty;
    private int statPoints;
    /** Highest vanilla XP level that already paid out stat points (losing levels never pays twice). */
    private int rewardedLevel;
    /** 0.26.0: element whose Domain key 7 opens ("" = pick automatically). */
    private String domainElement = "";

    // transient (not saved)
    private long lastManaUse;
    private float syncedMana = Float.NaN;
    private float syncedMaxMana = Float.NaN;
    // transient combat state (server side, reset on relog/respawn on purpose)
    private String chargingSpell = "";
    private long chargeEndTick;
    private long shieldEndTick;
    private float shieldPool;
    private float shieldReflect;
    private long noFallUntilTick;
    private String pendingSlam = "";
    private boolean airJumpUsed;

    public ElementalProgression() {
        Arrays.fill(deck, "");
    }

    // ------------------------------------------------------------------ elements & spells

    public boolean hasElement(String elementId) {
        return elements.containsKey(elementId);
    }

    /** @return true if the element was newly unlocked */
    public boolean unlockElement(String elementId) {
        if (ElementRegistry.get(elementId) == null || elements.containsKey(elementId)) {
            return false;
        }
        elements.put(elementId, 0);
        return true;
    }

    public Set<String> getUnlockedElements() {
        return Collections.unmodifiableSet(elements.keySet());
    }

    public int getSpellMask(String elementId) {
        return elements.getOrDefault(elementId, 0);
    }

    public boolean isSpellUnlocked(String elementId, int index) {
        if (index < 0 || index >= SPELLS_PER_ELEMENT) {
            return false;
        }
        return (getSpellMask(elementId) & (1 << index)) != 0;
    }

    public boolean isSpellUnlocked(String spellKey) {
        SpellRef ref = SpellRef.parse(spellKey);
        return ref != null && isSpellUnlocked(ref.element().getId(), ref.index());
    }

    /** @return true if newly unlocked (element must already be owned) */
    public boolean unlockSpell(String elementId, int index) {
        if (index < 0 || index >= SPELLS_PER_ELEMENT || !elements.containsKey(elementId)) {
            return false;
        }
        int mask = elements.get(elementId);
        int bit = 1 << index;
        if ((mask & bit) != 0) {
            return false;
        }
        elements.put(elementId, mask | bit);
        return true;
    }

    public void unlockAllSpells(String elementId) {
        if (elements.containsKey(elementId)) {
            elements.put(elementId, FULL_MASK);
        }
    }

    // ------------------------------------------------------------------ deck

    public String getDeckSlot(int slot) {
        return slot >= 0 && slot < DECK_SIZE ? deck[slot] : "";
    }

    public String[] getDeck() {
        return Arrays.copyOf(deck, DECK_SIZE);
    }

    /**
     * Puts a spell in a slot. If the spell already sits in another slot, the two slots are
     * swapped so a spell never appears twice. Caller validates that the spell is unlocked.
     */
    public boolean setDeckSlot(int slot, String spellKey) {
        if (slot < 0 || slot >= DECK_SIZE) {
            return false;
        }
        String value = spellKey == null ? "" : spellKey;
        if (!value.isEmpty()) {
            for (int i = 0; i < DECK_SIZE; i++) {
                if (i != slot && deck[i].equals(value)) {
                    deck[i] = deck[slot];
                    break;
                }
            }
        }
        deck[slot] = value;
        return true;
    }

    // ------------------------------------------------------------------ wallet

    public int getShards() {
        return shards;
    }

    public int getDiamonds() {
        return diamonds;
    }

    public void addShards(int amount) {
        shards = clampAdd(shards, amount);
    }

    public void addDiamonds(int amount) {
        diamonds = clampAdd(diamonds, amount);
    }

    public boolean trySpendShards(int amount) {
        if (amount < 0 || shards < amount) {
            return false;
        }
        shards -= amount;
        return true;
    }

    public boolean trySpendDiamonds(int amount) {
        if (amount < 0 || diamonds < amount) {
            return false;
        }
        diamonds -= amount;
        return true;
    }

    private static int clampAdd(int current, int amount) {
        long value = (long) current + amount;
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    // ------------------------------------------------------------------ mana

    public float getMana() {
        return mana;
    }

    public float getMaxMana() {
        return maxMana;
    }

    public void setMaxMana(float newMaxMana) {
        maxMana = Math.max(1.0F, newMaxMana);
        mana = Math.min(mana, maxMana);
    }

    public boolean tryConsumeMana(float amount, long gameTime) {
        if (amount <= 0.0F) {
            return true;
        }
        if (mana < amount) {
            return false;
        }
        mana -= amount;
        lastManaUse = gameTime;
        return true;
    }

    /** 0.11.0: mana gained from a drain (spirit). */
    public void gainMana(float amount) {
        if (amount > 0.0F) {
            mana = Math.min(maxMana, mana + amount);
        }
    }

    public void refill() {
        mana = maxMana;
    }

    /**
     * Regenerates mana. Called from a throttled server tick (every 4 ticks).
     */
    public void regenerate(float seconds, long gameTime, float manaPerSecond, int manaDelay) {
        if (mana < maxMana && gameTime - lastManaUse >= manaDelay) {
            mana = Math.min(maxMana, mana + manaPerSecond * recoveryMultiplier() * seconds);
        }
    }

    /** Client side: applies a stats packet. */
    public void applyStats(float newMana, float newMaxMana) {
        maxMana = Math.max(1.0F, newMaxMana);
        mana = Math.max(0.0F, Math.min(maxMana, newMana));
    }

    public boolean needsStatsSync() {
        return Float.isNaN(syncedMana)
                || Math.abs(mana - syncedMana) >= STATS_SYNC_EPSILON
                || maxMana != syncedMaxMana
                || (mana == maxMana && syncedMana != maxMana);
    }

    public void markStatsSynced() {
        syncedMana = mana;
        syncedMaxMana = maxMana;
    }

    // ------------------------------------------------------------------ stats (0.10.0)

    public int getStat(int stat) {
        return stat >= 0 && stat < STAT_COUNT ? stats[stat] : 0;
    }

    public int getStatPoints() {
        return statPoints;
    }

    public void addStatPoints(int amount) {
        statPoints = clampAdd(statPoints, amount);
    }

    /** @return true if a point was spent */
    public boolean raiseStat(int stat) {
        if (stat < 0 || stat >= STAT_COUNT || statPoints <= 0 || stats[stat] >= MAX_STAT_LEVEL) {
            return false;
        }
        stats[stat]++;
        statPoints--;
        return true;
    }

    /** Points back and every stat to 0. */
    public void resetStats() {
        for (int i = 0; i < STAT_COUNT; i++) {
            statPoints = clampAdd(statPoints, stats[i]);
            stats[i] = 0;
        }
    }

    public int getRewardedLevel() {
        return rewardedLevel;
    }

    /** Pays {@link #POINTS_PER_LEVEL} for every XP level above the best one already paid. @return points given */
    public int rewardLevels(int currentLevel) {
        if (currentLevel <= rewardedLevel) {
            return 0;
        }
        int gained = (currentLevel - rewardedLevel) * POINTS_PER_LEVEL;
        rewardedLevel = currentLevel;
        statPoints = clampAdd(statPoints, gained);
        return gained;
    }

    public float maxManaFor(float baseMaxMana) {
        return baseMaxMana + stats[STAT_MANA] * MANA_PER_POINT;
    }

    public float powerMultiplier() {
        return 1.0F + stats[STAT_POWER] * POWER_PER_POINT;
    }

    public float bonusHealth() {
        return stats[STAT_HP] * HP_PER_POINT;
    }

    public float recoveryMultiplier() {
        return 1.0F + stats[STAT_RECOVERY] * RECOVERY_PER_POINT;
    }

    // ------------------------------------------------------------------ cooldowns

    public boolean isOnCooldown(String spellId, long gameTime) {
        Long end = cooldownEnds.get(spellId);
        return end != null && end > gameTime;
    }

    public int getCooldownRemaining(String spellId, long gameTime) {
        Long end = cooldownEnds.get(spellId);
        if (end == null || end <= gameTime) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, end - gameTime);
    }

    public void setCooldown(String spellId, long gameTime, int ticks) {
        if (ticks <= 0) {
            cooldownEnds.remove(spellId);
        } else {
            cooldownEnds.put(spellId, gameTime + ticks);
        }
    }

    public void clearCooldowns() {
        cooldownEnds.clear();
    }

    public void pruneCooldowns(long gameTime) {
        Iterator<Map.Entry<String, Long>> it = cooldownEnds.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() <= gameTime) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ flags

    public boolean isCombatMode() {
        return combatMode;
    }

    public void setCombatMode(boolean combatMode) {
        this.combatMode = combatMode;
    }

    public boolean isStarterGranted() {
        return starterGranted;
    }

    public void setStarterGranted(boolean starterGranted) {
        this.starterGranted = starterGranted;
    }

    public StaffElement getSelectedStaff() {
        return StaffElement.byId(selectedStaff);
    }

    /** @return true nếu lựa chọn thực sự thay đổi. */
    public boolean setSelectedStaff(StaffElement element) {
        int before = selectedStaff;
        selectedStaff = element.ordinal();
        return before != selectedStaff;
    }

    // ------------------------------------------------------------------ 0.20.0 terrain resonance (transient)

    /** Resonance level 0..2 per element network index; recomputed every second on the server, synced on change. */
    private final byte[] resonance = new byte[64];

    public int getResonance(int elementIndex) {
        return elementIndex >= 0 && elementIndex < resonance.length ? resonance[elementIndex] : 0;
    }

    public int getResonance(String elementId) {
        com.placeholder.modid.elementalbg.element.Element e = com.placeholder.modid.elementalbg.element.ElementRegistry.get(elementId);
        return e == null ? 0 : getResonance(e.getNetworkIndex());
    }

    /** Replaces all levels; returns true if anything changed. */
    public boolean setResonance(byte[] levels) {
        boolean changed = false;
        for (int i = 0; i < resonance.length; i++) {
            byte v = i < levels.length ? levels[i] : 0;
            if (resonance[i] != v) {
                resonance[i] = v;
                changed = true;
            }
        }
        return changed;
    }

    public byte[] getResonanceLevels() {
        return resonance.clone();
    }

    // ------------------------------------------------------------------ transient combat state

    public boolean isCharging() {
        return !chargingSpell.isEmpty();
    }

    public String getChargingSpell() {
        return chargingSpell;
    }

    public long getChargeEndTick() {
        return chargeEndTick;
    }

    public void startCharge(String spellId, long endTick) {
        chargingSpell = spellId == null ? "" : spellId;
        chargeEndTick = endTick;
    }

    public void clearCharge() {
        chargingSpell = "";
        chargeEndTick = 0L;
    }

    // 0.14.0 held movement skill (transient, never saved or synced)
    private String channelSpell = "";
    private long channelStart;
    private long channelNextStep;
    private boolean channelRelease;
    private int channelBlock;

    public boolean isChanneling() {
        return !channelSpell.isEmpty();
    }

    public String getChannelSpell() {
        return channelSpell;
    }

    public long getChannelStart() {
        return channelStart;
    }

    public void startChannel(String spellId, long now) {
        channelSpell = spellId == null ? "" : spellId;
        channelStart = now;
        channelNextStep = now;
        channelBlock = 0;
    }

    public void endChannel() {
        channelSpell = "";
        channelRelease = false;
        channelBlock = 0;
    }

    public long getChannelNextStep() {
        return channelNextStep;
    }

    public void setChannelNextStep(long tick) {
        channelNextStep = tick;
    }

    /** The key was let go (may arrive during the wind-up, before the channel itself starts). */
    public boolean isChannelReleaseRequested() {
        return channelRelease;
    }

    public void setChannelReleaseRequested(boolean value) {
        channelRelease = value;
    }

    /** Block state id lifted by the gravity ride (0 = none). */
    public int getChannelBlock() {
        return channelBlock;
    }

    public void setChannelBlock(int id) {
        channelBlock = id;
    }

    public void setShield(long endTick, float pool, float reflectFraction) {
        shieldEndTick = endTick;
        shieldPool = Math.max(0.0F, pool);
        shieldReflect = Math.max(0.0F, Math.min(1.0F, reflectFraction));
    }

    public boolean hasShield(long gameTime) {
        return shieldPool > 0.0F && shieldEndTick > gameTime;
    }

    public float getShieldReflect() {
        return shieldReflect;
    }

    /**
     * Absorbs incoming damage with the shield pool.
     *
     * @return the damage left after absorption
     */
    public float absorbWithShield(float amount, long gameTime) {
        if (!hasShield(gameTime) || amount <= 0.0F) {
            return amount;
        }
        float absorbed = Math.min(shieldPool, amount);
        shieldPool -= absorbed;
        return amount - absorbed;
    }

    public void clearShield() {
        shieldEndTick = 0L;
        shieldPool = 0.0F;
        shieldReflect = 0.0F;
    }

    public void grantNoFall(long untilTick) {
        noFallUntilTick = Math.max(noFallUntilTick, untilTick);
    }

    public boolean isFallImmune(long gameTime) {
        return noFallUntilTick > gameTime;
    }

    public boolean isAirJumpUsed() {
        return airJumpUsed;
    }

    public void setAirJumpUsed(boolean used) {
        airJumpUsed = used;
    }

    // ------------------------------------------------------------------ 0.18.0 element mastery

    /** 0.21.0: levels 0..100 (was 0..10). */
    public static final int MASTERY_MAX_LEVEL = 100;
    public static final int MASTERY_TIERS = 3;
    /** Level at which each perk tier opens (0.21.0: 20, 50, 80; was 3, 6, 9). */
    public static final int[] MASTERY_TIER_LEVEL = {20, 50, 80};
    /**
     * Total xp needed to reach level 1..100: 40 * L^1.5, so early levels come fast and the last ones are a long
     * road (level 10 = 1 265 xp, 50 = 14 142, 100 = 40 000). Old 0.18-0.20 xp keeps its value (4 000 xp, the old
     * level 10, is now level 21).
     */
    public static final int[] MASTERY_XP = buildMasteryXp();

    private static int[] buildMasteryXp() {
        int[] xp = new int[MASTERY_MAX_LEVEL];
        for (int l = 1; l <= MASTERY_MAX_LEVEL; l++) {
            xp[l - 1] = (int) Math.round(40.0D * Math.pow(l, 1.5D));
        }
        return xp;
    }

    /** 0.21.0 milestones: mastery level of the element needed to unlock its skill 1..6 (shards still apply). */
    public static final int[] SPELL_MASTERY_LEVEL = {0, 3, 8, 15, 30, 50};
    /** 0.21.0 milestones: total mastery (sum of the levels of all owned elements) to roll Rare / Superior elements. */
    public static final int RARE_TOTAL_LEVEL = 40;
    public static final int SUPERIOR_TOTAL_LEVEL = 120;
    /** 0.21.0 milestone: both parent elements need this mastery level before a fusion. */
    public static final int FUSION_PARENT_LEVEL = 15;

    public static int spellMasteryLevel(int index) {
        return index < 0 || index >= SPELL_MASTERY_LEVEL.length ? 0 : SPELL_MASTERY_LEVEL[index];
    }

    /** Sum of the mastery levels of every owned element. */
    public int getTotalMasteryLevel() {
        int sum = 0;
        for (String id : elements.keySet()) {
            sum += getMasteryLevel(id);
        }
        return sum;
    }

    /** True when the element's mastery is high enough to unlock that skill. */
    public boolean meetsSpellMilestone(String id, int index) {
        return getMasteryLevel(id) >= spellMasteryLevel(index);
    }

    public static int masteryTierLevel(int tier) {
        return MASTERY_TIER_LEVEL[Math.max(0, Math.min(MASTERY_TIERS - 1, tier))];
    }

    private int[] masteryOf(String id) {
        int[] m = mastery.computeIfAbsent(id, k -> new int[4]);
        if (m.length < 4) {
            m = java.util.Arrays.copyOf(m, 4);
            mastery.put(id, m);
        }
        return m;
    }

    public int getMasteryXp(String id) {
        int[] m = mastery.get(id);
        return m == null ? 0 : m[0];
    }

    public static int masteryLevelFor(int xp) {
        int level = 0;
        while (level < MASTERY_MAX_LEVEL && xp >= MASTERY_XP[level]) {
            level++;
        }
        return level;
    }

    public int getMasteryLevel(String id) {
        return masteryLevelFor(getMasteryXp(id));
    }

    /** @return the new level when this gain crossed a level, else -1 */
    public int addMasteryXp(String id, int xp) {
        if (xp <= 0 || ElementRegistry.get(id) == null) {
            return -1;
        }
        int[] m = masteryOf(id);
        int cap = MASTERY_XP[MASTERY_MAX_LEVEL - 1];
        if (m[0] >= cap) {
            return -1;
        }
        int before = masteryLevelFor(m[0]);
        m[0] = Math.min(cap, m[0] + xp);
        masteryDirty = true;
        int after = masteryLevelFor(m[0]);
        return after > before ? after : -1;
    }

    /** Perk chosen in tier 0..2: 0 = none, 1 = A, 2 = B. */
    public int getPerk(String id, int tier) {
        int[] m = mastery.get(id);
        return m == null || tier < 0 || tier >= MASTERY_TIERS ? 0 : (m[1] >> (tier * 2)) & 3;
    }

    public boolean choosePerk(String id, int tier, int choice) {
        if (tier < 0 || tier >= MASTERY_TIERS || (choice != 1 && choice != 2) || getPerk(id, tier) != 0
                || getMasteryLevel(id) < masteryTierLevel(tier)) {
            return false;
        }
        int[] m = masteryOf(id);
        m[1] |= choice << (tier * 2);
        return true;
    }

    public void resetPerks(String id) {
        int[] m = mastery.get(id);
        if (m != null) {
            m[1] = 0;
        }
    }

    /** 0.24.0: awakening tiers. */
    public static final int AWAKEN_NONE = 0;
    public static final int AWAKEN_AWAKENED = 1;
    public static final int AWAKEN_ENLIGHTENED = 2;
    public static final int AWAKEN_TRANSCENDED = 3;
    public static final int AWAKEN_MAX = 3;

    public boolean isAwakened(String id) {
        return getAwakenTier(id) > 0;
    }

    public void setAwakened(String id) {
        setAwakenTier(id, Math.max(1, getAwakenTier(id)));
    }

    public String getDomainElement() {
        return domainElement;
    }

    public void setDomainElement(String id) {
        this.domainElement = id == null || ElementRegistry.get(id) == null ? "" : id;
    }

    public int getAwakenTier(String id) {
        int[] m = mastery.get(id);
        return m == null ? 0 : Math.max(0, Math.min(AWAKEN_MAX, m[2]));
    }

    public void setAwakenTier(String id, int tier) {
        masteryOf(id)[2] = Math.max(0, Math.min(AWAKEN_MAX, tier));
    }

    /** Game tick from which the awakening trial of this element may be tried again (0 = any time). */
    public long getTrialReadyTick(String id) {
        int[] m = mastery.get(id);
        return m == null || m.length < 4 ? 0L : Integer.toUnsignedLong(m[3]);
    }

    public void setTrialReadyTick(String id, long tick) {
        masteryOf(id)[3] = (int) Math.max(0L, Math.min(0xFFFFFFFFL, tick));
    }

    public boolean takeMasteryDirty() {
        boolean d = masteryDirty;
        masteryDirty = false;
        return d;
    }

    /** Wipes all progression (used by /elm reset). */
    public void resetAll() {
        elements.clear();
        Arrays.fill(deck, "");
        cooldownEnds.clear();
        shards = 0;
        diamonds = 0;
        combatMode = false;
        starterGranted = false;
        clearCharge();
        clearShield();
        pendingSlam = "";
        airJumpUsed = false;
        mastery.clear();
        java.util.Arrays.fill(stats, 0);
        statPoints = 0;
        rewardedLevel = 0;
        refill();
        syncedMana = Float.NaN;
    }

    // ------------------------------------------------------------------ rewind history (0.12.0, transient)

    /** Samples kept for the time rewind; one every 4 ticks, so about 3 seconds. */
    public static final int HISTORY_SIZE = 16;
    private final double[] historyX = new double[HISTORY_SIZE];
    private final double[] historyY = new double[HISTORY_SIZE];
    private final double[] historyZ = new double[HISTORY_SIZE];
    private final float[] historyHp = new float[HISTORY_SIZE];
    private final long[] historyTime = new long[HISTORY_SIZE];
    private int historyHead;
    private int historyCount;
    private Object historyLevel;

    /** Records one position / health sample (called from the 4-tick player block). */
    public void recordHistory(Object level, double x, double y, double z, float hp, long gameTime) {
        if (level != historyLevel) {
            historyLevel = level;
            historyCount = 0;
        }
        historyX[historyHead] = x;
        historyY[historyHead] = y;
        historyZ[historyHead] = z;
        historyHp[historyHead] = hp;
        historyTime[historyHead] = gameTime;
        historyHead = (historyHead + 1) % HISTORY_SIZE;
        historyCount = Math.min(HISTORY_SIZE, historyCount + 1);
    }

    /**
     * Index of the newest sample at least {@code ageTicks} old in this level (or the oldest one), or -1.
     * Read the sample with {@link #historyX(int)} etc.
     */
    public int rewindSample(Object level, long gameTime, int ageTicks) {
        if (level != historyLevel || historyCount == 0) {
            return -1;
        }
        int best = -1;
        for (int i = 1; i <= historyCount; i++) {
            int idx = Math.floorMod(historyHead - i, HISTORY_SIZE);
            best = idx;
            if (gameTime - historyTime[idx] >= ageTicks) {
                break;
            }
        }
        return best;
    }

    public double historyX(int i) {
        return historyX[i];
    }

    public double historyY(int i) {
        return historyY[i];
    }

    public double historyZ(int i) {
        return historyZ[i];
    }

    public float historyHp(int i) {
        return historyHp[i];
    }

    public void clearHistory() {
        historyCount = 0;
    }

    /** Spell id of a LEAP whose landing slam is still pending ("" = none). */
    public String getPendingSlam() {
        return pendingSlam;
    }

    public void setPendingSlam(String spellId) {
        pendingSlam = spellId == null ? "" : spellId;
    }

    // ------------------------------------------------------------------ persistence

    public CompoundTag save() {
        CompoundTag tag = writeCommon();
        CompoundTag cds = new CompoundTag();
        for (Map.Entry<String, Long> e : cooldownEnds.entrySet()) {
            cds.putLong(e.getKey(), e.getValue());
        }
        tag.put("CooldownEnds", cds);
        return tag;
    }

    public void load(CompoundTag tag) {
        readCommon(tag);
        cooldownEnds.clear();
        CompoundTag cds = tag.getCompound("CooldownEnds");
        for (String key : cds.getAllKeys()) {
            cooldownEnds.put(key, cds.getLong(key));
        }
    }

    /** Server to client: cooldowns are sent as remaining ticks (client clocks differ). */
    public CompoundTag writeSyncTag(long gameTime) {
        CompoundTag tag = writeCommon();
        CompoundTag cds = new CompoundTag();
        for (Map.Entry<String, Long> e : cooldownEnds.entrySet()) {
            long remaining = e.getValue() - gameTime;
            if (remaining > 0) {
                cds.putInt(e.getKey(), (int) Math.min(Integer.MAX_VALUE, remaining));
            }
        }
        tag.put("CooldownRemaining", cds);
        return tag;
    }

    public void readSyncTag(CompoundTag tag, long clientGameTime) {
        readCommon(tag);
        cooldownEnds.clear();
        CompoundTag cds = tag.getCompound("CooldownRemaining");
        for (String key : cds.getAllKeys()) {
            cooldownEnds.put(key, clientGameTime + cds.getInt(key));
        }
    }

    /** Copies persistent state from the old player entity (PlayerEvent.Clone). */
    public void copyFrom(ElementalProgression other, boolean wasDeath) {
        load(other.save());
        if (wasDeath) {
            refill();
        }
        syncedMana = Float.NaN;
    }

    private CompoundTag writeCommon() {
        CompoundTag tag = new CompoundTag();
        CompoundTag els = new CompoundTag();
        for (Map.Entry<String, Integer> e : elements.entrySet()) {
            els.putInt(e.getKey(), e.getValue());
        }
        tag.put("Elements", els);
        ListTag deckTag = new ListTag();
        for (String s : deck) {
            deckTag.add(StringTag.valueOf(s));
        }
        tag.put("Deck", deckTag);
        tag.putInt("Shards", shards);
        tag.putInt("Diamonds", diamonds);
        tag.putFloat("Mana", mana);
        tag.putFloat("MaxMana", maxMana);
        tag.putBoolean("CombatMode", combatMode);
        tag.putBoolean("StarterGranted", starterGranted);
        tag.putByte("SelectedStaff", (byte) selectedStaff);
        tag.putIntArray("Stats", stats);
        tag.putInt("StatPoints", statPoints);
        tag.putInt("RewardedLevel", rewardedLevel);
        CompoundTag mt = new CompoundTag();
        for (Map.Entry<String, int[]> e : mastery.entrySet()) {
            mt.putIntArray(e.getKey(), e.getValue());
        }
        tag.put("Mastery", mt);
        tag.putString("Domain", domainElement);
        return tag;
    }

    private void readCommon(CompoundTag tag) {
        elements.clear();
        CompoundTag els = tag.getCompound("Elements");
        for (String key : els.getAllKeys()) {
            if (ElementRegistry.get(key) != null) {
                elements.put(key, els.getInt(key) & FULL_MASK);
            }
        }
        Arrays.fill(deck, "");
        ListTag deckTag = tag.getList("Deck", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(DECK_SIZE, deckTag.size()); i++) {
            String key = deckTag.getString(i);
            deck[i] = SpellRef.parse(key) != null ? key : "";
        }
        shards = Math.max(0, tag.getInt("Shards"));
        diamonds = Math.max(0, tag.getInt("Diamonds"));
        maxMana = tag.contains("MaxMana") ? Math.max(1.0F, tag.getFloat("MaxMana")) : 100.0F;
        mana = tag.contains("Mana") ? Math.max(0.0F, Math.min(maxMana, tag.getFloat("Mana"))) : maxMana;
        combatMode = tag.getBoolean("CombatMode");
        starterGranted = tag.getBoolean("StarterGranted");
        selectedStaff = StaffElement.byId(tag.getByte("SelectedStaff")).ordinal();
        int[] saved = tag.getIntArray("Stats");
        for (int i = 0; i < STAT_COUNT; i++) {
            stats[i] = i < saved.length ? Math.max(0, Math.min(MAX_STAT_LEVEL, saved[i])) : 0;
        }
        statPoints = Math.max(0, tag.getInt("StatPoints"));
        rewardedLevel = Math.max(0, tag.getInt("RewardedLevel"));
        mastery.clear();
        CompoundTag mt = tag.getCompound("Mastery");
        for (String key : mt.getAllKeys()) {
            int[] v = mt.getIntArray(key);
            if (ElementRegistry.get(key) != null && v.length >= 3) {
                mastery.put(key, new int[]{Math.max(0, Math.min(MASTERY_XP[MASTERY_MAX_LEVEL - 1], v[0])), v[1] & 63,
                        Math.max(0, Math.min(AWAKEN_MAX, v[2])), v.length >= 4 ? v[3] : 0});
            }
        }
        setDomainElement(tag.getString("Domain"));
    }
}
