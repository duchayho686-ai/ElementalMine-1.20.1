package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellDamage;
import com.placeholder.modid.elementalbg.spell.SpellFx;
import com.placeholder.modid.elementalbg.spell.SummonRole;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.20.0: the spirit a spell summons (one entity per summon, never more). It floats around its caster; the client
 * draws it glued to the caster from the same orbit math, so the entity itself only moves every few ticks.
 * <ul>
 *     <li>Attack spirit: every second, a bolt at the nearest hostile (1 target, line of sight).</li>
 *     <li>Control totem: every 1.5 s, a pulse that slows, pulls and afflicts up to 10 hostiles around it.</li>
 *     <li>Support guardian: every 2 s, heals the caster, refills a little mana and gives the element's blessing.</li>
 *     <li>Avatar (skills 5 and 6): all three, stronger, up to 3 bolt targets.</li>
 * </ul>
 * Only hostiles are attacked (monsters, whoever hurt the caster or was hurt by the caster, mobs targeting the caster),
 * never passive animals. Damage is "secondary" ({@link SpellDamage#hurtSecondary}). Every action sends one packet.
 */
public class SpellSummonEntity extends AbstractSpellEntity {
    public static final int MAX_PER_PLAYER = 4;
    public static final int AVATAR_SLOT = 4;
    private static final int FOLLOW_EVERY = 4;
    private static final double SEARCH = 14.0D;
    private static final int LUT = 128;
    private static final float[] COS = new float[LUT];
    private static final float[] SIN = new float[LUT];

    static {
        for (int i = 0; i < LUT; i++) {
            double a = Math.PI * 2.0D * i / LUT;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    private int role;
    private int slot;
    private int attackTimer = 20;
    private int pulseTimer = 30;
    private int supportTimer = 10;

    public SpellSummonEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void setRole(SummonRole role, int slot) {
        this.role = role.ordinal();
        this.slot = slot;
    }

    public SummonRole getRole() {
        return SummonRole.byId(role);
    }

    public int getSlot() {
        return slot;
    }

    public boolean isAvatar() {
        return getRole() == SummonRole.AVATAR;
    }

    /**
     * Offset of a summon from its caster's feet at time {@code age} (ticks, fractional): small spirits circle at
     * shoulder height, the avatar towers behind the caster. Uses a precomputed table (no trig per frame).
     */
    /**
     * 0.21.0 "smart" formation: summons no longer circle the caster (they used to cross in front of the eyes in first
     * person and between the camera and the caster in third person). Each one keeps a spot beside and a little behind
     * the caster, relative to where the caster looks: slots 0 and 2 on the right, 1 and 3 on the left, the second pair
     * lower and wider. They drift slowly in a small figure eight so they still feel alive. The avatar stays above the
     * right shoulder. Same math on server and client.
     */
    public static void offset(SummonRole role, int slot, float age, float ownerYawDeg, double[] out) {
        float yaw = ownerYawDeg * ((float) Math.PI / 180.0F);
        int k = (int) (((yaw / (Math.PI * 2.0D)) % 1.0D + 1.0D) * LUT) % LUT;
        float sinY = SIN[k];
        float cosY = COS[k];
        double lateral;
        double back;
        double height;
        if (role == SummonRole.AVATAR) {
            float bob = SIN[(int) (age * 2.0F) & (LUT - 1)] * 0.15F;
            lateral = 1.9D;
            back = 0.6D;
            height = 2.5D + bob;
        } else {
            int pair = (slot / 2) & 1;
            double side = (slot & 1) == 0 ? 1.0D : -1.0D;
            float drift = age * 0.9F + slot * 37;
            lateral = side * (1.25D + pair * 0.45D + SIN[(int) drift & (LUT - 1)] * 0.12D);
            back = 0.35D + pair * 0.35D + COS[(int) (drift * 2.0F) & (LUT - 1)] * 0.15D;
            double base = switch (role) {
                case CONTROL -> 0.55D;
                case SUPPORT -> 1.15D;
                default -> 1.45D;
            };
            height = base - pair * 0.45D + SIN[(int) (age * 3.0F + slot * 31) & (LUT - 1)] * 0.12D;
        }
        // MC yaw: look = (-sin, cos), right = (-cos, -sin); behind = -look
        out[0] = -cosY * lateral + sinY * back;
        out[1] = height;
        out[2] = -sinY * lateral - cosY * back;
    }

    private final double[] tmp = new double[3];

    private Vec3 orbitPos(Entity owner) {
        offset(getRole(), slot, tickCount, owner.getYHeadRot(), tmp);
        return owner.position().add(tmp[0], tmp[1], tmp[2]);
    }

    @Override
    protected void serverTick(SpellContext ctx) {
        ServerPlayer owner = ctx.caster();
        if (tickCount % FOLLOW_EVERY == 0) {
            Vec3 p = orbitPos(owner);
            setPos(p.x, p.y, p.z);
        }
        SummonRole r = getRole();
        boolean avatar = r == SummonRole.AVATAR;
        if (r == SummonRole.ATTACK || avatar) {
            if (--attackTimer <= 0) {
                attackTimer = avatar ? 15 : 20;
                attack(ctx, owner, avatar ? 3 : 1, avatar ? 0.22F : 0.30F);
            }
        }
        if (r == SummonRole.CONTROL || avatar) {
            if (--pulseTimer <= 0) {
                pulseTimer = avatar ? 40 : 30;
                pulse(ctx, owner, avatar ? 10.0F : 7.0F);
            }
        }
        if (r == SummonRole.SUPPORT || avatar) {
            if (--supportTimer <= 0) {
                supportTimer = avatar ? 60 : 40;
                support(ctx, owner, avatar);
            }
        }
    }

    private float baseDamage(Spell spell) {
        return Math.max(3.0F, spell.getDamage());
    }

    private static boolean hostile(ServerPlayer owner, LivingEntity e) {
        if (e instanceof ArmorStand) {
            return false;
        }
        return e instanceof Enemy || e == owner.getLastHurtByMob() || e == owner.getLastHurtMob()
                || (e instanceof Mob mob && mob.getTarget() == owner);
    }

    private List<LivingEntity> hostiles(SpellContext ctx, ServerPlayer owner, Vec3 center, double radius, int max) {
        AABB box = new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        List<LivingEntity> found = level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.isSpectator() && ctx.canAffect(e) && hostile(owner, e)
                        && e.distanceToSqr(center) <= r2);
        if (found.size() > 1) {
            found.sort((a, b) -> Double.compare(a.distanceToSqr(center), b.distanceToSqr(center)));
        }
        return found.size() > max ? new ArrayList<>(found.subList(0, max)) : found;
    }

    private void attack(SpellContext ctx, ServerPlayer owner, int maxTargets, float share) {
        Vec3 from = position();
        int shots = 0;
        for (LivingEntity target : hostiles(ctx, owner, owner.position(), SEARCH, maxTargets + 2)) {
            if (shots >= maxTargets) {
                break;
            }
            if (!owner.hasLineOfSight(target)) {
                continue;
            }
            shots++;
            if (SpellDamage.hurtSecondary(ctx, target, baseDamage(ctx.spell()) * share, this)) {
                SpellDamage.knockbackFrom(target, from, 0.25F);
            }
            SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_SUMMON_BOLT, from, owner.getYRot(), 0.0F, getId(),
                    target.getId());
        }
    }

    private void pulse(SpellContext ctx, ServerPlayer owner, float radius) {
        Vec3 center = isAvatar() ? owner.position() : position();
        List<LivingEntity> targets = hostiles(ctx, owner, center, radius, 10);
        if (targets.isEmpty()) {
            return;
        }
        for (LivingEntity target : targets) {
            SpellDamage.hurtSecondary(ctx, target, baseDamage(ctx.spell()) * 0.10F, this);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, true), owner);
            Vec3 d = center.subtract(target.position());
            double l = Math.sqrt(d.x * d.x + d.z * d.z);
            if (l > 1.5D) {
                SpellDamage.impulse(target, d.x / l * 0.25D, 0.05D, d.z / l * 0.25D);
            }
        }
        SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_SUMMON_PULSE, center, owner.getYRot(), 0.0F, getId(),
                Math.round(radius * 4.0F));
    }

    private void support(SpellContext ctx, ServerPlayer owner, boolean avatar) {
        float heal = avatar ? 3.0F : 2.0F;
        if (owner.getHealth() < owner.getMaxHealth()) {
            owner.heal(heal);
        }
        ElementalProgressionCapability.get(owner).ifPresent(data -> data.gainMana(avatar ? 6.0F : 4.0F));
        bless(owner, ElementNature.of(ctx.spell().getElement().getId()));
        // allies of the caster close by get the blessing and half the healing
        for (Player p : level().getEntitiesOfClass(Player.class, owner.getBoundingBox().inflate(8.0D),
                p -> p != owner && p.isAlive() && p.isAlliedTo(owner))) {
            p.heal(heal * 0.5F);
            bless(p, ElementNature.of(ctx.spell().getElement().getId()));
        }
        SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_SUMMON_SUPPORT, owner.position(), owner.getYRot(), 0.0F,
                getId(), owner.getId());
    }

    private static void bless(LivingEntity target, ElementNature nature) {
        MobEffect effect = switch (nature) {
            case BLAZE, MAGMA -> MobEffects.FIRE_RESISTANCE;
            case TIDE -> MobEffects.DOLPHINS_GRACE;
            case VERDANT, SPIRIT -> MobEffects.REGENERATION;
            case GALE, THUNDER, CHRONO, ECHO -> MobEffects.MOVEMENT_SPEED;
            case STONE, CRYSTAL, FROST, CORROSIVE -> MobEffects.DAMAGE_RESISTANCE;
            case RADIANT -> MobEffects.ABSORPTION;
            case SHADOW, VOID, ARCANE -> MobEffects.DAMAGE_BOOST;
        };
        if (effect == MobEffects.ABSORPTION && target.hasEffect(MobEffects.ABSORPTION)) {
            return;
        }
        target.addEffect(new MobEffectInstance(effect, effect == MobEffects.ABSORPTION ? 200 : 80, 0, true, false, true));
        if (nature == ElementNature.TIDE) {
            target.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false, true));
        }
    }

    @Override
    protected void clientTick() {
    }

    @Override
    protected double visualRadius() {
        return isAvatar() ? 5.0D : 2.5D;
    }

    @Override
    protected void writeExtraSpawnData(FriendlyByteBuf buf) {
        buf.writeByte(role);
        buf.writeByte(slot);
    }

    @Override
    protected void readExtraSpawnData(FriendlyByteBuf buf) {
        role = buf.readByte();
        slot = buf.readByte();
    }
}
