package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementStatus;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Objects;

/**
 * Immutable data definition of one spell. Behaviour lives in the archetype executors
 * ({@code spell.archetype}); this class only carries parameters.
 */
public final class Spell {
    /** Hard cap of entities a single activation can hit (CPU guard for big mob crowds). */
    public static final int MAX_TARGETS_CAP = 20;

    private final SpellRef ref;
    private final String id;
    private final String nameKey;
    private final boolean genericName;
    private final SpellArchetype archetype;
    private final SpellShape shape;
    private final ElementStatus status;
    /** 0.8.0: mana paid per point of a spell table's former stamina cost (25 stamina = 10 mana). */
    public static final float STAMINA_TO_MANA = 0.4F;
    private final float manaCost;
    private final int cooldownTicks;
    private final int chargeTicks;
    private final float damage;
    /** 0.21.0 balance pass: factor on every hit this spell deals (see {@link SpellBalance}). */
    private final float balance;
    private final float range;
    private final float radius;
    private final int durationTicks;
    private final int count;
    private final float speed;
    private final float knockback;
    private final int statusTicks;
    private final int pierce;
    private final int maxTargets;
    private final float heal;
    private final boolean terrain;
    private final SpellMechanic mechanic;
    /** Projectile passes through blocks (sound waves). */
    private final boolean phasing;
    /** 0.10.0: generated Ultra Ultimate: displayed as "<ultimate name> + Ultra". */
    @javax.annotation.Nullable
    private final Spell derivedFrom;
    /** 0.10.0: former armor spell turned into an energy burst: displayed as "<old name> + Burst". */
    private final boolean convertedShield;
    /** Raw (unscaled) parameters, kept so an Ultra Ultimate can be derived from the ultimate. */
    private final Builder source;

    /** Global power multipliers applied to the hand-written spell data (0.7.0, force raised in 0.10.0). */
    public static final float POWER_DAMAGE = 1.3F;
    public static final float POWER_RADIUS = 1.25F;
    public static final float POWER_KNOCKBACK = 2.0F;

    /**
     * Size pass (0.9.0, raised in 0.10.0 and again in 0.14.0): every spell is bigger, ultimates and area
     * spells the most.
     */
    private static float sizeBoost(SpellArchetype archetype, boolean ultra) {
        // 0.20.0 remake: every spell about 20% bigger again, the ultimates (skills 5 and 6) much bigger
        return switch (archetype) {
            case ULTIMATE_CATASTROPHE -> ultra ? 3.4F : 2.8F;
            case AOE_ZONE -> 2.1F;
            case SHIELD_COUNTER -> 1.85F;
            case BEAM_RAY -> 1.75F;
            default -> 1.8F;
        };
    }

    /** 0.14.0: largest radius after the size pass, so the biggest ultimates stay inside sane bounds (0.20.0: wider). */
    private static float radiusCap(SpellArchetype archetype, boolean ultra) {
        return switch (archetype) {
            case ULTIMATE_CATASTROPHE -> ultra ? 48.0F : 40.0F;
            case AOE_ZONE -> 22.0F;
            default -> 14.0F;
        };
    }

    /** 0.20.0: skills 5 and 6 (whatever their archetype) are wider still. */
    private static float slotSize(int index) {
        return index == ElementalProgression.ULTRA_INDEX ? 1.2F : index == ElementalProgression.ULTIMATE_INDEX ? 1.15F : 1.0F;
    }

    /** 0.20.0: Ultimate and Ultra Ultimate stay on the field longer (0.21.0: x2.0 and x2.5, was x1.4 and x1.6). */
    public static float slotDuration(int index) {
        return index == ElementalProgression.ULTRA_INDEX ? 2.5F : index == ElementalProgression.ULTIMATE_INDEX ? 2.0F : 1.0F;
    }

    /** 0.10.0: shooting spells reach further, mobility spells travel further, aimed areas land further. */
    private static float rangeBoost(SpellArchetype archetype) {
        return switch (archetype) {
            case PROJECTILE_BARRAGE, BEAM_RAY -> 1.5F;
            case MOBILITY_DASH -> 1.6F;
            default -> 1.3F;
        };
    }

    /** 0.10.0: zones, beams and ultimates stay on the field longer. */
    private static float durationBoost(SpellArchetype archetype, SpellShape shape) {
        return switch (archetype) {
            case AOE_ZONE, ULTIMATE_CATASTROPHE, BEAM_RAY, SHIELD_COUNTER -> 1.5F;
            case MOBILITY_DASH -> shape == SpellShape.FLIGHT ? 1.4F : 1.0F;
            default -> 1.0F;
        };
    }

    private Spell(Builder b) {
        if (b.shape.getArchetype() != b.archetype) {
            throw new IllegalArgumentException("Shape " + b.shape + " does not belong to " + b.archetype);
        }
        this.source = b;
        this.ref = new SpellRef(b.element, b.index);
        this.id = ref.key();
        this.derivedFrom = b.derivedFrom;
        this.convertedShield = b.convertedShield;
        this.genericName = b.name == null;
        this.nameKey = genericName
                ? "spell." + ElementalBG.MODID + ".generic." + b.index
                : "spell." + ElementalBG.MODID + "." + b.element.getId() + "." + b.name;
        this.archetype = b.archetype;
        this.shape = b.shape;
        this.status = b.status != null ? b.status : b.element.getStatus();
        // 0.8.0: stamina is gone; former stamina costs of mobility spells are paid in mana instead
        this.manaCost = b.manaCost + b.legacyStamina * STAMINA_TO_MANA;
        this.cooldownTicks = SpellBalance.cooldown(b.index, b.archetype, b.cooldownTicks);
        this.balance = SpellBalance.damageFactor(ref.key());
        this.chargeTicks = b.archetype.requiresCharge() ? Math.max(b.chargeTicks, 10) : b.chargeTicks;
        // 0.7.0 power pass: every spell hits harder, reaches wider and pushes further
        boolean ultra = b.index == ElementalProgression.ULTRA_INDEX;
        this.damage = b.damage * POWER_DAMAGE;
        this.range = Math.min(96.0F, b.range * rangeBoost(b.archetype));
        float cap = radiusCap(b.archetype, ultra) * (b.archetype == SpellArchetype.ULTIMATE_CATASTROPHE ? 1.0F : slotSize(b.index));
        this.radius = Math.min(cap, b.radius * POWER_RADIUS * sizeBoost(b.archetype, ultra) * slotSize(b.index));
        this.durationTicks = b.shape == SpellShape.ERUPTION ? b.durationTicks
                : Math.round(b.durationTicks * durationBoost(b.archetype, b.shape) * slotDuration(b.index));
        this.count = b.count;
        // 0.10.0: shots leave the hand faster
        this.speed = b.archetype == SpellArchetype.PROJECTILE_BARRAGE ? Math.min(6.0F, b.speed * 1.25F) : b.speed;
        this.knockback = b.knockback > 0.0F || b.damage > 0.0F ? b.knockback * POWER_KNOCKBACK + 0.35F : 0.0F;
        this.statusTicks = Math.round(b.statusTicks * 1.5F);
        this.pierce = b.pierce;
        this.maxTargets = Math.min(MAX_TARGETS_CAP, b.maxTargets);
        this.heal = b.heal;
        this.terrain = b.terrain;
        this.mechanic = b.mechanic;
        this.phasing = b.phasing;
    }

    /**
     * 0.10.0: Ultra Ultimate generated from an element's ultimate (elements whose kit has not been
     * hand-written yet): same shape, a lot bigger and stronger, longer charge and cooldown.
     */
    public static Spell ultraFrom(Spell ultimate) {
        Builder s = ultimate.source;
        Builder b = new Builder(s.element, ElementalProgression.ULTRA_INDEX, null, s.archetype);
        b.copyFrom(s);
        b.derivedFrom = ultimate;
        b.manaCost = Math.max(85.0F, s.manaCost * 1.5F);
        b.cooldownTicks = Math.max(1500, Math.round(s.cooldownTicks * 1.6F));
        b.chargeTicks = Math.max(40, s.chargeTicks + 10);
        b.damage = s.damage * 1.6F;
        b.radius = Math.min(24.0F, s.radius * 1.15F);
        b.durationTicks = Math.round(s.durationTicks * 1.3F);
        b.statusTicks = Math.round(s.statusTicks * 1.3F);
        b.knockback = Math.min(4.0F, s.knockback * 1.3F + 0.2F);
        b.heal = s.heal * 1.5F;
        b.terrain = true;
        return b.build();
    }

    /** Named spell, translation key {@code spell.<modid>.<element>.<name>}. */
    public static Builder builder(Element element, int index, String name, SpellArchetype archetype) {
        return new Builder(element, index, Objects.requireNonNull(name), archetype);
    }

    /** Auto-generated spell, displayed as "<Element> + generic slot name". */
    static Builder generic(Element element, int index, SpellArchetype archetype) {
        return new Builder(element, index, null, archetype);
    }

    public SpellRef getRef() {
        return ref;
    }

    public String getId() {
        return id;
    }

    public Element getElement() {
        return ref.element();
    }

    public int getIndex() {
        return ref.index();
    }

    /** Ultimate or Ultra Ultimate (both charge with a magic circle). */
    public boolean isUltimate() {
        return ref.isUltimate();
    }

    /** The 6th skill (0.10.0). */
    public boolean isUltra() {
        return ref.isUltra();
    }

    public SpellMechanic getMechanic() {
        return mechanic;
    }

    public boolean isPhasing() {
        return phasing;
    }

    public SpellArchetype getArchetype() {
        return archetype;
    }

    public SpellShape getShape() {
        return shape;
    }

    public ElementStatus getStatus() {
        return status;
    }

    public float getManaCost() {
        return manaCost;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public int getChargeTicks() {
        return chargeTicks;
    }

    /** 0.21.0: balance factor applied by SpellDamage to every hit of this spell. */
    public float getBalance() {
        return balance;
    }

    /** Damage of one main hit as shown in menus (base damage times the balance factor). */
    public float getShownDamage() {
        return damage * balance;
    }

    public float getDamage() {
        return damage;
    }

    public float getRange() {
        return range;
    }

    public float getRadius() {
        return radius;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public int getCount() {
        return count;
    }

    public float getSpeed() {
        return speed;
    }

    public float getKnockback() {
        return knockback;
    }

    public int getStatusTicks() {
        return statusTicks;
    }

    public int getPierce() {
        return pierce;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public float getHeal() {
        return heal;
    }

    /**
     * 0.14.0: every spell can change the terrain (tier and size decide how much), except the elements whose
     * nature is not physical ({@link com.placeholder.modid.elementalbg.spell.terrain.SpellDestruction#breaksBlocks}).
     */
    public boolean modifiesTerrain() {
        return com.placeholder.modid.elementalbg.spell.terrain.SpellDestruction.breaksBlocks(getElement());
    }

    public String getNameKey() {
        return nameKey;
    }

    public MutableComponent getDisplayName() {
        if (derivedFrom != null) {
            return Component.translatable("spell." + ElementalBG.MODID + ".ultra_of", derivedFrom.getDisplayName());
        }
        if (convertedShield) {
            return Component.translatable("spell." + ElementalBG.MODID + ".burst_of",
                    genericName ? Component.translatable(nameKey, getElement().getDisplayName()) : Component.translatable(nameKey));
        }
        if (genericName) {
            return Component.translatable(nameKey, getElement().getDisplayName());
        }
        return Component.translatable(nameKey);
    }

    public static final class Builder {
        private final Element element;
        private final int index;
        private final String name;
        private final SpellArchetype archetype;
        private SpellShape shape;
        private ElementStatus status;
        private float manaCost = 10.0F;
        private float legacyStamina = 0.0F;
        private int cooldownTicks = 60;
        private int chargeTicks = 0;
        private float damage = 4.0F;
        private float range = 24.0F;
        private float radius = 3.0F;
        private int durationTicks = 20;
        private int count = 1;
        private float speed = 1.6F;
        private float knockback = 0.4F;
        private int statusTicks = 60;
        private int pierce = 0;
        private int maxTargets = 15;
        private float heal = 0.0F;
        private boolean terrain = false;
        private SpellMechanic mechanic = SpellMechanic.NONE;
        private boolean phasing = false;
        private Spell derivedFrom;
        private boolean convertedShield;

        private Builder(Element element, int index, String name, SpellArchetype archetype) {
            this.element = Objects.requireNonNull(element);
            this.index = index;
            this.name = name;
            this.archetype = Objects.requireNonNull(archetype);
            this.shape = SpellShape.defaultFor(archetype);
        }

        public Builder shape(SpellShape value) {
            this.shape = Objects.requireNonNull(value);
            return this;
        }

        public Builder status(ElementStatus value) {
            this.status = value;
            return this;
        }

        public Builder mana(float value) {
            this.manaCost = Math.max(0.0F, value);
            return this;
        }

        /**
         * Legacy stamina cost from the spell tables. Since 0.8.0 there is no stamina bar: the value is
         * converted to extra mana ({@link #STAMINA_TO_MANA} mana per stamina point).
         */
        public Builder stamina(float value) {
            this.legacyStamina = Math.max(0.0F, value);
            return this;
        }

        public Builder cooldown(int ticks) {
            this.cooldownTicks = Math.max(0, ticks);
            return this;
        }

        public Builder charge(int ticks) {
            this.chargeTicks = Math.max(0, ticks);
            return this;
        }

        public Builder damage(float value) {
            this.damage = Math.max(0.0F, value);
            return this;
        }

        public Builder range(float value) {
            this.range = Math.max(0.0F, Math.min(96.0F, value));
            return this;
        }

        public Builder radius(float value) {
            this.radius = Math.max(0.0F, Math.min(24.0F, value));
            return this;
        }

        public Builder duration(int ticks) {
            this.durationTicks = Math.max(1, ticks);
            return this;
        }

        public Builder count(int value) {
            this.count = Math.max(1, Math.min(32, value));
            return this;
        }

        public Builder speed(float value) {
            this.speed = Math.max(0.05F, Math.min(6.0F, value));
            return this;
        }

        public Builder knockback(float value) {
            this.knockback = Math.max(0.0F, Math.min(4.0F, value));
            return this;
        }

        public Builder statusTicks(int ticks) {
            this.statusTicks = Math.max(0, ticks);
            return this;
        }

        public Builder pierce(int value) {
            this.pierce = Math.max(0, value);
            return this;
        }

        public Builder maxTargets(int value) {
            this.maxTargets = Math.max(1, value);
            return this;
        }

        public Builder heal(float value) {
            this.heal = Math.max(0.0F, value);
            return this;
        }

        public Builder terrain(boolean value) {
            this.terrain = value;
            return this;
        }

        public Builder mechanic(SpellMechanic value) {
            this.mechanic = Objects.requireNonNull(value);
            return this;
        }

        /** Projectile flies through blocks. */
        public Builder phasing(boolean value) {
            this.phasing = value;
            return this;
        }

        private void copyFrom(Builder o) {
            shape = o.shape;
            status = o.status;
            manaCost = o.manaCost;
            legacyStamina = o.legacyStamina;
            cooldownTicks = o.cooldownTicks;
            chargeTicks = o.chargeTicks;
            damage = o.damage;
            range = o.range;
            radius = o.radius;
            durationTicks = o.durationTicks;
            count = o.count;
            speed = o.speed;
            knockback = o.knockback;
            statusTicks = o.statusTicks;
            pierce = o.pierce;
            maxTargets = o.maxTargets;
            heal = o.heal;
            terrain = o.terrain;
            mechanic = o.mechanic;
            phasing = o.phasing;
        }

        public Spell build() {
            // 0.10.0: armor / absorb shields are gone; elements not yet reworked turn them into an energy burst
            if (archetype == SpellArchetype.SHIELD_COUNTER && shape == SpellShape.SPHERE_SHIELD) {
                Builder b = new Builder(element, index, name, SpellArchetype.AOE_ZONE);
                b.copyFrom(this);
                b.shape = SpellShape.SHOCKWAVE;
                b.convertedShield = true;
                b.damage = Math.max(damage, 6.0F * tierPower(element));
                b.radius = Math.max(radius, 4.5F);
                b.knockback = Math.max(knockback, 1.2F);
                b.statusTicks = Math.max(statusTicks, 60);
                b.cooldownTicks = Math.min(cooldownTicks, 160);
                return new Spell(b);
            }
            return new Spell(this);
        }

        private static float tierPower(Element element) {
            return switch (element.getTier()) {
                case STARTER -> 1.0F;
                case BASIC -> 1.1F;
                case COMMON_FUSION -> 1.25F;
                case RARE -> 1.4F;
                case SUPERIOR -> 1.6F;
            };
        }
    }
}
