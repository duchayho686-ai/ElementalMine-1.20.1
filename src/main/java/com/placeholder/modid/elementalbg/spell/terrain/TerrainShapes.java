package com.placeholder.modid.elementalbg.spell.terrain;

import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.element.Element;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Generates block changes for spell shapes and pushes them into {@link TerrainManager}.
 * Sizes are clamped so one spell never queues more than a few hundred blocks.
 */
public final class TerrainShapes {
    private static final float MAX_CRATER_RADIUS = 10.0F;
    private static final int[][] PILLAR_OFFSETS = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private TerrainShapes() {
    }

    private static int defaultRestoreTicks() {
        return ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20;
    }

    /**
     * Bowl-shaped crater; lava-like elements leave a scorched floor. 0.14.0: higher tiers dig wider and
     * break harder blocks ({@link SpellDestruction}); special elements (time, illusion...) never dig.
     */
    public static void crater(ServerLevel level, Vec3 center, float radius, Element element) {
        if (!TerrainManager.enabled() || !SpellDestruction.breaksBlocks(element)) {
            return;
        }
        float hardness = SpellDestruction.maxHardness(element);
        float r = Math.min(MAX_CRATER_RADIUS, Math.max(1.0F, radius * SpellDestruction.tierScale(element)));
        int ir = Mth.ceil(r);
        BlockPos origin = BlockPos.containing(center);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState floor = ElementBlocks.craterFloor(element);
        int restore = defaultRestoreTicks();
        float r2 = r * r;
        for (int dy = -ir; dy <= 1; dy++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    float d2 = dx * dx + dz * dz + dy * dy * 2.0F;
                    if (d2 > r2) {
                        continue;
                    }
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    TerrainManager.enqueue(level, cursor, air, restore, hardness);
                    if (floor != null && d2 > r2 * 0.55F && dy < 0) {
                        cursor.move(Direction.DOWN);
                        // 0.15.0: the scorched lining only replaces solid ground, never fills the air (a crater
                        // centered in the air used to leave a floating bowl of lining blocks)
                        BlockState under = level.getBlockState(cursor);
                        if (!under.isAir() && under.getFluidState().isEmpty() && !under.canBeReplaced()) {
                            TerrainManager.enqueue(level, cursor, floor, restore);
                        }
                    }
                }
            }
        }
    }

    /** Wall perpendicular to the caster's horizontal facing, {@code distance} blocks ahead. */
    public static void wall(ServerLevel level, Vec3 casterPos, Vec3 look, double distance, int halfWidth, int height,
                            Element element, int restoreTicks) {
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-4D) {
            flat = new Vec3(0.0D, 0.0D, 1.0D);
        }
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0.0D, flat.x);
        Vec3 base = casterPos.add(flat.scale(distance));
        BlockState state = ElementBlocks.wallBlock(element);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int hw = Math.min(6, halfWidth);
        int h = Math.min(6, height);
        for (int w = -hw; w <= hw; w++) {
            double x = base.x + side.x * w;
            double z = base.z + side.z * w;
            for (int y = 0; y < h; y++) {
                cursor.set(Mth.floor(x), Mth.floor(base.y) + y, Mth.floor(z));
                TerrainManager.enqueue(level, cursor, state, restoreTicks);
            }
        }
    }

    /** Five short columns erupting around the center. */
    public static void pillars(ServerLevel level, Vec3 center, float radius, Element element, int restoreTicks) {
        BlockState state = ElementBlocks.wallBlock(element);
        BlockPos origin = BlockPos.containing(center);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int spacing = Math.max(1, Math.round(Math.min(radius, 6.0F) * 0.6F));
        for (int[] offset : PILLAR_OFFSETS) {
            int height = offset[0] == 0 && offset[1] == 0 ? 4 : 3;
            for (int y = 0; y < height; y++) {
                cursor.set(origin.getX() + offset[0] * spacing, origin.getY() + y, origin.getZ() + offset[1] * spacing);
                TerrainManager.enqueue(level, cursor, state, restoreTicks);
            }
        }
    }
}
