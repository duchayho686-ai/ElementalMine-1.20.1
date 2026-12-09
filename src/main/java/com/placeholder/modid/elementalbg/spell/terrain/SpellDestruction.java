package com.placeholder.modid.elementalbg.spell.terrain;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * 0.14.0: every spell can break blocks. How much depends on the element's tier (wider craters, harder
 * blocks) and on the spell's size (the callers pass sizes derived from the spell radius). Elements whose
 * nature is not physical (time, illusion, nightmare, spirit, aurora) never break blocks. Ultimates and
 * Ultra Ultimates end with a finale shaped by the element's nature: a blast crater, a sweep that wipes the
 * surface clean, or a breakthrough trench. Everything goes through the {@link TerrainManager} queue and is
 * restored later like any other spell terrain.
 */
public final class SpellDestruction {
    public enum Nature { EXPLOSIVE, SWEEP, BREAKTHROUGH }

    private static final float FINALE_CRATER_MAX = 10.0F;
    private static final float SWEEP_MAX = 11.0F;
    private static final int SWEEP_HEIGHT = 4;
    private static final double TRENCH_MAX = 26.0D;

    private SpellDestruction() {
    }

    public static boolean breaksBlocks(Element element) {
        return switch (element.getId()) {
            case "time", "illusion", "nightmare", "spirit", "aurora" -> false;
            default -> true;
        };
    }

    /** Crater size multiplier per tier. */
    public static float tierScale(Element element) {
        return switch (element.getTier()) {
            case STARTER -> 0.9F;
            case BASIC -> 1.0F;
            case COMMON_FUSION -> 1.1F;
            case RARE -> 1.2F;
            case SUPERIOR -> 1.3F;
        };
    }

    /** Hardest block (destroy time) the element can break: dirt/stone up to obsidian for the top tier. */
    public static float maxHardness(Element element) {
        return switch (element.getTier()) {
            case STARTER -> 3.0F;
            case BASIC -> 5.0F;
            case COMMON_FUSION -> 10.0F;
            case RARE -> 30.0F;
            case SUPERIOR -> 55.0F;
        };
    }

    public static Nature nature(Element element) {
        return switch (element.getId()) {
            case "fire", "lava", "plasma", "explosion", "solar", "space", "dragon", "phoenix", "storm", "chaos",
                    "technology", "light" -> Nature.EXPLOSIVE;
            case "earth", "crystal", "gravity", "reaper", "creation", "void", "darkness", "grass", "nature" ->
                    Nature.BREAKTHROUGH;
            default -> Nature.SWEEP;
        };
    }

    /** Small crater where a beam touches the ground (called every few pulses by the beam). */
    public static void beamTip(ServerLevel level, Spell spell, Vec3 point) {
        TerrainShapes.crater(level, point, Math.min(2.5F, 0.8F + spell.getRadius() * 0.35F), spell.getElement());
    }

    /**
     * Finale of an ultimate / Ultra Ultimate zone. {@code from} is where the caster stood (used for the
     * breakthrough trench direction).
     */
    public static void finale(ServerLevel level, Spell spell, Vec3 center, Vec3 from, float radius) {
        Element element = spell.getElement();
        if (!TerrainManager.enabled() || !breaksBlocks(element) || spell.getArchetype() != SpellArchetype.ULTIMATE_CATASTROPHE) {
            return;
        }
        float scale = spell.isUltra() ? 1.0F : 0.8F;
        Vec3 ground = ground(level, center);
        if (ground == null) {
            return; // nothing solid under the finale: no crater in mid-air
        }
        switch (nature(element)) {
            case EXPLOSIVE -> TerrainShapes.crater(level, ground, Math.min(FINALE_CRATER_MAX, radius * 0.4F * scale), element);
            case SWEEP -> sweep(level, ground, Math.min(SWEEP_MAX, radius * 0.6F * scale), element);
            case BREAKTHROUGH -> trench(level, from, ground, Math.min(TRENCH_MAX, radius * 1.4D * scale),
                    element);
        }
    }

    /** Wipes everything standing on the ground (and its top layer) inside a disc. */
    private static void sweep(ServerLevel level, Vec3 center, float radius, Element element) {
        float hardness = maxHardness(element);
        int restore = ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20;
        BlockState air = Blocks.AIR.defaultBlockState();
        int ir = Mth.ceil(radius);
        BlockPos origin = BlockPos.containing(center);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        float r2 = radius * radius;
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                float d2 = dx * dx + dz * dz;
                if (d2 > r2) {
                    continue;
                }
                // the edge keeps more of its height, so the swept area reads as a shallow bowl
                int top = d2 > r2 * 0.7F ? 2 : SWEEP_HEIGHT;
                for (int dy = -1; dy <= top; dy++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    TerrainManager.enqueue(level, cursor, air, restore, hardness);
                }
            }
        }
    }

    /** Trench 3 wide and 3 deep from the caster through the target, ending in a crater. */
    private static void trench(ServerLevel level, Vec3 from, Vec3 to, double length, Element element) {
        Vec3 dir = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        if (dir.lengthSqr() < 1.0E-4D) {
            dir = new Vec3(0.0D, 0.0D, 1.0D);
        }
        dir = dir.normalize();
        Vec3 start = to.subtract(dir.scale(length * 0.5D));
        float hardness = maxHardness(element);
        int restore = ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        for (double d = 0.0D; d <= length; d += 0.7D) {
            Vec3 p = start.add(dir.scale(d));
            int baseY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(p.x), Mth.floor(p.z));
            for (int w = -1; w <= 1; w++) {
                for (int dy = -3; dy <= 1; dy++) {
                    cursor.set(Mth.floor(p.x + side.x * w), baseY + dy, Mth.floor(p.z + side.z * w));
                    TerrainManager.enqueue(level, cursor, air, restore, hardness);
                }
            }
        }
        TerrainShapes.crater(level, to, 3.5F, element);
    }

    /** Surface below (or at) a point, so finales in the air still hit the ground under them (48 blocks max), else null. */
    @javax.annotation.Nullable
    private static Vec3 ground(ServerLevel level, Vec3 p) {
        int x = Mth.floor(p.x);
        int z = Mth.floor(p.z);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (surface <= p.y + 1.0D && surface >= p.y - 48.0D) {
            return new Vec3(p.x, surface, p.z);
        }
        return null;
    }
}
