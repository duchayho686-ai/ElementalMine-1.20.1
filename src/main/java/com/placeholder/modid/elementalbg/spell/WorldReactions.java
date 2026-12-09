package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.UUID;

/**
 * 0.22.0: the world reacts to spells.
 * <ul>
 *     <li>Frost spells freeze water around where they land (temporary ice you can walk on); in combat mode a frost
 *     deck also freezes water under your steps.</li>
 *     <li>Fire spells set grass on fire: the flames spread outward over the grass for a few seconds, burn the small
 *     plants (they grow back) and ignite enemies standing in them. No fire blocks are placed.</li>
 *     <li>Storm spells hit harder in the rain (x1.25) and in a thunderstorm (x1.4), with an extra sky bolt.</li>
 *     <li>Earth spells raise a short temporary wall behind the enemy they hit.</li>
 * </ul>
 * Every block change goes through {@link TerrainManager} (budgeted, restored later). Throttles live in the
 * caster's persistentData; grass fires are plain records in a fixed pool, one packet when a fire starts.
 */
public final class WorldReactions {
    private static final String KEY_FROST = "elm_wr_frost";
    private static final String KEY_FIRE = "elm_wr_fire";
    private static final String KEY_WALL = "elm_wr_wall";
    private static final String KEY_STORM = "elm_wr_storm";

    private static final int FROST_COOLDOWN = 10;
    private static final int FROST_RESTORE = 400;
    private static final int MAX_ICE_PER_EVENT = 80;
    private static final int FIRE_COOLDOWN = 40;
    private static final int FIRE_LIFE = 160;
    private static final int PLANT_RESTORE = 600;
    private static final int MAX_PLANTS_PER_FIRE = 40;
    private static final int WALL_COOLDOWN = 60;
    private static final int WALL_RESTORE = 160;
    private static final int STORM_FX_COOLDOWN = 30;

    private static final int MAX_FIRES = 24;
    private static final int FIRE_PULSE = 10;
    private static final int MAX_FIRE_TARGETS = 8;
    private static final Fire[] FIRES = new Fire[MAX_FIRES];
    private static int fireCount;

    static {
        for (int i = 0; i < MAX_FIRES; i++) {
            FIRES[i] = new Fire();
        }
    }

    private WorldReactions() {
    }

    private static boolean enabled() {
        return TerrainManager.enabled();
    }

    /** True (and arms the throttle) when the caster's {@code key} cooldown is over. */
    private static boolean ready(ServerPlayer caster, String key, int cooldown, long now) {
        CompoundTag tag = caster.getPersistentData();
        if (now < tag.getLong(key)) {
            return false;
        }
        tag.putLong(key, now + cooldown);
        return true;
    }

    // ================================================================== hooks

    /** A direct (non-secondary) spell hit on {@code target}. */
    static void onHit(SpellContext ctx, LivingEntity target) {
        ElementNature n = ElementNature.of(ctx.spell().getElement().getId());
        switch (n) {
            case FROST -> freezeWater(ctx, target.position());
            case BLAZE, MAGMA -> igniteGrass(ctx, target.position());
            default -> {
            }
        }
        if ("earth".equals(ctx.spell().getElement().getId())) {
            raiseWall(ctx, target);
        }
    }

    /** A spell landing on a point (projectile explosion, zone centre, beam tip), with or without a target. */
    public static void onImpact(SpellContext ctx, Vec3 point) {
        ElementNature n = ElementNature.of(ctx.spell().getElement().getId());
        switch (n) {
            case FROST -> freezeWater(ctx, point);
            case BLAZE, MAGMA -> igniteGrass(ctx, point);
            default -> {
            }
        }
    }

    /** Storm damage factor from the weather at the target, with an extra sky bolt now and then. */
    static float weatherFactor(SpellContext ctx, LivingEntity target) {
        if (ElementNature.of(ctx.spell().getElement().getId()) != ElementNature.THUNDER) {
            return 1.0F;
        }
        ServerLevel level = ctx.level();
        if (!level.isRaining()) {
            return 1.0F;
        }
        BlockPos pos = target.blockPosition();
        boolean thunder = level.isThundering();
        if (!thunder && !level.isRainingAt(pos.above())) {
            return 1.0F;
        }
        if (ready(ctx.caster(), KEY_STORM, STORM_FX_COOLDOWN, level.getGameTime())) {
            SpellFx.send(level, ctx.spell(), SpellFxPacket.FX_STRIKE, target.position(), 0.0F, 0.0F,
                    ctx.caster().getId(), thunder ? 1 : 0);
        }
        return thunder ? 1.4F : 1.25F;
    }

    // ================================================================== frost

    private static void freezeWater(SpellContext ctx, Vec3 point) {
        ServerLevel level = ctx.level();
        if (!enabled() || !ready(ctx.caster(), KEY_FROST, FROST_COOLDOWN, level.getGameTime())) {
            return;
        }
        int r = Mth.clamp(Math.round(2.5F + ctx.spell().getRadius() * 0.3F), 3, 6);
        int cx = Mth.floor(point.x);
        int cy = Mth.floor(point.y);
        int cz = Mth.floor(point.z);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState ice = Blocks.ICE.defaultBlockState();
        int placed = 0;
        for (int dx = -r; dx <= r && placed < MAX_ICE_PER_EVENT; dx++) {
            for (int dz = -r; dz <= r && placed < MAX_ICE_PER_EVENT; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                // the water surface: the highest source block with no fluid above, from a little above the impact
                // (a shot that lands on the bottom of a pond still freezes its surface) down to a little below
                for (int dy = 6; dy >= -3; dy--) {
                    m.set(cx + dx, cy + dy, cz + dz);
                    BlockState s = level.getBlockState(m);
                    if (s.is(Blocks.WATER) && s.getFluidState().isSource()) {
                        if (level.getBlockState(m.above()).getFluidState().isEmpty()) {
                            TerrainManager.enqueue(level, m.immutable(), ice, FROST_RESTORE);
                            placed++;
                        }
                        break;
                    }
                }
            }
        }
    }

    /**
     * In combat mode with a frost element in the deck, water freezes under the player's steps (vanilla frosted ice,
     * melts by itself). Called every player tick; cheap unless the player stands next to water.
     */
    public static void frostWalk(ServerPlayer player, ElementalProgression data) {
        if (!data.isCombatMode() || !player.onGround() || (player.tickCount & 1) != 0
                || !enabled() || player.isSpectator()) {
            return;
        }
        BlockPos below = player.blockPosition().below();
        if (!player.level().getFluidState(below).is(FluidTags.WATER)
                && !player.level().getFluidState(below.offset(Mth.floor(player.getDeltaMovement().x * 4.0D), 0,
                Mth.floor(player.getDeltaMovement().z * 4.0D))).is(FluidTags.WATER)) {
            // only near water; the shore check above looks a step ahead
            if (!nearWater(player.level(), below)) {
                return;
            }
        }
        if (!deckHas(data, ElementNature.FROST)) {
            return;
        }
        FrostWalkerEnchantment.onEntityMoved(player, player.level(), player.blockPosition(), 1);
    }

    private static boolean nearWater(Level level, BlockPos below) {
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                if (level.getFluidState(below.offset(dx, 0, dz)).is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean deckHas(ElementalProgression data, ElementNature nature) {
        for (String key : data.getDeck()) {
            if (key == null || key.isEmpty()) {
                continue;
            }
            Spell spell = SpellRegistry.get(key);
            if (spell != null && ElementNature.of(spell.getElement().getId()) == nature) {
                return true;
            }
        }
        return false;
    }

    // ================================================================== fire on grass

    private static boolean burnable(BlockState s) {
        return s.is(Blocks.GRASS) || s.is(Blocks.FERN) || s.is(BlockTags.SMALL_FLOWERS);
    }

    private static void igniteGrass(SpellContext ctx, Vec3 point) {
        ServerLevel level = ctx.level();
        if (!enabled()) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag tag = ctx.caster().getPersistentData();
        if (now < tag.getLong(KEY_FIRE)) {
            return;
        }
        int r = Mth.clamp(Math.round(3.0F + ctx.spell().getRadius() * 0.3F), 4, 7);
        int cx = Mth.floor(point.x);
        int cy = Mth.floor(point.y);
        int cz = Mth.floor(point.z);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // needs grass under the impact (a quick 3x3 look) before anything else
        int grass = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (grassTop(level, m, cx + dx, cy, cz + dz) != Integer.MIN_VALUE) {
                    grass++;
                }
            }
        }
        if (grass < 3) {
            return;
        }
        tag.putLong(KEY_FIRE, now + FIRE_COOLDOWN);
        int plants = 0;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -r; dx <= r && plants < MAX_PLANTS_PER_FIRE; dx++) {
            for (int dz = -r; dz <= r && plants < MAX_PLANTS_PER_FIRE; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                int top = grassTop(level, m, cx + dx, cy, cz + dz);
                if (top == Integer.MIN_VALUE) {
                    continue;
                }
                m.set(cx + dx, top + 1, cz + dz);
                if (burnable(level.getBlockState(m))) {
                    TerrainManager.enqueue(level, m.immutable(), air, PLANT_RESTORE + (dx * dx + dz * dz) * 4);
                    plants++;
                }
            }
        }
        Vec3 center = new Vec3(point.x, cy, point.z);
        int y = grassTop(level, m, cx, cy, cz);
        if (y != Integer.MIN_VALUE) {
            center = new Vec3(point.x, y + 1.0D, point.z);
        }
        startFire(ctx, center, r, now);
    }

    /** Y of the grass block of a column near {@code cy} (within -3..+1), or {@link Integer#MIN_VALUE}. */
    private static int grassTop(ServerLevel level, BlockPos.MutableBlockPos m, int x, int cy, int z) {
        for (int dy = 1; dy >= -3; dy--) {
            m.set(x, cy + dy, z);
            BlockState s = level.getBlockState(m);
            if (s.is(Blocks.GRASS_BLOCK)) {
                return cy + dy;
            }
            if (!s.isAir() && !burnable(s)) {
                return Integer.MIN_VALUE;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static void startFire(SpellContext ctx, Vec3 center, int radius, long now) {
        Fire f;
        if (fireCount < MAX_FIRES) {
            f = FIRES[fireCount++];
        } else {
            f = FIRES[0];
            for (int i = 1; i < MAX_FIRES; i++) {
                if (FIRES[i].endTick < f.endTick) {
                    f = FIRES[i];
                }
            }
        }
        f.owner = ctx.caster().getUUID();
        f.dimension = ctx.level().dimension();
        f.spell = ctx.spell();
        f.pos = center;
        f.radius = radius;
        f.startTick = now;
        f.endTick = now + FIRE_LIFE;
        SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_GRASS_FIRE, center, 0.0F, 0.0F, ctx.caster().getId(),
                FIRE_LIFE | (radius << 12));
    }

    /** Spread radius of a fire {@code t} ticks after it started (the client draws the same front). */
    public static float fireFront(float t, float radius) {
        return radius * Mth.clamp(0.15F + t / 45.0F, 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient() || fireCount == 0
                || !(event.level instanceof ServerLevel level) || level.getGameTime() % FIRE_PULSE != 0) {
            return;
        }
        long now = level.getGameTime();
        ResourceKey<Level> dim = level.dimension();
        for (int i = 0; i < fireCount; ) {
            Fire f = FIRES[i];
            if (f.dimension != dim) {
                i++;
                continue;
            }
            if (now >= f.endTick || !burn(level, f, now)) {
                removeAt(i);
                continue;
            }
            i++;
        }
    }

    /** Ignites enemies standing on grass inside the fire front; false when the caster is gone. */
    private static boolean burn(ServerLevel level, Fire f, long now) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(f.owner);
        if (caster == null || !caster.isAlive() || caster.level() != level) {
            return false;
        }
        if (!level.isLoaded(BlockPos.containing(f.pos))) {
            return true;
        }
        float front = fireFront(now - f.startTick, f.radius);
        SpellContext ctx = SpellContext.of(caster, f.spell, 1.0F);
        AABB box = new AABB(f.pos.x - front, f.pos.y - 2.0D, f.pos.z - front, f.pos.x + front, f.pos.y + 2.5D,
                f.pos.z + front);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != caster && e.onGround() && ctx.canAffect(e));
        int hit = 0;
        for (LivingEntity e : list) {
            if (hit >= MAX_FIRE_TARGETS) {
                break;
            }
            double dx = e.getX() - f.pos.x;
            double dz = e.getZ() - f.pos.z;
            if (dx * dx + dz * dz > front * front || e.fireImmune()) {
                continue;
            }
            BlockState ground = level.getBlockState(e.blockPosition().below());
            if (!ground.is(Blocks.GRASS_BLOCK) && !burnable(level.getBlockState(e.blockPosition()))) {
                continue;
            }
            e.setSecondsOnFire(4);
            hit++;
        }
        return true;
    }

    private static void removeAt(int i) {
        Fire dead = FIRES[i];
        dead.owner = null;
        dead.spell = null;
        int last = --fireCount;
        FIRES[i] = FIRES[last];
        FIRES[last] = dead;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        for (int i = 0; i < fireCount; i++) {
            FIRES[i].owner = null;
            FIRES[i].spell = null;
        }
        fireCount = 0;
    }

    public static int activeFires() {
        return fireCount;
    }

    private static final class Fire {
        UUID owner;
        ResourceKey<Level> dimension;
        Spell spell;
        Vec3 pos;
        int radius;
        long startTick;
        long endTick;
    }

    // ================================================================== earth wall

    private static void raiseWall(SpellContext ctx, LivingEntity target) {
        ServerLevel level = ctx.level();
        ServerPlayer caster = ctx.caster();
        if (!enabled() || ctx.spell().getDamage() <= 0.0F) {
            return;
        }
        double dx = target.getX() - caster.getX();
        double dz = target.getZ() - caster.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 2.5D || !ready(caster, KEY_WALL, WALL_COOLDOWN, level.getGameTime())) {
            return;
        }
        dx /= len;
        dz /= len;
        // behind the target, seen from the caster: it is pushed into the wall and cannot back off
        double wx = target.getX() + dx * 1.6D;
        double wz = target.getZ() + dz * 1.6D;
        double px = -dz;
        double pz = dx;
        int baseY = Mth.floor(target.getY());
        BlockState wall = Blocks.PACKED_MUD.defaultBlockState();
        BlockState top = Blocks.COARSE_DIRT.defaultBlockState();
        AABB around = new AABB(wx - 3.5D, baseY - 1.0D, wz - 3.5D, wx + 3.5D, baseY + 4.0D, wz + 3.5D);
        List<LivingEntity> bodies = level.getEntitiesOfClass(LivingEntity.class, around);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int lastX = Integer.MIN_VALUE;
        int lastZ = Integer.MIN_VALUE;
        for (int w = -2; w <= 2; w++) {
            int bx = Mth.floor(wx + px * w);
            int bz = Mth.floor(wz + pz * w);
            if (bx == lastX && bz == lastZ) {
                continue;
            }
            lastX = bx;
            lastZ = bz;
            int ground = groundY(level, m, bx, baseY, bz);
            if (ground == Integer.MIN_VALUE) {
                continue;
            }
            for (int h = 1; h <= 3; h++) {
                BlockPos p = new BlockPos(bx, ground + h, bz);
                if (blocked(bodies, p)) {
                    continue;
                }
                TerrainManager.enqueue(level, p, h == 3 ? top : wall, WALL_RESTORE + w * w * 4);
            }
        }
    }

    private static int groundY(ServerLevel level, BlockPos.MutableBlockPos m, int x, int y, int z) {
        for (int dy = 1; dy >= -3; dy--) {
            m.set(x, y + dy, z);
            BlockState s = level.getBlockState(m);
            if (!s.isAir() && !s.canBeReplaced() && s.getFluidState().isEmpty()) {
                return y + dy;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean blocked(List<LivingEntity> bodies, BlockPos p) {
        AABB box = new AABB(p);
        for (LivingEntity e : bodies) {
            if (e.getBoundingBox().intersects(box)) {
                return true;
            }
        }
        return false;
    }
}
