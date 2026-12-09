package com.placeholder.modid.elementalbg.explore;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.ElementReactions;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * 0.19.0: Elemental Guardian, the boss of an element temple. One entity type for the 10 essences: the element id is
 * synced data (look, colors, attacks). Server AI: melee plus one element attack every few seconds
 * <ul>
 *   <li>Sky strike: marks up to 3 players' spots, 0.9 s later a strike of its element lands there.</li>
 *   <li>Nova: a burst around itself that throws players back.</li>
 *   <li>Arc: an instant bolt to its target.</li>
 * </ul>
 * Below half health it attacks faster. Pending strikes are fields of this entity (no static maps), at most 3.
 * Drops an Element Core of its element, Elemental Diamonds and Shards, sometimes a Resonance Gem.
 */
public class GuardianEntity extends Monster {
    public static final String[] ELEMENTS = {"fire", "water", "ice", "storm", "earth", "wind", "nature", "light",
            "darkness", "space"};
    private static final EntityDataAccessor<String> ELEMENT = SynchedEntityData.defineId(GuardianEntity.class,
            EntityDataSerializers.STRING);
    private static final int MAX_STRIKES = 3;

    private final ServerBossEvent bossBar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private final double[] strikeX = new double[MAX_STRIKES];
    private final double[] strikeY = new double[MAX_STRIKES];
    private final double[] strikeZ = new double[MAX_STRIKES];
    private int strikeCount;
    private int strikeTimer;
    private int attackTimer = 60;
    private int nextAttack;

    public GuardianEntity(EntityType<? extends GuardianEntity> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        setPersistenceRequired();
        getPersistentData().putBoolean(ElementalBG.MODID + "_boss", true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ELEMENT, "fire");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Spawn egg or a bare /summon: a random element (the altar and /elm boss set theirs afterwards). */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        setElement(ELEMENTS[random.nextInt(ELEMENTS.length)]);
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    // ------------------------------------------------------------------ element

    public String getElementId() {
        return entityData.get(ELEMENT);
    }

    public Element getElement() {
        Element e = ElementRegistry.get(getElementId());
        return e != null ? e : ElementRegistry.get("fire");
    }

    public ElementReactions.Essence getEssence() {
        return ElementReactions.of(getElement());
    }

    public void setElement(String id) {
        if (ElementRegistry.get(id) == null) {
            id = "fire";
        }
        entityData.set(ELEMENT, id);
        getPersistentData().putByte("elm_ess", (byte) ElementReactions.of(ElementRegistry.get(id)).ordinal());
        bossBar.setName(getDisplayName());
        bossBar.setColor(barColor(ElementReactions.of(ElementRegistry.get(id))));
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

    @Override
    public Component getDisplayName() {
        if (hasCustomName()) {
            return super.getDisplayName();
        }
        return Component.translatable("entity." + ElementalBG.MODID + ".guardian.named",
                Component.translatable("element." + ElementalBG.MODID + "." + getElementId()));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", getElementId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setElement(tag.getString("Element"));
    }

    // ------------------------------------------------------------------ boss bar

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
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return getEssence() == ElementReactions.Essence.HEAT;
    }

    @Override
    public boolean canFreeze() {
        return getEssence() != ElementReactions.Essence.COLD;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 2 == 0) {
            int c = getElement().getPrimaryColor();
            Vector3f rgb = new Vector3f(((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F);
            double a = tickCount * 0.25D;
            double r = getBbWidth() * 0.9D;
            level().addParticle(new DustParticleOptions(rgb, 1.6F), getX() + Math.cos(a) * r, getY() + 0.2D + (tickCount % 20) * 0.12D,
                    getZ() + Math.sin(a) * r, 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        ServerLevel level = (ServerLevel) level();
        if (strikeCount > 0 && --strikeTimer <= 0) {
            landStrikes(level);
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (--attackTimer > 0) {
            return;
        }
        boolean enraged = getHealth() < getMaxHealth() * 0.5F;
        attackTimer = enraged ? 40 : 65;
        switch (nextAttack) {
            case 0 -> skyStrike(level);
            case 1 -> nova(level);
            default -> arc(level, target);
        }
        nextAttack = (nextAttack + 1 + random.nextInt(2)) % 3;
    }

    private Spell spell(int index) {
        return SpellRegistry.get(getElement(), index);
    }

    private List<Player> playersAround(double r) {
        return level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(r),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
    }

    private void skyStrike(ServerLevel level) {
        strikeCount = 0;
        for (Player p : playersAround(24.0D)) {
            if (strikeCount >= MAX_STRIKES) {
                break;
            }
            strikeX[strikeCount] = p.getX();
            strikeY[strikeCount] = p.getY();
            strikeZ[strikeCount] = p.getZ();
            strikeCount++;
            Vector3f rgb = rgb();
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6.0D;
                level.sendParticles(new DustParticleOptions(rgb, 2.0F), p.getX() + Math.cos(a) * 3.0D, p.getY() + 0.1D,
                        p.getZ() + Math.sin(a) * 3.0D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        strikeTimer = 18;
        level.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.5F, 0.7F);
    }

    private void landStrikes(ServerLevel level) {
        Spell s = spell(ElementalProgression.ULTIMATE_INDEX);
        for (int i = 0; i < strikeCount; i++) {
            Vec3 at = new Vec3(strikeX[i], strikeY[i], strikeZ[i]);
            if (s != null) {
                SpellFx.send(level, s, SpellFxPacket.FX_STRIKE, at, 0.0F, 0.0F, getId(), 1);
            }
            for (Player p : level.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(3.0D))) {
                if (p.distanceToSqr(at) <= 9.0D) {
                    hurtPlayer(p, 9.0F);
                }
            }
        }
        strikeCount = 0;
    }

    private void nova(ServerLevel level) {
        Spell s = spell(3);
        Vec3 c = position();
        if (s != null) {
            SpellFx.send(level, s, SpellFxPacket.FX_IMPACT, c.add(0.0D, 0.5D, 0.0D), getYRot(), 0.0F, getId(), 0);
        }
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 0.8F);
        for (Player p : playersAround(7.0D)) {
            if (p.distanceToSqr(this) <= 49.0D) {
                hurtPlayer(p, 10.0F);
                Vec3 d = p.position().subtract(c).normalize();
                p.push(d.x * 1.2D, 0.5D, d.z * 1.2D);
                p.hurtMarked = true;
            }
        }
    }

    private void arc(ServerLevel level, LivingEntity target) {
        if (distanceToSqr(target) > 30.0D * 30.0D || !hasLineOfSight(target)) {
            return;
        }
        Spell s = spell(0);
        if (s != null) {
            SpellFx.send(level, s, SpellFxPacket.FX_CHAIN, getEyePosition(), 0.0F, 0.0F, getId(), target.getId());
        }
        if (target instanceof Player p) {
            hurtPlayer(p, 7.0F);
        } else {
            target.hurt(damageSources().mobAttack(this), 7.0F);
        }
    }

    private void hurtPlayer(Player p, float amount) {
        if (!p.hurt(damageSources().indirectMagic(this, this), amount)) {
            return;
        }
        switch (getEssence()) {
            case HEAT -> p.setSecondsOnFire(4);
            case WATER -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
            case COLD -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), this);
                p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 60, 240));
            }
            case VOLT -> p.addEffect(new MobEffectInstance(ElementalBGRegistries.STUNNED.get(), 12, 0), this);
            case EARTH -> p.push(0.0D, 0.6D, 0.0D);
            case AIR -> p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0), this);
            case NATURE -> p.addEffect(new MobEffectInstance(ElementalBGRegistries.ROOTED.get(), 30, 0), this);
            case LIGHT -> p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0), this);
            case DARK -> p.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), this);
            case ARCANE -> p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0), this);
            default -> {
            }
        }
        p.hurtMarked = true;
    }

    private Vector3f rgb() {
        int c = getElement().getPrimaryColor();
        return new Vector3f(((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F);
    }

    // ------------------------------------------------------------------ loot

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ElementCoreItem.of(getElementId()));
        spawnAtLocation(new ItemStack(ElementalBGRegistries.ELEMENTAL_DIAMOND.get(), 3 + random.nextInt(3) + looting));
        spawnAtLocation(new ItemStack(ElementalBGRegistries.ELEMENTAL_SHARD.get(), 10 + random.nextInt(11)));
        if (random.nextFloat() < 0.25F + looting * 0.05F) {
            spawnAtLocation(new ItemStack(ElementalBGRegistries.RESONANCE_GEM.get()));
        }
    }

    @Override
    public ItemEntity spawnAtLocation(ItemStack stack) {
        ItemEntity item = super.spawnAtLocation(stack);
        if (item != null) {
            item.setExtendedLifetime();
        }
        return item;
    }
}
