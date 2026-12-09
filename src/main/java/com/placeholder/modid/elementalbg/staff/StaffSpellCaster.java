package com.placeholder.modid.elementalbg.staff;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.integration.ElementalBGHooks;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.network.StaffFxPacket;
import com.placeholder.modid.elementalbg.network.SyncStaffStatePacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Logic phép trượng, chạy 100% ở server. Dùng chung mana, hồi chiêu và trạng thái khống chế của
 * {@link ElementalProgression}, sát thương và phe phái đi qua {@link ElementalBGHooks}.
 * Va chạm tính bằng AABB + góc/khoảng cách + raycast, không spawn entity. Mỗi lần thi triển gửi đúng
 * 1 gói VFX cho người chơi trong bán kính 64 block, cộng 1 gói trạng thái nhỏ cho người thi triển.
 */
public final class StaffSpellCaster {
    /** cos(30°): nửa góc mở của luồng lửa hình nón. */
    private static final double FIRE_CONE_COS = 0.866;
    private static final double EARTH_HALF_WIDTH = 1.75;
    private static final double CHAIN_JUMP_RANGE = 6.0;
    private static final float CHAIN_DAMAGE_FALLOFF = 0.85f;

    private StaffSpellCaster() {}

    public static void tryCast(ServerPlayer player, StaffElement element) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (player.hasEffect(ElementalBGRegistries.STUNNED.get())
                || player.hasEffect(ElementalBGRegistries.TIME_STOPPED.get())) {
            player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID + ".staff.disabled"), true);
            return;
        }
        Optional<ElementalProgression> opt = ElementalProgressionCapability.get(player);
        if (opt.isEmpty()) {
            return;
        }
        ElementalProgression data = opt.get();
        long now = player.level().getGameTime();
        boolean noCooldown = com.placeholder.modid.elementalbg.spell.ElmGameRules.noCooldown(player);
        int remaining = noCooldown ? 0 : data.getCooldownRemaining(element.cooldownKey(), now);
        if (remaining > 0) {
            player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID + ".staff.cooldown",
                    String.format(Locale.ROOT, "%.1f", remaining / 20.0)), true);
            return;
        }
        if (!ElementalBGHooks.get().consumeMana(player, element.manaCost)) {
            player.displayClientMessage(Component.translatable("msg." + ElementalBG.MODID + ".staff.no_mana",
                    element.manaCost, (int) data.getMana()), true);
            return;
        }
        if (!noCooldown) {
            data.setCooldown(element.cooldownKey(), now, element.cooldownTicks);
            player.getCooldowns().addCooldown(ElementalBGRegistries.staffFor(element), element.cooldownTicks);
        }
        ElementalProgressionCapability.syncStats(player, data);
        sendState(player, data);

        switch (element) {
            case FIRE -> castFire(player);
            case ICE -> castIce(player);
            case LIGHTNING -> castLightning(player);
            case EARTH -> castEarth(player);
        }
    }

    /** Gói trạng thái nhỏ (nguyên tố đang chọn + hồi chiêu còn lại của 4 phép trượng), chỉ gửi khi đổi. */
    public static void sendState(ServerPlayer player, ElementalProgression data) {
        long now = player.level().getGameTime();
        StaffElement[] all = StaffElement.values();
        int[] cooldowns = new int[all.length];
        for (int i = 0; i < all.length; i++) {
            cooldowns[i] = data.getCooldownRemaining(all[i].cooldownKey(), now);
        }
        ElementalBGNetwork.sendToPlayer(player, new SyncStaffStatePacket(data.getSelectedStaff().ordinal(), cooldowns));
    }

    // ------------------------------------------------------------------ LỬA: luồng lửa hình nón
    private static void castFire(ServerPlayer player) {
        StaffElement e = StaffElement.FIRE;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB box = new AABB(eye, eye).inflate(e.range);
        List<LivingEntity> targets = nearestTargets(player, box, eye, e.maxTargets, target -> {
            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            return dist <= e.range && dist > 0.01
                    && to.scale(1.0 / dist).dot(look) >= FIRE_CONE_COS
                    && player.hasLineOfSight(target);
        });
        DamageSource src = player.damageSources().indirectMagic(player, player);
        float mult = ElementalBGHooks.get().getDamageMultiplier(player);
        for (LivingEntity t : targets) {
            if (t.hurt(src, e.damage * mult)) {
                t.setSecondsOnFire(4);
            }
        }
        playSound(player, SoundEvents.FIRECHARGE_USE, 1.0f, 0.9f);
        sendFx(player, e, eye.add(0, -0.2, 0), look, new Vec3[0]);
    }

    // ------------------------------------------------------------------ BĂNG: trận băng quanh người
    private static void castIce(ServerPlayer player) {
        StaffElement e = StaffElement.ICE;
        Vec3 center = player.position();
        AABB box = new AABB(center, center).inflate(e.range, 2.5, e.range);
        double rangeSq = e.range * e.range;
        List<LivingEntity> targets = nearestTargets(player, box, center, e.maxTargets,
                target -> target.position().distanceToSqr(center) <= rangeSq);
        DamageSource src = player.damageSources().indirectMagic(player, player);
        float mult = ElementalBGHooks.get().getDamageMultiplier(player);
        for (LivingEntity t : targets) {
            t.hurt(src, e.damage * mult);
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), player);
            if (t.canFreeze()) {
                t.setTicksFrozen(Math.max(t.getTicksFrozen(), t.getTicksRequiredToFreeze() + 80));
            }
        }
        playSound(player, SoundEvents.GLASS_BREAK, 1.0f, 0.6f);
        playSound(player, SoundEvents.PLAYER_HURT_FREEZE, 0.8f, 1.2f);
        sendFx(player, e, center, player.getLookAngle(), new Vec3[0]);
    }

    // ------------------------------------------------------------------ SÉT: tia sét dây chuyền
    private static void castLightning(ServerPlayer player) {
        StaffElement e = StaffElement.LIGHTNING;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(e.range));

        HitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        AABB sweep = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, sweep,
                ent -> ent instanceof LivingEntity && isValidTarget(player, ent), eye.distanceToSqr(end));

        List<Vec3> points = new ArrayList<>();
        DamageSource src = player.damageSources().indirectMagic(player, player);
        float mult = ElementalBGHooks.get().getDamageMultiplier(player);
        float damage = e.damage * mult;

        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity first) {
            List<LivingEntity> hit = new ArrayList<>();
            LivingEntity current = first;
            while (current != null && hit.size() < e.maxTargets) {
                hit.add(current);
                current.hurt(src, damage);
                points.add(current.getBoundingBox().getCenter());
                damage *= CHAIN_DAMAGE_FALLOFF;
                current = nextChainTarget(player, current, hit);
            }
        } else {
            // Đánh trúng block: nổ sét nhỏ tại điểm chạm (tối đa 4 mục tiêu).
            Vec3 impact = end;
            points.add(impact);
            AABB box = new AABB(impact, impact).inflate(2.5);
            for (LivingEntity t : nearestTargets(player, box, impact, 4,
                    t -> t.position().distanceToSqr(impact) <= 6.25)) {
                t.hurt(src, damage * 0.6f);
            }
        }
        playSound(player, SoundEvents.TRIDENT_THUNDER, 0.7f, 1.6f);
        Vec3 hand = eye.add(look.scale(0.6)).add(0, -0.35, 0);
        sendFx(player, e, hand, look, points.toArray(new Vec3[0]));
    }

    private static LivingEntity nextChainTarget(ServerPlayer player, LivingEntity from, List<LivingEntity> already) {
        Vec3 c = from.position();
        AABB box = from.getBoundingBox().inflate(CHAIN_JUMP_RANGE);
        double maxSq = CHAIN_JUMP_RANGE * CHAIN_JUMP_RANGE;
        List<LivingEntity> list = nearestTargets(player, box, c, 1,
                t -> !already.contains(t) && t.position().distanceToSqr(c) <= maxSq);
        return list.isEmpty() ? null : list.get(0);
    }

    // ------------------------------------------------------------------ ĐẤT: sóng chấn động thẳng
    private static void castEarth(ServerPlayer player) {
        StaffElement e = StaffElement.EARTH;
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        if (dir.lengthSqr() < 1.0E-4) {
            dir = Vec3.directionFromRotation(0, player.getYRot());
        }
        dir = dir.normalize();
        Vec3 start = player.position();
        Vec3 finalDir = dir;
        AABB box = new AABB(start, start.add(dir.scale(e.range))).inflate(EARTH_HALF_WIDTH, 2.0, EARTH_HALF_WIDTH);
        List<LivingEntity> targets = nearestTargets(player, box, start, e.maxTargets, target -> {
            Vec3 rel = target.position().subtract(start);
            double along = rel.x * finalDir.x + rel.z * finalDir.z;
            if (along < 0 || along > e.range) {
                return false;
            }
            double perpX = rel.x - finalDir.x * along;
            double perpZ = rel.z - finalDir.z * along;
            return perpX * perpX + perpZ * perpZ <= EARTH_HALF_WIDTH * EARTH_HALF_WIDTH
                    && Math.abs(rel.y) <= 2.0;
        });
        DamageSource src = player.damageSources().indirectMagic(player, player);
        float mult = ElementalBGHooks.get().getDamageMultiplier(player);
        for (LivingEntity t : targets) {
            if (t.hurt(src, e.damage * mult)) {
                Vec3 m = t.getDeltaMovement();
                t.setDeltaMovement(m.x + finalDir.x * 0.4, 0.75, m.z + finalDir.z * 0.4);
                t.hurtMarked = true;
            }
        }
        playSound(player, SoundEvents.GENERIC_EXPLODE, 0.6f, 0.6f);
        sendFx(player, e, start.add(0, 0.05, 0), dir, new Vec3[0]);
    }

    // ------------------------------------------------------------------ Tiện ích
    private static boolean isValidTarget(ServerPlayer caster, Entity ent) {
        return ent != caster && ent instanceof LivingEntity living && ent.isAlive() && !ent.isSpectator()
                && ent.isPickable() && !ElementalBGHooks.get().isAllyOrProtected(caster, living);
    }

    /**
     * Quét AABB 1 lần, lọc, sắp xếp theo khoảng cách và cắt tối đa {@code limit} mục tiêu gần nhất.
     */
    private static List<LivingEntity> nearestTargets(ServerPlayer caster, AABB box, Vec3 from, int limit,
                                                     Predicate<LivingEntity> filter) {
        List<LivingEntity> found = caster.level().getEntitiesOfClass(LivingEntity.class, box,
                ent -> isValidTarget(caster, ent) && filter.test(ent));
        if (found.size() > limit) {
            found.sort(Comparator.comparingDouble(ent -> ent.distanceToSqr(from)));
            return new ArrayList<>(found.subList(0, limit));
        }
        return found;
    }

    private static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                SoundSource.PLAYERS, volume, pitch);
    }

    private static void sendFx(ServerPlayer player, StaffElement element, Vec3 origin, Vec3 dir, Vec3[] points) {
        ElementalBGNetwork.sendToNear(player.serverLevel(), origin.x, origin.y, origin.z, ElementalBGNetwork.FX_RADIUS,
                new StaffFxPacket(element.ordinal(), origin, dir, points));
    }
}
