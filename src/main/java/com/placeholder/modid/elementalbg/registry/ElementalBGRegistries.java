package com.placeholder.modid.elementalbg.registry;

import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import com.placeholder.modid.elementalbg.entity.SpellBeamEntity;
import com.placeholder.modid.elementalbg.entity.SpellConstructEntity;
import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import com.placeholder.modid.elementalbg.entity.SpellZoneEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import com.placeholder.modid.elementalbg.staff.ElementStaffItem;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import net.minecraftforge.eventbus.api.IEventBus;
import com.placeholder.modid.elementalbg.explore.AltarBlockEntity;
import com.placeholder.modid.elementalbg.explore.ElementAltarBlock;
import com.placeholder.modid.elementalbg.explore.ElementCoreItem;
import com.placeholder.modid.elementalbg.explore.GuardianEntity;
import com.placeholder.modid.elementalbg.explore.ResonanceGemItem;
import com.placeholder.modid.elementalbg.explore.TempleStructure;
import com.placeholder.modid.elementalbg.explore.TemplePiece;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Every DeferredRegister of the module lives here. Host mods only call
 * {@link #register(IEventBus)}. Entities (phase 2) and menus (phase 4) are appended to
 * the registers declared below.
 */
public final class ElementalBGRegistries {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ElementalBG.MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ElementalBG.MODID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ElementalBG.MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ElementalBG.MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ElementalBG.MODID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, ElementalBG.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ElementalBG.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ElementalBG.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ElementalBG.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, ElementalBG.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, ElementalBG.MODID);

    // ------------------------------------------------------------------ 0.19.0 exploration
    public static final RegistryObject<EntityType<GuardianEntity>> GUARDIAN = ENTITY_TYPES.register("guardian",
            () -> EntityType.Builder.<GuardianEntity>of(GuardianEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 3.1F).clientTrackingRange(10).fireImmune()
                    .build(ElementalBG.id("guardian").toString()));
    // 0.24.0 awakening trial
    public static final RegistryObject<EntityType<com.placeholder.modid.elementalbg.trial.ElementShadowEntity>> ELEMENT_SHADOW =
            ENTITY_TYPES.register("element_shadow", () -> EntityType.Builder
                    .<com.placeholder.modid.elementalbg.trial.ElementShadowEntity>of(
                            com.placeholder.modid.elementalbg.trial.ElementShadowEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).noSave()
                    .build(ElementalBG.id("element_shadow").toString()));
    // 0.25.0 element gates
    public static final RegistryObject<EntityType<com.placeholder.modid.elementalbg.gate.ElementGateEntity>> ELEMENT_GATE =
            ENTITY_TYPES.register("element_gate", () -> EntityType.Builder
                    .<com.placeholder.modid.elementalbg.gate.ElementGateEntity>of(
                            com.placeholder.modid.elementalbg.gate.ElementGateEntity::new, MobCategory.MISC)
                    .sized(4.4F, 4.8F).clientTrackingRange(12).updateInterval(20).fireImmune()
                    .build(ElementalBG.id("element_gate").toString()));
    // 0.26.0 domain (7th skill)
    public static final RegistryObject<EntityType<com.placeholder.modid.elementalbg.domain.DomainEntity>> DOMAIN =
            ENTITY_TYPES.register("domain", () -> EntityType.Builder
                    .<com.placeholder.modid.elementalbg.domain.DomainEntity>of(
                            com.placeholder.modid.elementalbg.domain.DomainEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(10).fireImmune()
                    .build(ElementalBG.id("domain").toString()));
    public static final RegistryObject<net.minecraft.world.level.block.Block> ELEMENT_ALTAR = BLOCKS.register("element_altar",
            () -> new ElementAltarBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                    .strength(-1.0F, 3600000.0F).noLootTable().lightLevel(s -> 9)
                    .sound(net.minecraft.world.level.block.SoundType.DEEPSLATE_BRICKS)));
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<AltarBlockEntity>> ALTAR_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("element_altar", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(AltarBlockEntity::new, ELEMENT_ALTAR.get()).build(null));
    public static final RegistryObject<net.minecraft.world.level.levelgen.structure.StructureType<TempleStructure>> TEMPLE_STRUCTURE =
            STRUCTURE_TYPES.register("elemental_temple", () -> () -> TempleStructure.CODEC);
    public static final RegistryObject<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> TEMPLE_PIECE =
            STRUCTURE_PIECES.register("elemental_temple", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType) tag -> new TemplePiece(null, tag));

    // ------------------------------------------------------------------ Spell entities (never saved, NoopRenderer + client particles)
    public static final RegistryObject<EntityType<SpellProjectileEntity>> SPELL_PROJECTILE = ENTITY_TYPES.register("spell_projectile",
            () -> EntityType.Builder.<SpellProjectileEntity>of(SpellProjectileEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).setShouldReceiveVelocityUpdates(true)
                    .fireImmune().noSummon().build(ElementalBG.id("spell_projectile").toString()));
    public static final RegistryObject<EntityType<SpellBeamEntity>> SPELL_BEAM = ENTITY_TYPES.register("spell_beam",
            () -> EntityType.Builder.<SpellBeamEntity>of(SpellBeamEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(4).setShouldReceiveVelocityUpdates(false)
                    .fireImmune().noSummon().build(ElementalBG.id("spell_beam").toString()));
    public static final RegistryObject<EntityType<SpellZoneEntity>> SPELL_ZONE = ENTITY_TYPES.register("spell_zone",
            () -> EntityType.Builder.<SpellZoneEntity>of(SpellZoneEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).setShouldReceiveVelocityUpdates(false)
                    .fireImmune().noSummon().build(ElementalBG.id("spell_zone").toString()));
    public static final RegistryObject<EntityType<SpellConstructEntity>> SPELL_CONSTRUCT = ENTITY_TYPES.register("spell_construct",
            () -> EntityType.Builder.<SpellConstructEntity>of(SpellConstructEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.8F).clientTrackingRange(8).updateInterval(3).setShouldReceiveVelocityUpdates(false)
                    .fireImmune().noSummon().build(ElementalBG.id("spell_construct").toString()));

    /** 0.20.0: spell summons (one entity per summon, glued to the caster on the client). */
    public static final RegistryObject<EntityType<com.placeholder.modid.elementalbg.entity.SpellSummonEntity>> SPELL_SUMMON =
            ENTITY_TYPES.register("spell_summon",
            () -> EntityType.Builder.<com.placeholder.modid.elementalbg.entity.SpellSummonEntity>of(
                            com.placeholder.modid.elementalbg.entity.SpellSummonEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(10).setShouldReceiveVelocityUpdates(false)
                    .fireImmune().noSummon().build(ElementalBG.id("spell_summon").toString()));

    // ------------------------------------------------------------------ Items
    public static final RegistryObject<Item> ELEMENTAL_SHARD = ITEMS.register("elemental_shard",
            () -> new ElementalCurrencyItem(ElementalCurrencyItem.Kind.SHARD,
                    new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ELEMENTAL_DIAMOND = ITEMS.register("elemental_diamond",
            () -> new ElementalCurrencyItem(ElementalCurrencyItem.Kind.DIAMOND,
                    new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SPELL_SCROLL = ITEMS.register("spell_scroll",
            () -> new SpellScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ELEMENT_CORE = ITEMS.register("element_core",
            () -> new ElementCoreItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> RESONANCE_GEM = ITEMS.register("resonance_gem",
            () -> new ResonanceGemItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> ELEMENT_ALTAR_ITEM = ITEMS.register("element_altar",
            () -> new net.minecraft.world.item.BlockItem(ELEMENT_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> GUARDIAN_SPAWN_EGG = ITEMS.register("guardian_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(GUARDIAN, 0x2A2433, 0xFFB347, new Item.Properties()));

    // Trượng nguyên tố (gộp từ mod 4 trượng)
    public static final RegistryObject<Item> FIRE_STAFF = staff(StaffElement.FIRE);
    public static final RegistryObject<Item> ICE_STAFF = staff(StaffElement.ICE);
    public static final RegistryObject<Item> LIGHTNING_STAFF = staff(StaffElement.LIGHTNING);
    public static final RegistryObject<Item> EARTH_STAFF = staff(StaffElement.EARTH);

    // ------------------------------------------------------------------ Mob effects
    public static final RegistryObject<MobEffect> STUNNED = MOB_EFFECTS.register("stunned",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0xFFF36B)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a01",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a02",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
    public static final RegistryObject<MobEffect> ROOTED = MOB_EFFECTS.register("rooted",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0x3FBF3F)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a03",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
    public static final RegistryObject<MobEffect> FROZEN = MOB_EFFECTS.register("frozen",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0xA8E6FF)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a04",
                            -0.6D, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a05",
                            -0.4D, AttributeModifier.Operation.MULTIPLY_TOTAL));
    public static final RegistryObject<MobEffect> TIME_STOPPED = MOB_EFFECTS.register("time_stopped",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0xE8C66A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a06",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a07",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** 0.10.0 fire DoT. */
    public static final RegistryObject<MobEffect> SCORCH = MOB_EFFECTS.register("scorch",
            () -> new ScorchEffect(MobEffectCategory.HARMFUL, 0xFF6A1A));
    /** 0.10.0 water: locked in a floating bubble (movement handled by the bubble zone). */
    public static final RegistryObject<MobEffect> BUBBLED = MOB_EFFECTS.register("bubbled",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0x5FC8FF)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a08",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "6f0a9c1e-2d7b-4c55-9a3e-1b8e2f4c7a09",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** Gravity signature: lift, hang, slam (see {@link GravityLiftEffect}). */
    public static final RegistryObject<MobEffect> GRAVITY_LIFT = MOB_EFFECTS.register("gravity_lift",
            () -> new GravityLiftEffect(MobEffectCategory.HARMFUL, 0x5B2A86));

    /** 0.12.0 Light: white flash on the screen of players, mobs lose their target. */
    public static final RegistryObject<MobEffect> DAZZLED = MOB_EFFECTS.register("dazzled",
            () -> new MindEffect(MobEffectCategory.HARMFUL, 0xFFF7C2, false));
    /** 0.12.0 Nightmare: inverted movement keys for players, mobs wander off. */
    public static final RegistryObject<MobEffect> DISORIENTED = MOB_EFFECTS.register("disoriented",
            () -> new MindEffect(MobEffectCategory.HARMFUL, 0x8A0F3C, true));
    /** 0.12.0 Phoenix: the next lethal hit revives the player in a burst of fire instead. */
    public static final RegistryObject<MobEffect> REBIRTH = MOB_EFFECTS.register("rebirth",
            () -> new ElementalStatusEffect(MobEffectCategory.BENEFICIAL, 0xFF7A1A));

    /** 0.13.0 Reaper: healing of any kind is blocked while it lasts. */
    public static final RegistryObject<MobEffect> SOUL_SEAL = MOB_EFFECTS.register("soul_seal",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0x3A3A48));
    /** 0.13.0 Acid: -20% armor per level (the hits that apply it also eat armor durability). */
    public static final RegistryObject<MobEffect> CORRODED = MOB_EFFECTS.register("corroded",
            () -> new ElementalStatusEffect(MobEffectCategory.HARMFUL, 0x9BE22B)
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
                            "6a3b1f52-6c1e-4b8e-9b55-3c2f0d5e7a01", -0.2D,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));

    // ------------------------------------------------------------------ Sounds
    public static final RegistryObject<SoundEvent> SPELL_CAST = sound("spell_cast");
    public static final RegistryObject<SoundEvent> SPELL_IMPACT = sound("spell_impact");
    public static final RegistryObject<SoundEvent> SPELL_ULTIMATE = sound("spell_ultimate");
    public static final RegistryObject<SoundEvent> ELEMENT_UNLOCK = sound("element_unlock");
    public static final RegistryObject<SoundEvent> FUSION_COMPLETE = sound("fusion_complete");

    // ------------------------------------------------------------------ Particles
    public static final RegistryObject<SimpleParticleType> ELEMENT_SPARK =
            PARTICLE_TYPES.register("element_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ELEMENT_GLOW =
            PARTICLE_TYPES.register("element_glow", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ELEMENT_RING =
            PARTICLE_TYPES.register("element_ring", () -> new SimpleParticleType(false));

    // ------------------------------------------------------------------ Creative tab
    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ElementalBG.MODID))
                    .icon(() -> new ItemStack(ELEMENTAL_DIAMOND.get()))
                    .displayItems((params, output) -> {
                        output.accept(ELEMENTAL_SHARD.get());
                        output.accept(ELEMENTAL_DIAMOND.get());
                        output.accept(SPELL_SCROLL.get());
                        output.accept(FIRE_STAFF.get());
                        output.accept(ICE_STAFF.get());
                        output.accept(LIGHTNING_STAFF.get());
                        output.accept(EARTH_STAFF.get());
                        output.accept(RESONANCE_GEM.get());
                        output.accept(ELEMENT_ALTAR_ITEM.get());
                        output.accept(GUARDIAN_SPAWN_EGG.get());
                        for (String id : GuardianEntity.ELEMENTS) {
                            output.accept(ElementCoreItem.of(id));
                        }
                    })
                    .build());

    private ElementalBGRegistries() {
    }

    private static RegistryObject<Item> staff(StaffElement element) {
        return ITEMS.register(element.key() + "_staff",
                () -> new ElementStaffItem(element, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    }

    public static Item staffFor(StaffElement element) {
        return switch (element) {
            case FIRE -> FIRE_STAFF.get();
            case ICE -> ICE_STAFF.get();
            case LIGHTNING -> LIGHTNING_STAFF.get();
            case EARTH -> EARTH_STAFF.get();
        };
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ElementalBG.id(name)));
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        STRUCTURE_TYPES.register(modEventBus);
        STRUCTURE_PIECES.register(modEventBus);
        modEventBus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent e) ->
                e.put(GUARDIAN.get(), GuardianEntity.createAttributes().build()));
        modEventBus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent e) ->
                e.put(ELEMENT_SHADOW.get(), com.placeholder.modid.elementalbg.trial.ElementShadowEntity.createAttributes().build()));
    }
}
