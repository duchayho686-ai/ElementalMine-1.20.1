package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.network.DashMotionPacket;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.SpellCooldownPacket;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.archetype.MobilityDashArchetype;
import com.placeholder.modid.elementalbg.spell.terrain.SpellDestruction;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 0.14.0 held movement skills (slot 3 of every kit). Pressing the key starts the movement, holding it keeps
 * it going for as long as there is mana (a small drain every tick), letting go ends it; the cooldown starts
 * when it ends. A quick tap still gives a short burst ({@link #MIN_TICKS}).
 * <ul>
 *     <li>FLY: dashes, phase, pounce, flight and the gravity block ride steer freely along the look (up and
 *     down too), hurting what they pass through.</li>
 *     <li>SURF: water / ice ride on the ground.</li>
 *     <li>LEAP: jump, glide while held, plunge and slam on release.</li>
 *     <li>BLINK: teleports chain while held (one every {@link #BLINK_EVERY} ticks); the distance follows the
 *     crosshair, up to {@link MobilityDashArchetype#blinkRange}.</li>
 * </ul>
 * Movement is applied by the client (one {@link DashMotionPacket} to start, one to stop); the trail VFX is
 * one {@link SpellFxPacket} at the start and one at the end. All state lives in the player capability.
 */
public final class MobilityChannel {
    public static final int MIN_TICKS = 8;
    /** Safety cap (creative mode has endless mana). */
    public static final int MAX_TICKS = 1200;
    public static final int BLINK_EVERY = 12;
    private static final int HIT_EVERY = 5;
    private static final String HIT_KEY = ElementalBG.MODID + "_chan_hit";

    public enum Kind { FLY, SURF, LEAP, BLINK }

    private MobilityChannel() {
    }

    @javax.annotation.Nullable
    public static Kind kind(SpellShape shape) {
        if (shape.getArchetype() != SpellArchetype.MOBILITY_DASH) {
            return null;
        }
        return switch (shape) {
            case BLINK, VOID_GATE, SHADOW_BEHIND -> Kind.BLINK;
            case SURF, ICE_SLIDE -> Kind.SURF;
            case LEAP -> Kind.LEAP;
            // instant by nature: rewind jumps back in time, swap trades places once
            case REWIND, SWAP_PLACES -> null;
            default -> Kind.FLY;
        };
    }

    public static boolean channels(Spell spell) {
        return kind(spell.getShape()) != null;
    }

    public static float flySpeed(Spell spell) {
        return switch (spell.getShape()) {
            case FLIGHT -> clamp(spell.getSpeed() * 0.45F, 0.6F, 1.05F);
            case BLOCK_RIDE -> 0.85F;
            default -> clamp(spell.getSpeed() * 0.55F, 0.7F, 1.25F);
        };
    }

    /** Mana per tick while held (about 70% of the cast cost per second). */
    public static float drainPerTick(Spell spell) {
        return Math.max(0.3F, spell.getManaCost() * 0.035F);
    }

    // ------------------------------------------------------------------ start

    /** Called by the mobility archetype once the wind-up is over. */
    public static void start(SpellContext ctx) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Kind kind = kind(spell.getShape());
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (kind == null || data == null) {
            return;
        }
        long now = ctx.gameTime();
        data.startChannel(spell.getId(), now);
        data.grantNoFall(now + 60);
        player.resetFallDistance();
        int block = 0;
        switch (kind) {
            case FLY -> {
                if (spell.getShape() == SpellShape.BLOCK_RIDE) {
                    block = liftBlock(ctx);
                    data.setChannelBlock(block);
                    player.setDeltaMovement(player.getDeltaMovement().add(0.0D, 0.55D, 0.0D));
                    player.hurtMarked = true;
                }
                motion(player, DashMotionPacket.FLY_CHANNEL, flySpeed(spell));
            }
            case SURF -> motion(player, DashMotionPacket.SURF_CHANNEL, spell.getSpeed());
            case LEAP -> {
                Vec3 look = ctx.look();
                Vec3 flat = new Vec3(look.x, 0.0D, look.z);
                flat = flat.lengthSqr() < 1.0E-4D ? Vec3.ZERO : flat.normalize().scale(spell.getSpeed() * 0.6D);
                player.setDeltaMovement(flat.x, 1.15D, flat.z);
                player.hurtMarked = true;
                data.setPendingSlam(spell.getId());
                motion(player, DashMotionPacket.GLIDE_CHANNEL, Math.max(0.6F, spell.getSpeed() * 0.4F));
            }
            case BLINK -> {
                MobilityDashArchetype.channelBlink(ctx, true);
                data.setChannelNextStep(now + BLINK_EVERY);
            }
        }
        if (spell.getShape() == SpellShape.PHASE) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        }
        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_CHANNEL, player.position(), player.getYRot(), player.getXRot(),
                player.getId(), block);
    }

    private static void motion(ServerPlayer player, int mode, float speed) {
        Vec3 look = player.getLookAngle();
        ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(mode, (float) look.x, (float) look.y, (float) look.z,
                speed, 255));
    }

    // ------------------------------------------------------------------ tick / release / stop

    public static void requestRelease(ServerPlayer player) {
        ElementalProgressionCapability.get(player).ifPresent(data -> data.setChannelReleaseRequested(true));
    }

    public static void tick(ServerPlayer player, ElementalProgression data, long now) {
        Spell spell = SpellRegistry.get(data.getChannelSpell());
        if (spell == null) {
            data.endChannel();
            return;
        }
        long elapsed = now - data.getChannelStart();
        if (!player.isAlive() || player.isSpectator() || !data.isCombatMode()
                || player.hasEffect(ElementalBGRegistries.STUNNED.get())
                || player.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())
                || (data.isChannelReleaseRequested() && elapsed >= MIN_TICKS)
                || elapsed >= MAX_TICKS) {
            stop(player, data, spell, false);
            return;
        }
        if (!player.getAbilities().instabuild && elapsed > 0 && !data.tryConsumeMana(drainPerTick(spell) * Mastery.manaCost(data, spell) / Math.max(0.01F, spell.getManaCost()), now)) {
            stop(player, data, spell, true);
            return;
        }
        Kind kind = kind(spell.getShape());
        data.grantNoFall(now + 60);
        player.resetFallDistance();
        if (kind == Kind.FLY || kind == Kind.LEAP) {
            // keeps a dedicated server's "flying is not enabled" check quiet while the client steers the flight
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 6, 0, false, false, false));
        }
        if (spell.getShape() == SpellShape.PHASE && elapsed % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
        }
        if (kind == Kind.BLINK) {
            if (now >= data.getChannelNextStep()) {
                MobilityDashArchetype.channelBlink(SpellContext.of(player, spell), false);
                data.setChannelNextStep(now + BLINK_EVERY);
            }
            return;
        }
        if (elapsed % HIT_EVERY == 0) {
            hitAround(SpellContext.of(player, spell), now);
        }
        if (player.tickCount % 2 == 0) {
            ElementalProgressionCapability.syncStats(player, data);
        }
    }

    /** Whatever the mover passes through takes a hit (each target at most twice a second). */
    private static void hitAround(SpellContext ctx, long now) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 center = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        double r = Math.min(4.5D, 1.2D + spell.getRadius() * 0.35D);
        for (LivingEntity target : SpellTargeting.inSphere(ctx, center, r, Math.min(8, spell.getMaxTargets()))) {
            if (target.getPersistentData().getLong(HIT_KEY) > now) {
                continue;
            }
            target.getPersistentData().putLong(HIT_KEY, now + 10);
            if (SpellDamage.hurt(ctx, target, spell.getDamage() * 0.45F, null)) {
                SpellDamage.knockbackFrom(target, center, spell.getKnockback() * 0.6F);
            }
        }
    }

    public static void stop(ServerPlayer player, ElementalProgression data, Spell spell, boolean outOfMana) {
        long now = player.level().getGameTime();
        Kind kind = kind(spell.getShape());
        int block = data.getChannelBlock();
        data.endChannel();
        SpellContext ctx = SpellContext.of(player, spell);
        if (kind == Kind.LEAP) {
            ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.DIVE, 0.0F, -1.0F, 0.0F, 1.6F, 60));
        } else if (kind != Kind.BLINK) {
            ElementalBGNetwork.sendToPlayer(player, new DashMotionPacket(DashMotionPacket.STOP, 0.0F, 0.0F, 0.0F, 0.0F, 0));
        }
        if (kind == Kind.FLY || kind == Kind.LEAP) {
            MobEffectInstance lev = player.getEffect(MobEffects.LEVITATION);
            if (lev != null && lev.getAmplifier() == 0 && lev.getDuration() <= 6) {
                player.removeEffect(MobEffects.LEVITATION);
            }
        }
        data.grantNoFall(now + 80);
        player.resetFallDistance();
        if (spell.getShape() == SpellShape.CLAW_POUNCE) {
            MobilityDashArchetype.pounceFinish(ctx);
        } else if (spell.getShape() == SpellShape.BLOCK_RIDE) {
            dropBlock(ctx, block);
        }
        if (!ElmGameRules.noCooldown(player)) {
            int cd = Mastery.cooldown(data, spell);
            data.setCooldown(spell.getId(), now, cd);
            ElementalBGNetwork.sendToPlayer(player, new SpellCooldownPacket(spell.getId(), cd));
        }
        ElementalProgressionCapability.syncStats(player, data);
        SpellFx.send(ctx.level(), spell, SpellFxPacket.FX_CHANNEL_END, player.position(), player.getYRot(), player.getXRot(),
                player.getId(), 0);
        if (outOfMana) {
            player.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".cast.channel_mana")
                    .withStyle(ChatFormatting.RED), true);
        }
    }

    // ------------------------------------------------------------------ gravity block ride

    /**
     * Pulls a block out of the ground under the caster (or under the crosshair) to ride on. The hole is
     * restored later like any spell terrain; if nothing can be lifted the ride uses a block of crying obsidian
     * conjured from nothing. Returns the block state id the client draws.
     */
    private static int liftBlock(SpellContext ctx) {
        ServerPlayer player = ctx.caster();
        BlockPos pick = null;
        BlockPos below = player.blockPosition().below();
        for (int i = 0; i < 4 && pick == null; i++) {
            BlockPos p = below.below(i);
            if (liftable(ctx, p)) {
                pick = p;
            }
        }
        if (pick == null) {
            Vec3 eye = ctx.eye();
            BlockHitResult hit = ctx.level().clip(new ClipContext(eye, eye.add(ctx.look().scale(8.0D)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS && liftable(ctx, hit.getBlockPos())) {
                pick = hit.getBlockPos();
            }
        }
        BlockState state;
        if (pick != null) {
            state = ctx.level().getBlockState(pick);
            if (TerrainManager.enabled()) {
                TerrainManager.enqueue(ctx.level(), pick, Blocks.AIR.defaultBlockState(),
                        com.placeholder.modid.elementalbg.ElementalBGConfig.TERRAIN_RESTORE_SECONDS.get() * 20,
                        SpellDestruction.maxHardness(ctx.spell().getElement()));
            }
        } else {
            state = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        }
        return Block.getId(state);
    }

    private static boolean liftable(SpellContext ctx, BlockPos pos) {
        BlockState state = ctx.level().getBlockState(pos);
        return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity()
                && state.isCollisionShapeFullBlock(ctx.level(), pos)
                && state.getDestroySpeed(ctx.level(), pos) >= 0.0F
                && state.getDestroySpeed(ctx.level(), pos) <= SpellDestruction.maxHardness(ctx.spell().getElement());
    }

    /** Letting go: the block slams down under the rider and shatters (its hole in the ground refills later). */
    private static void dropBlock(SpellContext ctx, int block) {
        Spell spell = ctx.spell();
        ServerPlayer player = ctx.caster();
        Vec3 at = player.position();
        BlockHitResult hit = ctx.level().clip(new ClipContext(at, at.add(0.0D, -12.0D, 0.0D), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 land = hit.getType() == HitResult.Type.MISS ? at.add(0.0D, -1.0D, 0.0D) : hit.getLocation();
        for (LivingEntity target : SpellTargeting.inSphere(ctx, land, spell.getRadius(), spell.getMaxTargets())) {
            SpellDamage.hurt(ctx, target, spell.getDamage(), null);
            SpellDamage.knockbackFrom(target, land, spell.getKnockback());
        }
        if (block != 0) {
            ctx.level().levelEvent(2001, BlockPos.containing(land), block);
        }
        SpellFx.send(ctx, SpellFxPacket.FX_IMPACT, land);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
