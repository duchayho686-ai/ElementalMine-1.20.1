package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.network.SyncResonancePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;

import java.util.HashMap;
import java.util.Map;

/**
 * 0.20.0: terrain resonance. An <b>awakened</b> element in the caster's deck grows stronger on terrain of the same
 * nature: Lava near lava and magma, Grass on grass in plains and forests, Ice on snow, Storm in a thunderstorm...
 * <p>
 * Level 0..2 = matching blocks around the feet (8+ = 1, 24+ = 2) + the place itself (biome, weather, dimension,
 * height, light), capped at 2. Bonuses per level: +12.5% damage, -7.5% cooldown, summons +15% longer, aftermath +15%
 * wider.
 * <p>
 * Performance: runs once a second per player and only if the player has an awakened element in the deck; one pass
 * over a 7x4x7 box (196 block reads) classifies each block once into a bit mask, then every element just adds up
 * its bits. Results live in the player's capability (transient) and are sent only when they change.
 */
public final class TerrainResonance {
    public static final float DAMAGE_PER_LEVEL = 0.125F;
    public static final float COOLDOWN_PER_LEVEL = 0.075F;
    public static final int INTERVAL = 20;

    // terrain categories (bits)
    static final int FIRE = 1;
    static final int LAVA = 1 << 1;
    static final int WATER = 1 << 2;
    static final int GRASS = 1 << 3;
    static final int FOREST = 1 << 4;
    static final int FLOWER = 1 << 5;
    static final int ICE = 1 << 6;
    static final int STONE = 1 << 7;
    static final int SAND = 1 << 8;
    static final int CRYSTAL = 1 << 9;
    static final int SOUL = 1 << 10;
    static final int END = 1 << 11;
    static final int TECH = 1 << 12;
    static final int SLIME = 1 << 13;
    static final int LIGHT = 1 << 14;
    static final int SCULK = 1 << 15;
    static final int RUINS = 1 << 16;
    static final int NETHER = 1 << 17;
    static final int ECHO = 1 << 18;
    static final int BLAST = 1 << 19;
    private static final int CATS = 20;

    /** What an element resonates with: block categories plus a place rule giving 0..2. */
    private record Rule(int blocks, Place place, String hintKey) {
    }

    @FunctionalInterface
    private interface Place {
        int score(Env env);
    }

    /** The place around the player, read once per evaluation. */
    static final class Env {
        boolean nether;
        boolean end;
        boolean sky;
        boolean day;
        boolean rain;
        boolean thunder;
        int y;
        int minY;
        int light;
        Holder<Biome> biome;

        boolean is(net.minecraft.tags.TagKey<Biome> tag) {
            return biome.is(tag);
        }
    }

    private static final Map<String, Rule> RULES = new HashMap<>();

    private static void rule(String element, int blocks, Place place) {
        RULES.put(element, new Rule(blocks, place, "resonance." + ElementalBG.MODID + "." + element));
    }

    static {
        rule("fire", FIRE | LAVA | NETHER, e -> e.nether || e.is(Tags.Biomes.IS_HOT_OVERWORLD) && e.is(Tags.Biomes.IS_DRY) ? 1 : 0);
        rule("water", WATER, e -> (e.rain && e.sky ? 1 : 0) + (e.is(BiomeTags.IS_OCEAN) || e.is(BiomeTags.IS_RIVER)
                || e.is(Tags.Biomes.IS_SWAMP) ? 1 : 0));
        rule("grass", GRASS | FLOWER, e -> e.is(Tags.Biomes.IS_PLAINS) || e.is(BiomeTags.IS_FOREST)
                || e.is(BiomeTags.IS_SAVANNA) ? 1 : 0);
        rule("wind", 0, e -> (e.sky && e.y >= 110 ? 1 : 0) + (e.sky && (e.is(BiomeTags.IS_MOUNTAIN) || e.is(Tags.Biomes.IS_PEAK)
                || e.is(Tags.Biomes.IS_SLOPE) || e.is(BiomeTags.IS_HILL)) ? 1 : 0));
        rule("storm", TECH, e -> e.thunder ? 2 : e.rain && e.sky ? 1 : 0);
        rule("earth", STONE | SAND, e -> (!e.sky && e.y < 60) || e.is(BiomeTags.IS_MOUNTAIN) || e.is(BiomeTags.IS_BADLANDS) ? 1 : 0);
        rule("sound", ECHO | SCULK, e -> e.biome.is(Biomes.DEEP_DARK) ? 2 : !e.sky && e.y < 40 ? 1 : 0);
        rule("lava", LAVA | FIRE | NETHER, e -> e.nether ? 1 : 0);
        rule("ice", ICE, e -> e.is(Tags.Biomes.IS_SNOWY) || e.is(Tags.Biomes.IS_COLD_OVERWORLD) ? 1 : 0);
        rule("nature", FOREST | FLOWER | GRASS, e -> e.is(BiomeTags.IS_FOREST) || e.is(BiomeTags.IS_JUNGLE)
                || e.is(BiomeTags.IS_TAIGA) || e.is(Tags.Biomes.IS_LUSH) ? 1 : 0);
        rule("plasma", FIRE | TECH, e -> e.thunder || e.nether ? 1 : 0);
        rule("crystal", CRYSTAL, e -> !e.sky && e.y < 50 ? 1 : 0);
        rule("spirit", SOUL | FLOWER, e -> !e.day && e.sky ? 1 : 0);
        rule("gravity", END | STONE, e -> e.end || e.y < e.minY + 30 || e.y > 170 ? 1 : 0);
        rule("light", LIGHT, e -> e.day && e.sky ? 1 : 0);
        rule("darkness", SCULK, e -> (e.light <= 4 ? 1 : 0) + (e.biome.is(Biomes.DEEP_DARK) || !e.day && e.sky ? 1 : 0));
        rule("nightmare", SCULK | SOUL, e -> (!e.day && e.light <= 7 ? 1 : 0) + (e.is(Tags.Biomes.IS_SPOOKY) ? 1 : 0));
        rule("time", RUINS, e -> e.is(Tags.Biomes.IS_DESERT) || e.is(Tags.Biomes.IS_RARE) ? 1 : 0);
        rule("phoenix", FIRE | LAVA, e -> e.nether || e.day && e.sky && e.is(Tags.Biomes.IS_HOT_OVERWORLD) ? 1 : 0);
        rule("dragon", END | LAVA, e -> e.end || e.is(Tags.Biomes.IS_PEAK) ? 1 : 0);
        rule("void", END, e -> (e.end ? 1 : 0) + (e.y < e.minY + 40 ? 1 : 0));
        rule("spectrum", CRYSTAL | LIGHT, e -> e.rain && e.day && e.sky ? 1 : 0);
        rule("space", END, e -> e.end || !e.day && e.sky && e.y > 100 ? 1 : 0);
        rule("reaper", SOUL | SCULK, e -> !e.day || e.is(Tags.Biomes.IS_SPOOKY) ? 1 : 0);
        rule("chaos", NETHER | END, e -> e.nether || e.end ? 1 : 0);
        rule("aurora", ICE, e -> e.is(Tags.Biomes.IS_SNOWY) && !e.day && e.sky ? 1 : 0);
        rule("explosion", BLAST | FIRE | NETHER, e -> e.nether ? 1 : 0);
        rule("illusion", CRYSTAL, e -> e.is(Tags.Biomes.IS_MUSHROOM) || e.is(Tags.Biomes.IS_MAGICAL) || e.is(Tags.Biomes.IS_SPOOKY) ? 1 : 0);
        rule("acid", SLIME, e -> e.is(Tags.Biomes.IS_SWAMP) ? 1 : 0);
        rule("angel", LIGHT, e -> e.day && e.sky && e.y >= 120 ? 1 : 0);
        rule("slime", SLIME | WATER, e -> e.is(Tags.Biomes.IS_SWAMP) ? 1 : 0);
        rule("technology", TECH, e -> 0);
        rule("creation", FLOWER | GRASS | FOREST, e -> e.is(Tags.Biomes.IS_LUSH) || e.is(Tags.Biomes.IS_PLAINS) ? 1 : 0);
        rule("solar", SAND | LIGHT, e -> e.day && e.sky && e.is(Tags.Biomes.IS_HOT_OVERWORLD) ? 1 : 0);
    }

    private TerrainResonance() {
    }

    /** Translation key describing where an element resonates (guide, /elm resonance). */
    public static String hintKey(String elementId) {
        return "resonance." + ElementalBG.MODID + "." + elementId;
    }

    // ------------------------------------------------------------------ evaluation

    /** Called from the player tick every {@link #INTERVAL} ticks. Syncs and announces changes. */
    public static void tick(ServerPlayer player, ElementalProgression data) {
        byte[] levels = new byte[64];
        int[] counts = null;
        Env env = null;
        for (int slot = 0; slot < ElementalProgression.DECK_SIZE; slot++) {
            SpellRef ref = SpellRef.parse(data.getDeckSlot(slot));
            if (ref == null || !data.isAwakened(ref.element().getId())) {
                continue;
            }
            int idx = ref.element().getNetworkIndex();
            if (idx >= levels.length || levels[idx] != 0) {
                continue;
            }
            Rule rule = RULES.get(ref.element().getId());
            if (rule == null) {
                continue;
            }
            if (counts == null) {
                counts = sample(player.serverLevel(), player.blockPosition());
                env = env(player.serverLevel(), player.blockPosition());
            }
            levels[idx] = (byte) evaluate(rule, counts, env);
        }
        byte[] before = data.getResonanceLevels();
        if (!data.setResonance(levels)) {
            return;
        }
        ElementalBGNetwork.sendToPlayer(player, new SyncResonancePacket(levels));
        for (int i = 0; i < levels.length; i++) {
            if (levels[i] > before[i]) {
                Element e = ElementRegistry.byIndex(i);
                Spell any = e == null ? null : SpellRegistry.get(e, 0);
                if (any != null) {
                    SpellFx.send(player.serverLevel(), any, SpellFxPacket.FX_RESONANCE, player.position(), player.getYRot(),
                            0.0F, player.getId(), levels[i]);
                    player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".resonance.on",
                            e.getDisplayName().copy().withStyle(st -> st.withColor(e.getPrimaryColor())),
                            levels[i] >= 2 ? "II" : "I").withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
    }

    private static int evaluate(Rule rule, int[] counts, Env env) {
        int n = 0;
        for (int c = 0; c < CATS; c++) {
            if ((rule.blocks & (1 << c)) != 0) {
                n += counts[c];
            }
        }
        int score = (n >= 24 ? 2 : n >= 8 ? 1 : 0) + Math.max(0, Math.min(2, rule.place.score(env)));
        return Math.min(2, score);
    }

    /** Block categories in a 7x4x7 box around the feet (one level below to two above). */
    static int[] sample(ServerLevel level, BlockPos feet) {
        int[] counts = new int[CATS];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= 1; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    m.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                    if (!level.isLoaded(m)) {
                        continue;
                    }
                    int mask = classify(level.getBlockState(m));
                    while (mask != 0) {
                        int bit = Integer.numberOfTrailingZeros(mask);
                        counts[bit]++;
                        mask &= mask - 1;
                    }
                }
            }
        }
        return counts;
    }

    static Env env(ServerLevel level, BlockPos feet) {
        Env e = new Env();
        e.nether = level.dimension() == Level.NETHER;
        e.end = level.dimension() == Level.END;
        BlockPos head = feet.above();
        e.sky = level.canSeeSky(head);
        e.day = level.isDay();
        e.rain = level.isRainingAt(head) || level.isRaining() && e.sky;
        e.thunder = level.isThundering() && e.sky;
        e.y = feet.getY();
        e.minY = level.getMinBuildHeight();
        e.light = level.getMaxLocalRawBrightness(head);
        e.biome = level.getBiome(feet);
        return e;
    }

    static int classify(BlockState st) {
        if (st.isAir()) {
            return 0;
        }
        int m = 0;
        if (st.getFluidState().is(FluidTags.LAVA)) {
            m |= LAVA;
        } else if (st.getFluidState().is(FluidTags.WATER)) {
            m |= WATER;
        }
        Block b = st.getBlock();
        if (st.is(BlockTags.FIRE) || st.is(BlockTags.CAMPFIRES)) {
            m |= FIRE;
        }
        if (b == Blocks.MAGMA_BLOCK) {
            m |= FIRE | LAVA;
        }
        if (st.is(Tags.Blocks.NETHERRACK) || st.is(BlockTags.NYLIUM) || b == Blocks.BASALT || b == Blocks.SMOOTH_BASALT
                || b == Blocks.POLISHED_BASALT || b == Blocks.BLACKSTONE || b == Blocks.NETHER_BRICKS) {
            m |= NETHER;
        }
        if (b == Blocks.GRASS_BLOCK || b == Blocks.GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN
                || b == Blocks.LARGE_FERN || b == Blocks.MOSS_BLOCK || b == Blocks.MOSS_CARPET) {
            m |= GRASS;
        }
        if (st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS) || b == Blocks.VINE) {
            m |= FOREST;
        }
        if (st.is(BlockTags.FLOWERS) || st.is(BlockTags.SAPLINGS) || st.is(BlockTags.CROPS) || b == Blocks.AZALEA
                || b == Blocks.FLOWERING_AZALEA) {
            m |= FLOWER;
        }
        if (st.is(BlockTags.ICE) || st.is(BlockTags.SNOW) || b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW) {
            m |= ICE;
        }
        if (st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(Tags.Blocks.COBBLESTONE) || st.is(Tags.Blocks.GRAVEL)
                || b == Blocks.DIRT || b == Blocks.COARSE_DIRT || b == Blocks.ROOTED_DIRT || st.is(Tags.Blocks.ORES)) {
            m |= STONE;
        }
        if (st.is(BlockTags.SAND) || st.is(Tags.Blocks.SANDSTONE) || st.is(BlockTags.TERRACOTTA)) {
            m |= SAND;
        }
        if (b == Blocks.AMETHYST_BLOCK || b == Blocks.BUDDING_AMETHYST || b == Blocks.AMETHYST_CLUSTER
                || b == Blocks.LARGE_AMETHYST_BUD || b == Blocks.MEDIUM_AMETHYST_BUD || b == Blocks.CALCITE
                || st.is(Tags.Blocks.GLASS) || st.is(Tags.Blocks.STORAGE_BLOCKS_QUARTZ) || st.is(Tags.Blocks.ORES_DIAMOND)
                || st.is(Tags.Blocks.ORES_EMERALD) || st.is(Tags.Blocks.STORAGE_BLOCKS_DIAMOND)) {
            m |= CRYSTAL;
        }
        if (b == Blocks.AMETHYST_BLOCK || b == Blocks.BUDDING_AMETHYST || b == Blocks.AMETHYST_CLUSTER
                || b == Blocks.NOTE_BLOCK || b == Blocks.JUKEBOX || b == Blocks.BELL) {
            m |= ECHO;
        }
        if (st.is(BlockTags.SOUL_FIRE_BASE_BLOCKS) || b == Blocks.BONE_BLOCK || b == Blocks.SOUL_FIRE
                || b == Blocks.SOUL_LANTERN || b == Blocks.SOUL_TORCH) {
            m |= SOUL;
        }
        if (st.is(Tags.Blocks.END_STONES) || st.is(Tags.Blocks.OBSIDIAN) || b == Blocks.PURPUR_BLOCK
                || b == Blocks.PURPUR_PILLAR || b == Blocks.CHORUS_PLANT || b == Blocks.CHORUS_FLOWER) {
            m |= END;
        }
        if (b == Blocks.REDSTONE_WIRE || b == Blocks.REDSTONE_BLOCK || b == Blocks.PISTON || b == Blocks.STICKY_PISTON
                || b == Blocks.OBSERVER || b == Blocks.REPEATER || b == Blocks.COMPARATOR || b == Blocks.LEVER
                || b == Blocks.HOPPER || b == Blocks.LIGHTNING_ROD || st.is(BlockTags.RAILS)
                || st.is(Tags.Blocks.STORAGE_BLOCKS_IRON) || st.is(Tags.Blocks.STORAGE_BLOCKS_COPPER)
                || b == Blocks.COPPER_BLOCK || b == Blocks.CUT_COPPER || st.is(Tags.Blocks.ORES_REDSTONE)) {
            m |= TECH;
        }
        if (b == Blocks.SLIME_BLOCK || b == Blocks.HONEY_BLOCK || b == Blocks.MUD || b == Blocks.LILY_PAD
                || b == Blocks.MANGROVE_ROOTS || b == Blocks.MUDDY_MANGROVE_ROOTS) {
            m |= SLIME;
        }
        if (st.getLightEmission() >= 13 && (m & (FIRE | LAVA)) == 0) {
            m |= LIGHT;
        }
        if (b == Blocks.SCULK || b == Blocks.SCULK_VEIN || b == Blocks.SCULK_SENSOR || b == Blocks.SCULK_CATALYST
                || b == Blocks.SCULK_SHRIEKER) {
            m |= SCULK;
        }
        if (st.is(Tags.Blocks.COBBLESTONE_MOSSY) || b == Blocks.MOSSY_STONE_BRICKS || b == Blocks.CRACKED_STONE_BRICKS
                || b == Blocks.CHISELED_STONE_BRICKS || b == Blocks.SUSPICIOUS_SAND || b == Blocks.SUSPICIOUS_GRAVEL
                || b == Blocks.CHISELED_SANDSTONE || b == Blocks.CRACKED_DEEPSLATE_BRICKS
                || b == com.placeholder.modid.elementalbg.registry.ElementalBGRegistries.ELEMENT_ALTAR.get()) {
            m |= RUINS;
        }
        if (b == Blocks.TNT) {
            m |= BLAST;
        }
        return m;
    }

    // ------------------------------------------------------------------ bonuses

    public static int level(ElementalProgression data, Spell spell) {
        return data == null ? 0 : data.getResonance(spell.getElement().getNetworkIndex());
    }

    /** Text report for /elm resonance: every awakened deck element, its level now and where it resonates. */
    public static void report(ServerPlayer player, ElementalProgression data) {
        boolean any = false;
        int[] counts = sample(player.serverLevel(), player.blockPosition());
        Env env = env(player.serverLevel(), player.blockPosition());
        for (Element e : ElementRegistry.all()) {
            if (!data.hasElement(e.getId())) {
                continue;
            }
            Rule rule = RULES.get(e.getId());
            if (rule == null) {
                continue;
            }
            boolean awake = data.isAwakened(e.getId());
            int lv = evaluate(rule, counts, env);
            if (!awake && lv == 0) {
                continue;
            }
            any = true;
            player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".resonance.line",
                    e.getDisplayName().copy().withStyle(st -> st.withColor(e.getPrimaryColor())),
                    lv == 0 ? "-" : lv >= 2 ? "II" : "I",
                    Component.translatable(rule.hintKey()).withStyle(ChatFormatting.GRAY),
                    Component.translatable("message." + ElementalBG.MODID + (awake ? ".resonance.awake" : ".resonance.sleep"))));
        }
        if (!any) {
            player.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".resonance.none")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
