package com.placeholder.modid.elementalbg.domain;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.gate.ArenaBuilder;
import com.placeholder.modid.elementalbg.gate.GateStyle;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * 0.26.0: a Domain. The sphere forms over {@link #FORM} ticks around the caster, then for {@link DomainSkill#DURATION}
 * ticks: enemies inside are trapped (pushed back from the wall, brought back if they slip out), take a sure hit every
 * second with the element's lingering effect and a stronger signature strike every 3 seconds. The floor inside takes the
 * element's look for the duration (TerrainManager re-skin, restored afterwards). The caster deals +20% spell damage
 * inside; leaving the sphere, dying or changing dimension ends it. Two Domains that overlap clash when the newer one forms:
 * the weaker breaks (both on a tie). Not saved: a Domain never outlives a restart.
 */
public class DomainEntity extends Entity {
    public static final int FORM = 30;
    public static final int MAX_TARGETS = 24;
    /** Domain hits on players deal this share of their damage. */
    static final float PLAYER_FACTOR = 0.5F;
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(DomainEntity.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(DomainEntity.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(DomainEntity.class,
            EntityDataSerializers.INT);

    @Nullable
    private UUID ownerId;
    private int strength;
    private int age;
    private int clientAge;
    private final List<LivingEntity> trapped = new ArrayList<>();

    public DomainEntity(EntityType<? extends DomainEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, 0);
        entityData.define(OWNER, -1);
        entityData.define(AGE, 0);
    }

    void setup(ServerPlayer owner, Element element, int strength) {
        this.ownerId = owner.getUUID();
        this.strength = strength;
        entityData.set(ELEMENT, element.getNetworkIndex());
        entityData.set(OWNER, owner.getId());
    }

    @Nullable
    public Element getElement() {
        return ElementRegistry.byIndex(entityData.get(ELEMENT));
    }

    public ElementNature nature() {
        Element e = getElement();
        return e == null ? ElementNature.ARCANE : ElementNature.of(e.getId());
    }

    /** Entity id of the caster (for the client HUD). */
    public int getOwnerEntityId() {
        return entityData.get(OWNER);
    }

    /** Ticks since the cast (smooth on the client). */
    public float getAge(float partialTick) {
        return (level().isClientSide ? clientAge : age) + partialTick;
    }

    /** Ticks left before the Domain ends (0 while forming counts the whole duration). */
    public int ticksLeft() {
        int a = level().isClientSide ? clientAge : age;
        return Math.max(0, FORM + DomainSkill.DURATION - a);
    }

    public float radius() {
        return DomainSkill.RADIUS;
    }

    /** The caster's open Domain in their level, if any. */
    @Nullable
    public static DomainEntity ownedBy(Player player) {
        for (DomainEntity d : player.level().getEntitiesOfClass(DomainEntity.class, player.getBoundingBox().inflate(64.0D))) {
            if (d.isAlive() && (player.getUUID().equals(d.ownerId) || d.getOwnerEntityId() == player.getId())) {
                return d;
            }
        }
        return null;
    }

    @Nullable
    private ServerPlayer owner() {
        if (ownerId == null || !(level() instanceof ServerLevel sl)) {
            return null;
        }
        return sl.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientAge = Math.max(clientAge + 1, entityData.get(AGE));
            DomainFx.tick(this);
            return;
        }
        age++;
        if (age % 10 == 0) {
            entityData.set(AGE, age);
        }
        ServerPlayer owner = owner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            collapse(false);
            return;
        }
        Element element = getElement();
        if (element == null) {
            discard();
            return;
        }
        if (age < FORM) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Spell spell = DomainSkill.spell(element);
        if (age == FORM) {
            if (clash(level)) {
                return;
            }
            paintFloor(level);
            capture(owner, spell);
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2F, 0.6F);
            Spell ult = SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
            if (ult != null) {
                SpellFx.send(level, ult, SpellFxPacket.FX_ULTIMATE_RELEASE, position(), 0.0F, 0.0F);
            }
        }
        if (owner.distanceToSqr(position()) > (radius() + 1.5D) * (radius() + 1.5D)) {
            owner.displayClientMessage(Component.translatable("message." + ElementalBG.MODID + ".domain.left")
                    .withStyle(ChatFormatting.GRAY), true);
            collapse(false);
            return;
        }
        owner.getPersistentData().putLong(DomainSkill.INSIDE, level.getGameTime());
        int t = age - FORM;
        if (t % 10 == 5) {
            capture(owner, spell);
        }
        keepIn(level);
        if (t % 20 == 0) {
            sureHit(level, owner, spell);
        }
        if (t % 60 == 30) {
            signature(level, owner, spell, nature());
        }
        if (age >= FORM + DomainSkill.DURATION) {
            collapse(true);
        }
    }

    // ------------------------------------------------------------------ server

    private boolean clash(ServerLevel level) {
        for (DomainEntity o : level.getEntitiesOfClass(DomainEntity.class, getBoundingBox().inflate(radius() * 2.0D))) {
            if (o == this || !o.isAlive() || o.age < FORM || o.distanceTo(this) >= radius() + o.radius()) {
                continue;
            }
            Component msg = Component.translatable("message." + ElementalBG.MODID + ".domain.clash")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            for (DomainEntity d : new DomainEntity[]{this, o}) {
                ServerPlayer p = d.owner();
                if (p != null) {
                    p.displayClientMessage(msg, true);
                }
            }
            if (o.strength > strength) {
                collapse(false);
                return true;
            }
            o.collapse(false);
            if (o.strength == strength) {
                collapse(false);
                return true;
            }
        }
        return false;
    }

    private void paintFloor(ServerLevel level) {
        if (!TerrainManager.enabled()) {
            return;
        }
        ElementNature n = nature();
        long seed = getUUID().getLeastSignificantBits();
        int r = (int) radius();
        BlockPos c = blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int dy = 2; dy >= -5; dy--) {
                    m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    BlockState st = level.getBlockState(m);
                    if (st.isSolidRender(level, m) && !level.getBlockState(m.above()).isSolidRender(level, m.above())) {
                        BlockState floor = ArenaBuilder.floorBlock(n, seed, m.getX(), m.getZ());
                        TerrainManager.enqueueSkin(level, m.immutable(), floor, DomainSkill.DURATION + 20);
                        break;
                    }
                }
            }
        }
    }

    /** Adds every enemy inside the sphere (up to {@link #MAX_TARGETS}). */
    private void capture(ServerPlayer owner, Spell spell) {
        if (trapped.size() >= MAX_TARGETS) {
            return;
        }
        SpellContext ctx = SpellContext.of(owner, spell);
        double r = radius();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r))) {
            if (e == owner || trapped.contains(e) || e.distanceToSqr(position()) > r * r || !ctx.canAffect(e)
                    || e.isSpectator() || (e instanceof Player p && p.isCreative())) {
                continue;
            }
            trapped.add(e);
            if (trapped.size() >= MAX_TARGETS) {
                return;
            }
        }
    }

    /** The wall: trapped targets are pushed back in, and put back if they got out anyway (pearls, teleports). */
    private void keepIn(ServerLevel level) {
        double r = radius();
        Vec3 c = position();
        for (Iterator<LivingEntity> it = trapped.iterator(); it.hasNext(); ) {
            LivingEntity e = it.next();
            if (!e.isAlive() || e.level() != level) {
                it.remove();
                continue;
            }
            Vec3 off = e.position().subtract(c);
            double d = off.length();
            if (d < r - 0.8D || d < 1.0E-3D) {
                continue;
            }
            Vec3 in = off.scale(-1.0D / d);
            if (d > r + 2.5D) {
                Vec3 back = c.add(off.scale((r - 2.0D) / d));
                e.teleportTo(back.x, Math.max(back.y, c.y), back.z);
            } else {
                Vec3 v = e.getDeltaMovement();
                double out = -(v.x * in.x + v.y * in.y + v.z * in.z);
                e.setDeltaMovement(v.add(in.scale(Math.max(0.0D, out) + 0.35D)));
            }
            e.hurtMarked = true;
            if (e.tickCount % 6 == 0) {
                level.sendParticles(new DustParticleOptions(color(), 1.6F), e.getX() - in.x * 0.6D, e.getY() + 1.0D,
                        e.getZ() - in.z * 0.6D, 6, 0.1D, 0.6D, 0.1D, 0.0D);
            }
        }
    }

    private Vector3f color() {
        Element e = getElement();
        return e == null ? new Vector3f(0.7F, 0.4F, 1.0F) : new Vector3f(e.primaryRed(), e.primaryGreen(), e.primaryBlue());
    }

    /** Sure hit: every trapped target, every second. */
    private void sureHit(ServerLevel level, ServerPlayer owner, Spell spell) {
        SpellContext ctx = SpellContext.of(owner, spell);
        ElementNature n = nature();
        RandomSource r = level.random;
        for (LivingEntity e : trapped) {
            if (!e.isAlive()) {
                continue;
            }
            hit(ctx, e, spell.getDamage());
            lingering(owner, e, n);
            level.sendParticles(GateStyle.particle(n, r), e.getX(), e.getY() + e.getBbHeight() * 0.6D, e.getZ(), 5,
                    0.3D, 0.4D, 0.3D, 0.02D);
        }
    }

    /**
     * One Domain hit: no knockback (a hit that throws the target around fights the wall and makes mobs float), and
     * half damage on players so a trapped player has time to fight the caster, which ends the Domain.
     */
    private void hit(SpellContext ctx, LivingEntity e, float amount) {
        Vec3 v = e.getDeltaMovement();
        SpellDamage.hurtSecondary(ctx, e, e instanceof Player ? amount * PLAYER_FACTOR : amount, this);
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    /** The per-second effect of each nature. */
    private static void lingering(ServerPlayer owner, LivingEntity e, ElementNature n) {
        switch (n) {
            case BLAZE -> e.setSecondsOnFire(2);
            case MAGMA -> e.setSecondsOnFire(3);
            case TIDE, VERDANT, CHRONO -> effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, n == ElementNature.TIDE ? 0 : 1);
            case STONE -> {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 0);
                effect(e, MobEffects.DIG_SLOWDOWN, 30, 1);
            }
            case FROST -> e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 40, e.getTicksFrozen() + 40));
            case ECHO -> effect(e, MobEffects.CONFUSION, 60, 0);
            case RADIANT, CRYSTAL -> effect(e, MobEffects.GLOWING, 30, 0);
            case SHADOW -> effect(e, MobEffects.DARKNESS, 40, 0);
            case VOID -> {
                Vec3 to = owner.position().subtract(e.position());
                double d = Math.max(1.0D, to.length());
                e.setDeltaMovement(e.getDeltaMovement().add(to.scale(0.25D / d)));
                e.hurtMarked = true;
            }
            case CORROSIVE -> effect(e, MobEffects.POISON, 40, 0);
            case SPIRIT -> owner.heal(0.5F);
            default -> effect(e, MobEffects.WEAKNESS, 30, 0);
        }
    }

    /** Signature strike: every 3 seconds, harder, with the element's own twist. */
    private void signature(ServerLevel level, ServerPlayer owner, Spell spell, ElementNature n) {
        if (n == ElementNature.ARCANE) {
            ElementNature[] all = ElementNature.values();
            n = all[level.random.nextInt(all.length - 1)];
        }
        Element element = getElement();
        Spell vis = element == null ? null : SpellRegistry.get(element, ElementalProgression.ULTIMATE_INDEX);
        SpellContext ctx = SpellContext.of(owner, spell);
        int shown = 0;
        for (LivingEntity e : trapped) {
            if (!e.isAlive()) {
                continue;
            }
            hit(ctx, e, spell.getDamage() * 2.0F);
            switch (n) {
                case BLAZE, MAGMA -> {
                    e.setSecondsOnFire(5);
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.45D, 0.0D));
                    e.hurtMarked = true;
                    level.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + 0.2D, e.getZ(), 24, 0.3D, 1.2D, 0.3D, 0.05D);
                }
                case TIDE -> {
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 50, 2);
                    pull(e, 0.6D);
                    level.sendParticles(ParticleTypes.SPLASH, e.getX(), e.getY() + 1.0D, e.getZ(), 30, 0.6D, 0.6D, 0.6D, 0.1D);
                }
                case VERDANT -> {
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 6);
                    owner.heal(1.0F);
                    level.sendParticles(ParticleTypes.COMPOSTER, e.getX(), e.getY() + 0.3D, e.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.0D);
                }
                case GALE -> {
                    effect(e, MobEffects.LEVITATION, 20, 1);
                    level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(), e.getZ(), 20, 0.5D, 0.2D, 0.5D, 0.05D);
                }
                case THUNDER -> {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(e.getX(), e.getY(), e.getZ());
                        bolt.setVisualOnly(true);
                        level.addFreshEntity(bolt);
                    }
                    effect(e, ElementalBGRegistries.STUNNED.get(), 12, 0);
                }
                case STONE -> {
                    effect(e, MobEffects.WEAKNESS, 60, 0);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                }
                case FROST -> {
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 4);
                    e.setTicksFrozen(e.getTicksRequiredToFreeze() + 60);
                    level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1.0D, e.getZ(), 30, 0.5D, 0.8D, 0.5D, 0.05D);
                }
                case CRYSTAL -> {
                    effect(e, MobEffects.WEAKNESS, 60, 1);
                    level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.0D, e.getZ(), 16, 0.4D, 0.8D, 0.4D, 0.05D);
                }
                case ECHO -> {
                    effect(e, MobEffects.CONFUSION, 100, 0);
                    level.sendParticles(ParticleTypes.SONIC_BOOM, e.getX(), e.getY() + 1.0D, e.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                case RADIANT -> {
                    effect(e, MobEffects.BLINDNESS, 30, 0);
                    owner.heal(1.0F);
                }
                case SHADOW -> {
                    effect(e, MobEffects.BLINDNESS, 50, 0);
                    effect(e, MobEffects.WITHER, 40, 0);
                }
                case VOID -> {
                    pull(e, 0.9D);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 1.0D, e.getZ(), 30, 0.4D, 0.8D, 0.4D, 0.05D);
                }
                case CHRONO -> effect(e, ElementalBGRegistries.TIME_STOPPED.get(), 20, 0);
                case CORROSIVE -> {
                    effect(e, MobEffects.WITHER, 60, 0);
                    effect(e, MobEffects.POISON, 60, 1);
                }
                case SPIRIT -> {
                    effect(e, MobEffects.WEAKNESS, 60, 1);
                    owner.heal(1.5F);
                }
                default -> effect(e, MobEffects.WEAKNESS, 60, 0);
            }
            if (vis != null && shown++ < 8) {
                SpellFx.send(level, vis, SpellFxPacket.FX_IMPACT, e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D),
                        0.0F, 0.0F);
            }
        }
    }

    private void pull(LivingEntity e, double strength) {
        Vec3 to = position().subtract(e.position());
        double d = Math.max(1.0D, to.length());
        e.setDeltaMovement(e.getDeltaMovement().add(to.scale(strength / d)));
        e.hurtMarked = true;
    }

    private static void effect(LivingEntity e, MobEffect effect, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(effect, ticks, amp, false, true));
    }

    /** Ends the Domain: a burst of the element's light and the wall shatters. */
    public void collapse(boolean natural) {
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        Vec3 c = position();
        level.sendParticles(new DustParticleOptions(color(), 2.5F), c.x, c.y + 2.0D, c.z, 80, radius() * 0.5D, 2.5D,
                radius() * 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 2.0D, c.z, 40, radius() * 0.4D, 2.0D, radius() * 0.4D, 0.05D);
        level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, natural ? 0.5F : 0.7F);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2F, 0.7F);
        trapped.clear();
        discard();
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160.0D * 160.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(radius() + 1.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    static float wave(float age) {
        return Mth.sin(age * 0.1F);
    }
}
