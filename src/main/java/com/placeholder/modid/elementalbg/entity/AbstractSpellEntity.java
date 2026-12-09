package com.placeholder.modid.elementalbg.entity;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.SpellShape;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Base of every spell entity. Light-weight by design:
 * <ul>
 *     <li>Never saved to disk ({@link #shouldBeSaved()} is false), so no orphan spells after reload.</li>
 *     <li>All static parameters travel once in the spawn packet ({@link IEntityAdditionalSpawnData}).</li>
 *     <li>Gameplay runs only in {@link #serverTick(SpellContext)}; {@link #clientTick()} only draws.</li>
 *     <li>Culling box is overridden to the real visual size of the effect.</li>
 * </ul>
 */
public abstract class AbstractSpellEntity extends Entity implements IEntityAdditionalSpawnData {
    @Nullable
    private UUID ownerUuid;
    private int ownerNetworkId = -1;
    private int elementIndex;
    private int spellIndex;
    private int shapeId;
    private float radius;
    private int lifetime = 20;
    private float damageMultiplier = 1.0F;
    @Nullable
    private Spell cachedSpell;

    protected AbstractSpellEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Server: binds the entity to its caster and spell. Call before {@code addFreshEntity}. */
    public void setup(ServerPlayer owner, Spell spell, float damageMultiplier, int lifetime, float radius) {
        this.ownerUuid = owner.getUUID();
        this.ownerNetworkId = owner.getId();
        this.elementIndex = spell.getElement().getNetworkIndex();
        this.spellIndex = spell.getIndex();
        this.shapeId = spell.getShape().ordinal();
        this.damageMultiplier = damageMultiplier;
        this.lifetime = Math.max(1, lifetime);
        this.radius = radius;
        this.cachedSpell = spell;
    }

    /** 0.10.0: zones spawned by an on-hit mechanic use their own shape (e.g. the bubble of a water shot). */
    protected void overrideShape(SpellShape shape) {
        this.shapeId = shape.ordinal();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        SpellContext ctx = context();
        if (ctx == null) {
            discard();
            return;
        }
        // 0.24.0: an element shadow's spells never change the terrain of the trial arena
        boolean shadow = ctx.caster() instanceof com.placeholder.modid.elementalbg.trial.ShadowPuppet;
        boolean was = shadow && com.placeholder.modid.elementalbg.spell.terrain.TerrainManager.suppress(true);
        try {
            if (tickCount >= lifetime) {
                onExpire(ctx);
                discard();
                return;
            }
            serverTick(ctx);
        } finally {
            if (shadow) {
                com.placeholder.modid.elementalbg.spell.terrain.TerrainManager.suppress(was);
            }
        }
    }

    protected abstract void serverTick(SpellContext ctx);

    protected void onExpire(SpellContext ctx) {
    }

    protected abstract void clientTick();

    /** Half-size of the visual effect, used for the culling box. */
    protected abstract double visualRadius();

    @Nullable
    protected SpellContext context() {
        ServerPlayer owner = getServerOwner();
        Spell spell = getSpell();
        if (owner == null || spell == null || !owner.isAlive() || owner.level() != level()) {
            return null;
        }
        return SpellContext.of(owner, spell, damageMultiplier);
    }

    @Nullable
    public ServerPlayer getServerOwner() {
        if (ownerUuid == null || !(level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
        if (player == null && ownerUuid.equals(com.placeholder.modid.elementalbg.trial.ShadowPuppet.PROFILE_ID)
                && serverLevel.getEntity(ownerNetworkId) instanceof com.placeholder.modid.elementalbg.trial.ElementShadowEntity shadow) {
            return shadow.puppet(); // 0.24.0: spells cast by an element shadow
        }
        return player;
    }

    /** Client or server: owner entity by network id (may be null if not tracked). */
    @Nullable
    public Entity getOwnerEntity() {
        return ownerNetworkId < 0 ? null : level().getEntity(ownerNetworkId);
    }

    @Nullable
    public Spell getSpell() {
        if (cachedSpell == null) {
            Element element = getElement();
            if (element != null) {
                cachedSpell = SpellRegistry.get(element, spellIndex);
            }
        }
        return cachedSpell;
    }

    @Nullable
    public Element getElement() {
        return ElementRegistry.byIndex(elementIndex);
    }

    public SpellShape getShape() {
        return SpellShape.byId(shapeId);
    }

    public float getRadius() {
        return radius;
    }

    public int getLifetime() {
        return lifetime;
    }

    protected void setLifetime(int lifetime) {
        this.lifetime = Math.max(1, lifetime);
    }

    // ------------------------------------------------------------------ spawn data

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(ownerNetworkId);
        buf.writeVarInt(elementIndex);
        buf.writeByte(spellIndex);
        buf.writeByte(shapeId);
        buf.writeFloat(radius);
        buf.writeVarInt(lifetime);
        writeExtraSpawnData(buf);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        ownerNetworkId = buf.readVarInt();
        elementIndex = buf.readVarInt();
        spellIndex = buf.readByte();
        shapeId = buf.readByte();
        radius = buf.readFloat();
        lifetime = buf.readVarInt();
        readExtraSpawnData(buf);
    }

    protected void writeExtraSpawnData(FriendlyByteBuf buf) {
    }

    protected void readExtraSpawnData(FriendlyByteBuf buf) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(visualRadius());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        double max = 192.0D + visualRadius();
        return distanceSqr < max * max;
    }
}
