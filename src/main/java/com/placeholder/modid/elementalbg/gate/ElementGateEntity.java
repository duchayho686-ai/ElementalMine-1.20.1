package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 0.25.0: an element gate, a standing round portal of one element (ring and swirl in the element's colours, its icon
 * in the middle, a faint beam to the sky and the particles of its nature). Walk into it to be taken to the element's
 * realm for a duel with yourself ({@link GateDuel}). Closes after its lifetime, or when someone wins its duel. A player
 * who lost its duel can not enter it again (at most 16 names kept).
 */
public class ElementGateEntity extends Entity {
    public static final float RADIUS = 2.0F;
    public static final double CENTER_Y = 2.4D;
    private static final EntityDataAccessor<String> ELEMENT = SynchedEntityData.defineId(ElementGateEntity.class,
            EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(ElementGateEntity.class,
            EntityDataSerializers.INT);

    private int age;
    private final List<UUID> lost = new ArrayList<>();

    public ElementGateEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ELEMENT, "fire");
        entityData.define(LIFE, 12000);
    }

    public void setup(Element element, int lifeTicks, float yaw) {
        entityData.set(ELEMENT, element.getId());
        entityData.set(LIFE, Math.max(200, lifeTicks));
        setYRot(yaw);
        yRotO = yaw;
    }

    public Element getElement() {
        Element e = ElementRegistry.get(entityData.get(ELEMENT));
        return e != null ? e : ElementRegistry.get("fire");
    }

    public int getLife() {
        return entityData.get(LIFE);
    }

    public int getAge() {
        return age;
    }

    public Vec3 center() {
        return position().add(0.0D, CENTER_Y, 0.0D);
    }

    /** Unit vector across the ring (the ring faces along yaw). */
    public Vec3 across() {
        float a = getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(Mth.cos(a), 0.0D, Mth.sin(a));
    }

    public boolean hasLost(UUID id) {
        return lost.contains(id);
    }

    public void markLost(UUID id) {
        if (!lost.contains(id)) {
            if (lost.size() >= 16) {
                lost.remove(0);
            }
            lost.add(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (level().isClientSide) {
            clientTick();
            return;
        }
        if (age >= getLife()) {
            collapse();
            return;
        }
        if (age % 4 == 0 && age > 30) {
            Vec3 c = center();
            for (ServerPlayer p : level().getEntitiesOfClass(ServerPlayer.class, new AABB(c, c).inflate(RADIUS + 0.5D))) {
                if (p.isAlive() && !p.isSpectator() && p.position().add(0.0D, 0.9D, 0.0D).distanceToSqr(c) < 2.1D * 2.1D) {
                    GateDuel.enter(p, this);
                    break;
                }
            }
        }
        if (age % 80 == 0) {
            level().playSound(null, blockPosition(), SoundEvents.PORTAL_AMBIENT, SoundSource.AMBIENT, 0.5F, 1.3F);
        }
    }

    /** Server: the gate folds in on itself and vanishes. */
    public void collapse() {
        if (level() instanceof ServerLevel sl) {
            Vec3 c = center();
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 60, 0.8D, 1.2D, 0.8D, 0.25D);
            sl.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 1.0F, 1.4F);
        }
        discard();
    }

    private void clientTick() {
        Element e = getElement();
        ElementNature nature = ElementNature.of(e.getId());
        Vec3 c = center();
        Vec3 side = across();
        var r = random;
        double t = age * 0.12D;
        float open = Math.min(1.0F, age / 30.0F);
        Vector3f c1 = new Vector3f(e.primaryRed(), e.primaryGreen(), e.primaryBlue());
        Vector3f c2 = new Vector3f(e.secondaryRed(), e.secondaryGreen(), e.secondaryBlue());
        // ring sparks
        for (int i = 0; i < 2; i++) {
            double a = t * 1.7D + i * Math.PI + r.nextDouble() * 0.4D;
            double rr = RADIUS * open;
            Vec3 at = c.add(side.scale(Math.cos(a) * rr)).add(0.0D, Math.sin(a) * rr, 0.0D);
            level().addParticle(new DustParticleOptions(i == 0 ? c1 : c2, 1.3F), at.x, at.y, at.z, 0.0D, 0.0D, 0.0D);
        }
        // nature particles drawn into the swirl
        if (age % 2 == 0) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rr = RADIUS * (0.4D + r.nextDouble() * 0.7D) * open;
            Vec3 at = c.add(side.scale(Math.cos(a) * rr)).add(0.0D, Math.sin(a) * rr, 0.0D);
            Vec3 v = c.subtract(at).scale(0.04D);
            level().addParticle(GateStyle.particle(nature, r), at.x, at.y, at.z, v.x, v.y, v.z);
        }
        // a few motes up the beam, so the gate can be found from afar
        if (age % 6 == 0) {
            level().addParticle(ParticleTypes.END_ROD, c.x + (r.nextDouble() - 0.5D) * 0.3D, c.y + RADIUS + r.nextDouble() * 6.0D,
                    c.z + (r.nextDouble() - 0.5D) * 0.3D, 0.0D, 0.08D, 0.0D);
        }
        if (age == 1) {
            for (int i = 0; i < 30; i++) {
                level().addParticle(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, (r.nextDouble() - 0.5D) * 0.6D,
                        (r.nextDouble() - 0.5D) * 0.6D, (r.nextDouble() - 0.5D) * 0.6D);
            }
        }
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
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160.0D * 160.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (ElementRegistry.get(tag.getString("Element")) != null) {
            entityData.set(ELEMENT, tag.getString("Element"));
        }
        entityData.set(LIFE, Math.max(200, tag.getInt("Life")));
        age = tag.getInt("Age");
        lost.clear();
        for (Tag t : tag.getList("Lost", Tag.TAG_INT_ARRAY)) {
            lost.add(NbtUtils.loadUUID(t));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Element", entityData.get(ELEMENT));
        tag.putInt("Life", getLife());
        tag.putInt("Age", age);
        ListTag list = new ListTag();
        for (UUID id : lost) {
            list.add(NbtUtils.createUUID(id));
        }
        tag.put("Lost", list);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
