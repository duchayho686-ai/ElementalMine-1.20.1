package com.placeholder.modid.elementalbg.trial;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 0.24.0: the invisible "hands" of an {@link ElementShadowEntity}. Every spell of the mod is written for a
 * {@link ServerPlayer} caster, so a shadow casts the element's real spells through this fake player. It is never added
 * to the world; it borrows the shadow's network id, so every spell entity, FX packet and wind-up the clients receive
 * points at the shadow. One puppet per shadow, made on its first cast and dropped with the shadow (no static cache).
 * All puppets share one profile id so the server's per-player advancement / stats caches hold a single entry.
 */
public class ShadowPuppet extends FakePlayer {
    public static final UUID PROFILE_ID = UUID.nameUUIDFromBytes("elementalbg:element_shadow".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final GameProfile PROFILE = new GameProfile(PROFILE_ID, "[ElementShadow]");

    private final ElementShadowEntity shadow;

    public ShadowPuppet(ServerLevel level, ElementShadowEntity shadow) {
        super(level, PROFILE);
        this.shadow = shadow;
        setId(shadow.getId());
        follow(null);
    }

    public ElementShadowEntity shadow() {
        return shadow;
    }

    /** Copies the shadow's place and turns the puppet's view at the target's chest (with a little spread). */
    public void follow(@Nullable LivingEntity target) {
        setPos(shadow.getX(), shadow.getY(), shadow.getZ());
        setDeltaMovement(shadow.getDeltaMovement());
        float yaw = shadow.getYHeadRot();
        float pitch = shadow.getXRot();
        if (target != null) {
            Vec3 from = getEyePosition();
            Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            Vec3 d = to.subtract(from);
            double flat = Math.sqrt(d.x * d.x + d.z * d.z);
            yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
            pitch = (float) -(Mth.atan2(d.y, flat) * Mth.RAD_TO_DEG);
            yaw += (shadow.getRandom().nextFloat() - 0.5F) * 6.0F;
            pitch += (shadow.getRandom().nextFloat() - 0.5F) * 4.0F;
        }
        setYRot(yaw);
        setXRot(Mth.clamp(pitch, -80.0F, 80.0F));
        yRotO = getYRot();
        xRotO = getXRot();
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setHealth(getMaxHealth());
    }

    @Override
    public boolean isAlive() {
        return shadow.isAlive();
    }

    /** The entity that should be blamed for a puppet's hit: the shadow (so PvP rules and difficulty treat it as a mob). */
    public static Entity attackerOf(ServerPlayer caster) {
        return caster instanceof ShadowPuppet p ? p.shadow : caster;
    }

    /** Spell rules for a puppet caster: it may only touch its duel opponent and creatures, never other players or itself. */
    public static boolean protects(ShadowPuppet puppet, LivingEntity target) {
        if (target == puppet.shadow || target instanceof ElementShadowEntity) {
            return true;
        }
        if (target instanceof net.minecraft.world.entity.player.Player p) {
            return !p.getUUID().equals(puppet.shadow.getOwnerUuid()) || p.isCreative() || p.isSpectator();
        }
        return false;
    }
}
