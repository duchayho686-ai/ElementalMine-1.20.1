package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.network.SpellFxPacket;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 0.17.0: element interplay. Server only, no per-player maps: everything lives in the entity's persistent data.
 * <p>
 * <b>Marks and reactions.</b> Every spell hit leaves the spell's essence on the target as a mark for
 * {@link #MARK_TICKS}. When a spell of another essence lands on a marked target and the pair has a reaction, the
 * reaction fires once (bonus damage and an effect), the mark is used up and the client gets one
 * {@link SpellFxPacket#FX_REACTION} packet. A target reacts at most once every {@link #REACT_COOLDOWN} ticks, so
 * beams and zones that hit many times a second cannot chain reactions.
 * <p>
 * <b>Counters.</b> Every essence beats one or two others: a spell against a target whose essence it beats deals
 * {@link #STRONG} times damage, against an essence that beats it {@link #WEAK} times. A player's essence is the
 * essence of the last spell they cast in the past {@link #STANCE_TICKS}; a few vanilla mobs have a fixed essence.
 */
public final class ElementReactions {

    public enum Essence {
        NONE("none", 0xFFFFFF), HEAT("fire", 0xFF7A2A), WATER("water", 0x3FA8FF), COLD("ice", 0xA8ECFF),
        VOLT("storm", 0xFFE14A), EARTH("earth", 0xB08A55), AIR("wind", 0xC8F5D8), NATURE("nature", 0x6BD45A),
        LIGHT("light", 0xFFF6B8), DARK("darkness", 0x8A5CC8), ARCANE("space", 0xD07CFF);

        /** Element whose look the client borrows to draw this essence. */
        public final String styleElement;
        public final int color;

        Essence(String styleElement, int color) {
            this.styleElement = styleElement;
            this.color = color;
        }

        public static Essence byId(int id) {
            Essence[] all = values();
            return id >= 0 && id < all.length ? all[id] : NONE;
        }
    }

    public enum Reaction {
        STEAM(0xEAF4F7), BOIL(0xFF9A5C), CONDUCT(0x9CE8FF), FREEZE(0xBFF4FF), PLASMA_BURST(0xFFB0F0), BRITTLE(0xD8F8FF),
        WILDFIRE(0xFF6A1A), MUD(0x8A6A40), MAGNETIC(0xF2E36A), GALE(0xD6FFE6), SANDSTORM(0xD8B878), BLOOM(0x9CFF7A),
        ECLIPSE(0xB38CFF), WITHER(0x6A4A7A), RESONANCE(0xE6A8FF);

        public final int color;

        Reaction(int color) {
            this.color = color;
        }

        public String key() {
            return "reaction.elementalbg." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Reaction byId(int id) {
            Reaction[] all = values();
            return id >= 0 && id < all.length ? all[id] : null;
        }
    }

    public static final int MARK_TICKS = 100;
    public static final int CATALYST_MARK_TICKS = 160;
    public static final int REACT_COOLDOWN = 15;
    public static final int STANCE_TICKS = 200;
    public static final float STRONG = 1.25F;
    public static final float WEAK = 0.8F;
    private static final int SPLASH_TARGETS = 5;

    private static final String MARK = "elm_mark";
    private static final String MARK_UNTIL = "elm_mark_t";
    private static final String REACT_UNTIL = "elm_react_t";
    private static final String STANCE = "elm_stance";
    private static final String STANCE_AT = "elm_stance_t";

    /** True while a reaction deals its own damage, so that damage neither marks nor reacts. */
    private static boolean reacting;

    private ElementReactions() {
    }

    // ------------------------------------------------------------------ essences

    public static Essence of(Element element) {
        return switch (element.getId()) {
            case "fire", "lava", "phoenix", "solar", "explosion", "dragon" -> Essence.HEAT;
            case "water", "slime", "acid" -> Essence.WATER;
            case "ice", "aurora" -> Essence.COLD;
            case "storm", "plasma", "technology" -> Essence.VOLT;
            case "earth", "crystal", "gravity" -> Essence.EARTH;
            case "wind", "sound" -> Essence.AIR;
            case "grass", "nature", "creation" -> Essence.NATURE;
            case "light", "angel", "spirit", "spectrum" -> Essence.LIGHT;
            case "darkness", "nightmare", "reaper", "void" -> Essence.DARK;
            case "space", "time", "illusion", "chaos" -> Essence.ARCANE;
            default -> Essence.NONE;
        };
    }

    /** True when an {@code attacker} spell is strong against a {@code defender} essence. */
    public static boolean beats(Essence attacker, Essence defender) {
        return switch (attacker) {
            case HEAT -> defender == Essence.NATURE || defender == Essence.COLD;
            case WATER -> defender == Essence.HEAT || defender == Essence.EARTH;
            case COLD -> defender == Essence.WATER || defender == Essence.AIR;
            case VOLT -> defender == Essence.WATER || defender == Essence.AIR;
            case EARTH -> defender == Essence.VOLT || defender == Essence.HEAT;
            case AIR -> defender == Essence.EARTH;
            case NATURE -> defender == Essence.WATER || defender == Essence.EARTH;
            case LIGHT -> defender == Essence.DARK;
            case DARK -> defender == Essence.LIGHT;
            case ARCANE -> defender == Essence.LIGHT || defender == Essence.DARK;
            case NONE -> false;
        };
    }

    /** Remembers the caster's stance (essence of the last spell cast). */
    public static void onCast(ServerPlayer caster, Spell spell) {
        CompoundTag tag = caster.getPersistentData();
        tag.putByte(STANCE, (byte) of(spell.getElement()).ordinal());
        tag.putLong(STANCE_AT, caster.serverLevel().getGameTime());
    }

    public static Essence essenceOf(LivingEntity target, long now) {
        if (target instanceof Player) {
            CompoundTag tag = target.getPersistentData();
            if (!tag.contains(STANCE) || now - tag.getLong(STANCE_AT) > STANCE_TICKS) {
                return Essence.NONE;
            }
            return Essence.byId(tag.getByte(STANCE));
        }
        if (target.getPersistentData().contains("elm_ess")) {
            return Essence.byId(target.getPersistentData().getByte("elm_ess"));
        }
        EntityType<?> type = target.getType();
        if (type == EntityType.BLAZE || type == EntityType.MAGMA_CUBE || type == EntityType.GHAST
                || type == EntityType.STRIDER) {
            return Essence.HEAT;
        }
        if (type == EntityType.STRAY || type == EntityType.SNOW_GOLEM || type == EntityType.POLAR_BEAR) {
            return Essence.COLD;
        }
        if (type == EntityType.DROWNED || type == EntityType.GUARDIAN || type == EntityType.ELDER_GUARDIAN
                || type == EntityType.SQUID || type == EntityType.GLOW_SQUID) {
            return Essence.WATER;
        }
        if (type == EntityType.ENDERMAN || type == EntityType.ENDERMITE || type == EntityType.SHULKER
                || type == EntityType.ENDER_DRAGON) {
            return Essence.ARCANE;
        }
        if (target.getMobType() == MobType.UNDEAD) {
            return Essence.DARK;
        }
        return Essence.NONE;
    }

    /** Damage factor of a spell against a target from the counter table. */
    public static float counterFactor(Spell spell, LivingEntity target, long now) {
        Essence a = of(spell.getElement());
        Essence d = essenceOf(target, now);
        if (a == Essence.NONE || d == Essence.NONE || a == d) {
            return 1.0F;
        }
        if (beats(a, d)) {
            return STRONG;
        }
        return beats(d, a) ? WEAK : 1.0F;
    }

    // ------------------------------------------------------------------ reactions

    /** Which reaction a hit of {@code hit} on a target marked with {@code mark} sets off, or null. */
    public static Reaction reaction(Essence mark, Essence hit) {
        if (mark == Essence.NONE || hit == Essence.NONE || mark == hit) {
            return null;
        }
        if (hit == Essence.ARCANE || mark == Essence.ARCANE) {
            return Reaction.RESONANCE;
        }
        if (pair(mark, hit, Essence.HEAT, Essence.COLD)) return Reaction.STEAM;
        if (pair(mark, hit, Essence.HEAT, Essence.WATER)) return Reaction.BOIL;
        if (pair(mark, hit, Essence.WATER, Essence.VOLT)) return Reaction.CONDUCT;
        if (pair(mark, hit, Essence.WATER, Essence.COLD)) return Reaction.FREEZE;
        if (pair(mark, hit, Essence.HEAT, Essence.VOLT)) return Reaction.PLASMA_BURST;
        if (pair(mark, hit, Essence.COLD, Essence.VOLT)) return Reaction.BRITTLE;
        if (pair(mark, hit, Essence.HEAT, Essence.NATURE)) return Reaction.WILDFIRE;
        if (pair(mark, hit, Essence.EARTH, Essence.WATER)) return Reaction.MUD;
        if (pair(mark, hit, Essence.EARTH, Essence.VOLT)) return Reaction.MAGNETIC;
        if (pair(mark, hit, Essence.EARTH, Essence.AIR)) return Reaction.SANDSTORM;
        if (pair(mark, hit, Essence.NATURE, Essence.WATER)) return Reaction.BLOOM;
        if (pair(mark, hit, Essence.LIGHT, Essence.DARK)) return Reaction.ECLIPSE;
        if (pair(mark, hit, Essence.NATURE, Essence.DARK)) return Reaction.WITHER;
        if (mark == Essence.AIR || hit == Essence.AIR) {
            Essence other = mark == Essence.AIR ? hit : mark;
            if (other == Essence.HEAT || other == Essence.WATER || other == Essence.COLD || other == Essence.VOLT
                    || other == Essence.NATURE) {
                return Reaction.GALE;
            }
        }
        return null;
    }

    private static boolean pair(Essence a, Essence b, Essence x, Essence y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    static boolean isReacting() {
        return reacting;
    }

    /**
     * Called after a spell hit landed on {@code target} for {@code dealt} damage: fires a reaction with the
     * target's mark, or leaves this spell's mark.
     */
    static void onHit(SpellContext ctx, LivingEntity target, float dealt, DamageSource source) {
        if (reacting || !target.isAlive()) {
            return;
        }
        Essence hit = of(ctx.spell().getElement());
        if (hit == Essence.NONE) {
            return;
        }
        long now = ctx.gameTime();
        CompoundTag tag = target.getPersistentData();
        Essence mark = tag.getLong(MARK_UNTIL) > now ? Essence.byId(tag.getByte(MARK)) : Essence.NONE;
        Reaction r = reaction(mark, hit);
        if (r == null || tag.getLong(REACT_UNTIL) > now) {
            if (r == null) {
                tag.putByte(MARK, (byte) hit.ordinal());
                tag.putLong(MARK_UNTIL, now + (Mastery.hasCatalyst(ctx.caster(), ctx.spell()) ? CATALYST_MARK_TICKS : MARK_TICKS));
            }
            return;
        }
        tag.putLong(REACT_UNTIL, now + REACT_COOLDOWN);
        if (r == Reaction.RESONANCE) {
            // the mark stays, so an arcane follow-up can still be combined with the first element
            tag.putLong(MARK_UNTIL, now + MARK_TICKS);
        } else {
            tag.remove(MARK);
            tag.remove(MARK_UNTIL);
        }
        reacting = true;
        try {
            // 0.18.0 Catalyst perk: this element's reactions hit half again as hard
            play(ctx, target, Mastery.hasCatalyst(ctx.caster(), ctx.spell()) ? dealt * 1.5F : dealt, source, r, mark, hit, now);
            Mastery.onReaction(ctx.caster(), ctx.spell());
        } finally {
            reacting = false;
        }
        Vec3 c = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
        SpellFx.send(ctx.level(), ctx.spell(), SpellFxPacket.FX_REACTION, c, 0.0F, 0.0F, target.getId(),
                r.ordinal() | (mark.ordinal() << 8));
    }

    private static void play(SpellContext ctx, LivingEntity target, float dealt, DamageSource source, Reaction r,
                             Essence mark, Essence hit, long now) {
        ServerPlayer caster = ctx.caster();
        Vec3 c = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        switch (r) {
            case STEAM -> {
                bonus(target, source, dealt, 0.5F);
                target.removeEffect(ElementalBGRegistries.FROZEN.get());
                target.setTicksFrozen(0);
                target.clearFire();
                target.removeEffect(ElementalBGRegistries.SCORCH.get());
                for (LivingEntity e : around(ctx, c, 3.5D, target, true)) {
                    effect(e, caster, MobEffects.BLINDNESS, 30, 0);
                    effect(e, caster, MobEffects.MOVEMENT_SLOWDOWN, 60, 0);
                }
            }
            case BOIL -> {
                bonus(target, source, dealt, 0.6F);
                effect(target, caster, MobEffects.WEAKNESS, 80, 0);
            }
            case CONDUCT -> {
                bonus(target, source, dealt, 0.3F);
                effect(target, caster, ElementalBGRegistries.STUNNED.get(), 10, 0);
                for (LivingEntity e : around(ctx, c, 6.0D, target, false)) {
                    hurt(e, source, dealt * 0.5F);
                    effect(e, caster, ElementalBGRegistries.STUNNED.get(), 10, 0);
                }
            }
            case FREEZE -> {
                bonus(target, source, dealt, 0.2F);
                effect(target, caster, ElementalBGRegistries.FROZEN.get(), 50, 0);
                target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 50, 300));
            }
            case PLASMA_BURST -> {
                bonus(target, source, dealt, 0.3F);
                for (LivingEntity e : around(ctx, c, 3.5D, target, false)) {
                    hurt(e, source, dealt * 0.6F);
                    SpellDamage.knockbackFrom(e, target.position(), 0.8F);
                }
            }
            case BRITTLE -> {
                bonus(target, source, dealt, 0.4F);
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
            }
            case WILDFIRE -> {
                target.setSecondsOnFire(6);
                effect(target, caster, ElementalBGRegistries.SCORCH.get(), 120, 0);
                for (LivingEntity e : around(ctx, c, 4.0D, target, false)) {
                    if (e.getPersistentData().getLong(REACT_UNTIL) > now) {
                        continue;
                    }
                    e.setSecondsOnFire(4);
                    effect(e, caster, ElementalBGRegistries.SCORCH.get(), 80, 0);
                }
            }
            case MUD -> {
                effect(target, caster, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
                effect(target, caster, ElementalBGRegistries.ROOTED.get(), 20, 0);
            }
            case MAGNETIC -> {
                bonus(target, source, dealt, 0.25F);
                effect(target, caster, ElementalBGRegistries.STUNNED.get(), 25, 0);
            }
            case GALE -> {
                Essence carried = mark == Essence.AIR ? hit : mark;
                for (LivingEntity e : around(ctx, c, 5.0D, target, false)) {
                    hurt(e, source, dealt * 0.4F);
                    CompoundTag t = e.getPersistentData();
                    t.putByte(MARK, (byte) carried.ordinal());
                    t.putLong(MARK_UNTIL, now + MARK_TICKS);
                }
            }
            case SANDSTORM -> {
                bonus(target, source, dealt, 0.3F);
                for (LivingEntity e : around(ctx, c, 4.0D, target, true)) {
                    effect(e, caster, MobEffects.BLINDNESS, 40, 0);
                }
            }
            case BLOOM -> {
                caster.heal(dealt * 0.2F);
                effect(target, caster, ElementalBGRegistries.ROOTED.get(), 30, 0);
            }
            case ECLIPSE -> {
                bonus(target, source, dealt, 0.8F);
                effect(target, caster, MobEffects.BLINDNESS, 40, 0);
            }
            case WITHER -> {
                bonus(target, source, dealt, 0.2F);
                effect(target, caster, MobEffects.WITHER, 80, 1);
            }
            case RESONANCE -> bonus(target, source, dealt, 0.35F);
        }
    }

    private static void bonus(LivingEntity target, DamageSource source, float dealt, float share) {
        hurt(target, source, dealt * share);
    }

    private static void hurt(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0.0F || !target.isAlive()) {
            return;
        }
        target.invulnerableTime = 0;
        target.hurt(source, amount);
    }

    private static List<LivingEntity> around(SpellContext ctx, Vec3 c, double radius, LivingEntity target,
                                             boolean includeTarget) {
        List<LivingEntity> list = SpellTargeting.inSphere(ctx, c, radius, SPLASH_TARGETS + 1);
        if (!includeTarget) {
            list.remove(target);
        }
        while (list.size() > SPLASH_TARGETS) {
            list.remove(list.size() - 1);
        }
        return list;
    }

    private static void effect(LivingEntity target, LivingEntity source, MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true), source);
    }
}
