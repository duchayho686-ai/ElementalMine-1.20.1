package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

/**
 * 0.20.0: 4th stage of every spell ("Hậu quả"): where a spell hit lands, the element leaves an aftermath for a few
 * seconds (burning ground, puddle, thorns, residual arcs, frost field...) that keeps hurting enemies standing in it.
 * <ul>
 *     <li>No entity: the aftermaths are plain records in a fixed pool of {@value #MAX_TOTAL}, ticked by math (sphere
 *     query) every {@value #PULSE} ticks, at most {@value #MAX_TARGETS} targets per pulse.</li>
 *     <li>One packet when an aftermath starts; the client draws it alone for its whole life.</li>
 *     <li>At most {@value #MAX_PER_CASTER} per caster, and a new hit next to a live aftermath of the same spell starts
 *     none (zones and beams that hit many times do not stack them).</li>
 *     <li>Its damage is "secondary": it never starts another aftermath, burst or on-hit mechanic.</li>
 * </ul>
 * World effect data (not player data), emptied on server stop.
 */
public final class Aftermath {
    private static final int MAX_TOTAL = 128;
    private static final int MAX_PER_CASTER = 6;
    private static final int PULSE = 10;
    private static final int MAX_TARGETS = 8;

    private static final Entry[] POOL = new Entry[MAX_TOTAL];
    private static int count;

    static {
        for (int i = 0; i < MAX_TOTAL; i++) {
            POOL[i] = new Entry();
        }
    }

    private Aftermath() {
    }

    /** Life of an aftermath in ticks (shared with the client painter through the packet). */
    public static int life(Spell spell) {
        if (spell.isUltra()) {
            return 200;
        }
        return spell.isUltimate() ? 150 : 70;
    }

    public static float radius(Spell spell, int resonance) {
        float r = HitBurst.radius(spell) * 1.15F;
        if (spell.isUltra()) {
            r = Math.max(r, Math.min(12.0F, spell.getRadius() * 0.4F));
        } else if (spell.isUltimate()) {
            r = Math.max(r, Math.min(9.0F, spell.getRadius() * 0.35F));
        }
        return r * (1.0F + 0.15F * resonance);
    }

    static void onHit(SpellContext ctx, LivingEntity target) {
        Spell spell = ctx.spell();
        if (spell.getDamage() <= 0.0F) {
            return;
        }
        ServerLevel level = ctx.level();
        ServerPlayer caster = ctx.caster();
        UUID owner = caster.getUUID();
        long now = level.getGameTime();
        Vec3 pos = groundBelow(level, target.position());
        int mine = 0;
        for (int i = 0; i < count; i++) {
            Entry e = POOL[i];
            if (!owner.equals(e.owner)) {
                continue;
            }
            mine++;
            if (e.spell == spell && e.dimension == level.dimension()) {
                double reach = Math.max(2.5D, e.radius * 1.2D);
                if (e.pos.distanceToSqr(pos) < reach * reach) {
                    return;
                }
            }
        }
        if (mine >= MAX_PER_CASTER) {
            return;
        }
        int resonance = ElementalProgressionCapability.get(caster).map(d -> d.getResonance(spell.getElement().getNetworkIndex()))
                .orElse(0);
        Entry e;
        if (count < MAX_TOTAL) {
            e = POOL[count++];
        } else {
            // pool full: replace the aftermath closest to its end
            e = POOL[0];
            for (int i = 1; i < MAX_TOTAL; i++) {
                if (POOL[i].endTick < e.endTick) {
                    e = POOL[i];
                }
            }
        }
        int life = life(spell);
        float r = radius(spell, resonance);
        e.owner = owner;
        e.dimension = level.dimension();
        e.spell = spell;
        e.pos = pos;
        e.radius = r;
        e.endTick = now + life;
        e.nextPulse = now + PULSE;
        e.damageMultiplier = ctx.damageMultiplier();
        e.damage = Math.max(0.5F, spell.getDamage() * (spell.isUltimate() ? 0.05F : 0.08F));
        SpellFx.send(level, spell, SpellFxPacket.FX_AFTERMATH, pos, caster.getYRot(), 0.0F, caster.getId(),
                life | (Math.min(255, Math.round(r * 8.0F)) << 12));
    }

    private static Vec3 groundBelow(ServerLevel level, Vec3 p) {
        BlockPos.MutableBlockPos m = BlockPos.containing(p).mutable();
        for (int i = 0; i < 6; i++) {
            if (!level.getBlockState(m.below()).getCollisionShape(level, m.below()).isEmpty()) {
                return new Vec3(p.x, m.getY(), p.z);
            }
            m.move(0, -1, 0);
        }
        return p;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient() || count == 0
                || !(event.level instanceof ServerLevel level) || level.getGameTime() % 5 != 0) {
            return;
        }
        long now = level.getGameTime();
        ResourceKey<Level> dim = level.dimension();
        for (int i = 0; i < count; ) {
            Entry e = POOL[i];
            if (e.dimension != dim) {
                i++;
                continue;
            }
            if (now >= e.endTick) {
                removeAt(i);
                continue;
            }
            if (now >= e.nextPulse) {
                e.nextPulse = now + PULSE;
                if (!pulse(level, e)) {
                    removeAt(i);
                    continue;
                }
            }
            i++;
        }
    }

    /** One damage pulse; false when the caster is gone (the aftermath ends with it). */
    private static boolean pulse(ServerLevel level, Entry e) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(e.owner);
        if (caster == null || !caster.isAlive() || caster.level() != level) {
            return false;
        }
        if (!level.isLoaded(BlockPos.containing(e.pos))) {
            return true;
        }
        SpellContext ctx = SpellContext.of(caster, e.spell, e.damageMultiplier);
        Vec3 center = e.pos.add(0.0D, 0.8D, 0.0D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, e.radius, MAX_TARGETS)) {
            if (target == caster) {
                continue;
            }
            if (SpellDamage.hurtSecondary(ctx, target, e.damage, null)) {
                linger(e.spell, target);
            }
        }
        return true;
    }

    /** A light extra per nature on every pulse hit (the spell's own status is applied by the hit already). */
    private static void linger(Spell spell, LivingEntity target) {
        switch (ElementNature.of(spell.getElement().getId())) {
            case BLAZE, MAGMA -> target.setSecondsOnFire(Math.max(2, target.getRemainingFireTicks() / 20));
            case FROST -> target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 40, target.getTicksFrozen() + 20));
            case TIDE, CORROSIVE, VERDANT, STONE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 0,
                    false, false));
            case SHADOW, VOID -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 0, false, false));
            case GALE -> SpellDamage.impulse(target, 0.0D, 0.18D, 0.0D);
            default -> {
            }
        }
    }

    private static void removeAt(int i) {
        Entry dead = POOL[i];
        dead.owner = null;
        dead.spell = null;
        int last = --count;
        POOL[i] = POOL[last];
        POOL[last] = dead;
    }

    /** Ends every aftermath of a caster (used by /elm clear). */
    public static void clear(UUID owner) {
        for (int i = 0; i < count; ) {
            if (owner.equals(POOL[i].owner)) {
                removeAt(i);
            } else {
                i++;
            }
        }
    }

    public static int activeCount() {
        return count;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        for (int i = 0; i < count; i++) {
            POOL[i].owner = null;
            POOL[i].spell = null;
        }
        count = 0;
    }

    private static final class Entry {
        UUID owner;
        ResourceKey<Level> dimension;
        Spell spell;
        Vec3 pos = Vec3.ZERO;
        float radius;
        long endTick;
        long nextPulse;
        float damageMultiplier;
        float damage;
    }
}
