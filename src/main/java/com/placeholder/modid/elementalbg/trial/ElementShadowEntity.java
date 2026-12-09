package com.placeholder.modid.elementalbg.trial;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementTier;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.ElementReactions;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellArchetype;
import com.placeholder.modid.elementalbg.spell.SpellCaster;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.archetype.SpellArchetypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * 0.24.0: Element Shadow, the opponent of an awakening trial (and later the mirror self of an element gate). It wears
 * its owner's skin, darkened, with eyes of the element, and fights with that element's real spells cast through a
 * {@link ShadowPuppet}: slots 1-4 (projectile, beam, zone) and, from the Enlightenment trial on, the Ultimate. Server AI:
 * strafes 5-12 blocks from its owner, steps in for a melee swing when close, dashes sideways now and then, and casts
 * every 2.5-3.5 s after a visible wind-up. It only ever fights its owner and is never saved to disk.
 */
public class ElementShadowEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> ELEMENT = SynchedEntityData.defineId(ElementShadowEntity.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(ElementShadowEntity.class,
            EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(ElementShadowEntity.class,
            EntityDataSerializers.INT);
    /** Damage of the shadow's spells per trial tier (1..3): spells are tuned against mobs, the shadow fights a player. */
    private static final float[] SPELL_POWER = {0.0F, 0.30F, 0.40F, 0.52F};
    /** Ticks between casts per tier (a random 0-19 is added; 15 less when below 40% health). */
    private static final int[] CAST_GAP = {0, 70, 60, 50};
    private static final float[] BASE_HEALTH = {0.0F, 120.0F, 200.0F, 300.0F};

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    @Nullable
    private ShadowPuppet puppet;
    private int castTimer = 70;
    private int ultimateTimer = 260;
    private int dashTimer = 90;
    @Nullable
    private Spell charging;
    private int chargeLeft;
    private int lostTicks;
    /** 0.25.0: true when this shadow is the opponent of a gate duel (not an awakening trial). Server only. */
    private boolean gateMode;

    public ElementShadowEntity(EntityType<? extends ElementShadowEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setPersistenceRequired();
        getPersistentData().putBoolean(ElementalBG.MODID + "_boss", true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ELEMENT, "fire");
        entityData.define(OWNER, Optional.empty());
        entityData.define(TIER, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DuelGoal(this));
    }

    /** Server: binds the shadow to its owner and the tier being tried; health grows with tier and element rarity. */
    public void setup(ServerPlayer owner, Element element, int tier) {
        entityData.set(ELEMENT, element.getId());
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(TIER, Mth.clamp(tier, 1, 3));
        float rarity = switch (element.getTier()) {
            case STARTER, BASIC -> 0.0F;
            case COMMON_FUSION -> 0.15F;
            case RARE -> 0.28F;
            case SUPERIOR -> 0.40F;
        };
        double hp = BASE_HEALTH[getTier()] * (1.0F + rarity);
        var attr = getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.setBaseValue(hp);
        }
        setHealth((float) hp);
        setCustomName(Component.translatable("entity." + ElementalBG.MODID + ".element_shadow.named",
                Component.translatable("element." + ElementalBG.MODID + "." + element.getId()), owner.getGameProfile().getName()));
        bossBar.setName(getDisplayName());
        bossBar.setColor(barColor(ElementReactions.of(element)));
        getPersistentData().putByte("elm_ess", (byte) ElementReactions.of(element).ordinal());
        setTarget(owner);
    }

    // ------------------------------------------------------------------ data

    public void setGateMode(boolean gate) {
        this.gateMode = gate;
    }

    public boolean isGateMode() {
        return gateMode;
    }

    public String getElementId() {
        return entityData.get(ELEMENT);
    }

    public Element getElement() {
        Element e = ElementRegistry.get(getElementId());
        return e != null ? e : ElementRegistry.get("fire");
    }

    @Nullable
    public UUID getOwnerUuid() {
        return entityData.get(OWNER).orElse(null);
    }

    public int getTier() {
        return Mth.clamp(entityData.get(TIER), 1, 3);
    }

    /** Server: the puppet that casts for this shadow (made on first use). */
    public ShadowPuppet puppet() {
        if (puppet == null) {
            puppet = new ShadowPuppet((ServerLevel) level(), this);
        }
        return puppet;
    }

    @Nullable
    public ServerPlayer owner() {
        UUID id = getOwnerUuid();
        if (id == null || !(level() instanceof ServerLevel sl)) {
            return null;
        }
        ServerPlayer p = sl.getServer().getPlayerList().getPlayer(id);
        return p != null && p.level() == level() ? p : null;
    }

    private static BossEvent.BossBarColor barColor(ElementReactions.Essence e) {
        return switch (e) {
            case HEAT -> BossEvent.BossBarColor.RED;
            case WATER, COLD -> BossEvent.BossBarColor.BLUE;
            case VOLT, LIGHT -> BossEvent.BossBarColor.YELLOW;
            case EARTH, NATURE, AIR -> BossEvent.BossBarColor.GREEN;
            case DARK, ARCANE -> BossEvent.BossBarColor.PURPLE;
            default -> BossEvent.BossBarColor.WHITE;
        };
    }

    // ------------------------------------------------------------------ rules

    @Override
    public boolean shouldBeSaved() {
        return false; // a trial never survives a reload (the trial is lost or restarted)
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity by = source.getEntity();
        if (by == this || by instanceof ShadowPuppet || by instanceof ElementShadowEntity) {
            return false;
        }
        if (by instanceof ServerPlayer p && !p.getUUID().equals(getOwnerUuid()) && !p.isCreative()) {
            return false; // a duel: only the owner may strike the shadow
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean fireImmune() {
        return ElementReactions.of(getElement()) == ElementReactions.Essence.HEAT;
    }

    @Override
    public boolean canFreeze() {
        return ElementReactions.of(getElement()) != ElementReactions.Essence.COLD;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            if (gateMode) {
                com.placeholder.modid.elementalbg.gate.GateDuel.onShadowDown(this);
            } else {
                AwakeningTrial.onShadowDown(this);
            }
        }
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
        }
    }

    private void clientTick() {
        if (tickCount % 3 != 0) {
            return;
        }
        Element e = getElement();
        Vector3f rgb = new Vector3f(e.primaryRed(), e.primaryGreen(), e.primaryBlue());
        double a = tickCount * 0.3D;
        level().addParticle(new DustParticleOptions(rgb, 1.2F), getX() + Math.cos(a) * 0.5D, getY() + 0.1D + (tickCount % 30) * 0.06D,
                getZ() + Math.sin(a) * 0.5D, 0.0D, 0.02D, 0.0D);
        level().addParticle(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5D) * 0.6D, getY() + random.nextDouble() * 1.8D,
                getZ() + (random.nextDouble() - 0.5D) * 0.6D, 0.0D, 0.01D, 0.0D);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        ServerPlayer owner = owner();
        boolean owned = gateMode ? com.placeholder.modid.elementalbg.gate.GateDuel.ownsShadow(owner, this)
                : AwakeningTrial.ownsShadow(owner, this);
        if (tickCount % 20 == 0 && !owned) {
            discard(); // owner gone, dead or the trial ended
            return;
        }
        if (owner == null) {
            return;
        }
        if (getTarget() != owner) {
            setTarget(owner);
        }
        // stuck in a hole, behind a wall or left far below / above: blink back into the fight
        boolean lost = !hasLineOfSight(owner) || Math.abs(getY() - owner.getY()) > 6.0D || distanceToSqr(owner) > 20.0D * 20.0D;
        lostTicks = lost ? lostTicks + 1 : 0;
        if (lostTicks > 60 || getY() < owner.getY() - 12.0D) {
            lostTicks = 0;
            blink(owner);
        }
        ShadowPuppet hands = puppet();
        hands.follow(owner);
        if (charging != null) {
            getNavigation().stop();
            getLookControl().setLookAt(owner, 60.0F, 60.0F);
            if (--chargeLeft <= 0) {
                release(hands, owner, charging);
                charging = null;
                setAggressive(false);
            }
            return;
        }
        boolean enraged = getHealth() < getMaxHealth() * 0.4F;
        if (getTier() >= 2 && --ultimateTimer <= 0 && hasLineOfSight(owner) && distanceToSqr(owner) < 24.0D * 24.0D) {
            Spell ult = SpellRegistry.get(getElement(), ElementalProgression.ULTIMATE_INDEX);
            ultimateTimer = enraged ? 320 : 420;
            if (usable(ult)) {
                beginCast(ult);
                return;
            }
        }
        if (--castTimer <= 0 && hasLineOfSight(owner)) {
            castTimer = CAST_GAP[getTier()] - (enraged ? 15 : 0) + random.nextInt(20);
            Spell s = pickSpell();
            if (s != null) {
                beginCast(s);
            }
        }
        if (--dashTimer <= 0) {
            dashTimer = 70 + random.nextInt(60);
            dash(owner);
        }
    }

    @Nullable
    private Spell pickSpell() {
        Element e = getElement();
        for (int tries = 0; tries < 6; tries++) {
            Spell s = SpellRegistry.get(e, random.nextInt(4));
            if (usable(s)) {
                return s;
            }
        }
        return null;
    }

    /** Spells a shadow can use: attacks only (no dashes, shields or self forms) and never the Ultra. */
    static boolean usable(@Nullable Spell s) {
        if (s == null || s.isUltra()) {
            return false;
        }
        SpellArchetype a = s.getArchetype();
        if (a == SpellArchetype.MOBILITY_DASH || a == SpellArchetype.SHIELD_COUNTER) {
            return false;
        }
        SpellShape shape = s.getShape();
        return shape != SpellShape.PHOENIX_REBIRTH && shape != SpellShape.DRAGON_FORM && shape != SpellShape.ILLUSION_CLONES;
    }

    private void beginCast(Spell spell) {
        int windup = Math.max(4, SpellCaster.windupTicks(spell));
        charging = spell;
        chargeLeft = windup;
        setAggressive(true);
        SpellFx.send((ServerLevel) level(), spell, SpellFxPacket.FX_CHARGE, position(), getYHeadRot(), getXRot(), getId(), windup);
    }

    private void release(ShadowPuppet hands, ServerPlayer owner, Spell spell) {
        if (!owner.isAlive()) {
            return;
        }
        hands.follow(owner);
        SpellContext ctx = SpellContext.of(hands, spell, SPELL_POWER[getTier()]);
        boolean was = com.placeholder.modid.elementalbg.spell.terrain.TerrainManager.suppress(true);
        try {
            SpellArchetypes.get(spell.getArchetype()).execute(ctx);
        } finally {
            com.placeholder.modid.elementalbg.spell.terrain.TerrainManager.suppress(was);
        }
        if (!spell.getArchetype().requiresCharge()) {
            SpellFx.send(ctx, SpellFxPacket.FX_CAST, ctx.eye().add(ctx.look().scale(0.8D)).add(0.0D, -0.3D, 0.0D));
        }
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private void dash(ServerPlayer owner) {
        Vec3 to = owner.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0.0D, to.z);
        if (flat.lengthSqr() < 1.0E-3D) {
            return;
        }
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0.0D, flat.x).scale(random.nextBoolean() ? 1.0D : -1.0D);
        double dist = Math.sqrt(to.x * to.x + to.z * to.z);
        Vec3 push = dist > 14.0D ? flat.scale(1.1D) : side.scale(0.9D).add(flat.scale(dist < 4.0D ? -0.5D : 0.1D));
        setDeltaMovement(push.x, 0.32D, push.z);
        hurtMarked = true;
        ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5D, getZ(), 8, 0.3D, 0.4D, 0.3D, 0.02D);
        level().playSound(null, blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 0.8F, 1.4F);
    }

    /** Reappears 5-8 blocks from the owner on free ground at the owner's height (smoke at both ends). */
    private void blink(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            double r = 5.0D + random.nextDouble() * 3.0D;
            double x = owner.getX() + Math.cos(a) * r;
            double z = owner.getZ() + Math.sin(a) * r;
            for (int dy = 2; dy >= -3; dy--) {
                double y = Math.floor(owner.getY()) + dy;
                net.minecraft.core.BlockPos below = net.minecraft.core.BlockPos.containing(x, y - 1.0D, z);
                if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                    continue;
                }
                if (level.noCollision(this, getDimensions(getPose()).makeBoundingBox(x, y, z))) {
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0D, getZ(), 16, 0.3D, 0.6D, 0.3D, 0.02D);
                    teleportTo(x, y, z);
                    getNavigation().stop();
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 1.0D, z, 16, 0.3D, 0.6D, 0.3D, 0.02D);
                    level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F, 0.6F);
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ AI

    /** Strafes at 5-12 blocks, closes in for a melee swing when the owner comes near, keeps its eyes on the owner. */
    static class DuelGoal extends Goal {
        private final ElementShadowEntity mob;
        private int strafeTime;
        private boolean clockwise;
        private int meleeCooldown;

        DuelGoal(ElementShadowEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) {
                return;
            }
            mob.getLookControl().setLookAt(t, 40.0F, 40.0F);
            if (mob.charging != null) {
                mob.getMoveControl().strafe(0.0F, 0.0F);
                return;
            }
            double d = mob.distanceToSqr(t);
            if (meleeCooldown > 0) {
                meleeCooldown--;
            }
            if (d < 2.6D * 2.6D && meleeCooldown <= 0) {
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                mob.doHurtTarget(t);
                meleeCooldown = 24;
            }
            if (++strafeTime > 40 + mob.random.nextInt(40)) {
                clockwise = !clockwise;
                strafeTime = 0;
            }
            if (d > 12.0D * 12.0D || !mob.hasLineOfSight(t)) {
                mob.getNavigation().moveTo(t, 1.15D);
            } else {
                mob.getNavigation().stop();
                float forward = d < 5.0D * 5.0D ? -0.6F : (d > 9.0D * 9.0D ? 0.4F : 0.0F);
                mob.getMoveControl().strafe(forward, clockwise ? 0.55F : -0.55F);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", getElementId());
        tag.putInt("Tier", getTier());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (ElementRegistry.get(tag.getString("Element")) != null) {
            entityData.set(ELEMENT, tag.getString("Element"));
        }
        entityData.set(TIER, Mth.clamp(tag.getInt("Tier"), 1, 3));
    }
}
