package com.placeholder.modid.elementalbg.gate;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.25.0: waves of element gates. Every {@code gateIntervalMinutes} a wave opens 2-3 gates around each player in the
 * Overworld (20-40 blocks away, on open ground), each open for {@code gateLifeMinutes}. {@code gateWarningMinutes}
 * before a wave every Overworld player gets an anonymous warning that does not tell which elements are coming. The
 * next wave tick is SavedData of the Overworld; checked once a second.
 */
public final class GateScheduler {

    private GateScheduler() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !ElementalBGConfig.GATES_ENABLED.get()) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        long now = overworld.getGameTime();
        if (now % 20 != 3) {
            return;
        }
        Data data = data(overworld);
        long interval = ElementalBGConfig.GATE_INTERVAL_MINUTES.get() * 1200L;
        if (data.next <= 0 || data.next - now > interval * 2) {
            data.next = now + interval;
            data.warned = false;
            data.setDirty();
            return;
        }
        long warn = ElementalBGConfig.GATE_WARNING_MINUTES.get() * 1200L;
        if (!data.warned && warn > 0 && now >= data.next - warn) {
            warn(server);
            data.warned = true;
            data.setDirty();
        }
        if (now >= data.next) {
            wave(server);
            data.next = now + interval;
            data.warned = false;
            data.setDirty();
        }
    }

    /** The anonymous warning: something is coming, not what. */
    public static void warn(MinecraftServer server) {
        int minutes = ElementalBGConfig.GATE_WARNING_MINUTES.get();
        for (ServerPlayer p : server.overworld().players()) {
            p.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.warning", Math.max(1, minutes))
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            p.playNotifySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.AMBIENT, 0.7F, 0.6F);
        }
    }

    /** Opens a wave of gates around every Overworld player. Returns how many gates opened. */
    public static int wave(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int total = 0;
        int life = ElementalBGConfig.GATE_LIFE_MINUTES.get() * 1200;
        int min = ElementalBGConfig.GATES_MIN.get();
        int max = Math.max(min, ElementalBGConfig.GATES_MAX.get());
        for (ServerPlayer p : new ArrayList<>(level.players())) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            int near = level.getEntitiesOfClass(ElementGateEntity.class, p.getBoundingBox().inflate(64.0D)).size();
            int want = min + p.getRandom().nextInt(max - min + 1) - near;
            List<ElementGateEntity> opened = new ArrayList<>();
            for (int i = 0; i < want; i++) {
                ElementGateEntity g = openNear(level, p, pickElement(p), life, opened);
                if (g != null) {
                    opened.add(g);
                }
            }
            if (!opened.isEmpty()) {
                total += opened.size();
                MutableComponent where = Component.empty();
                for (int i = 0; i < opened.size(); i++) {
                    ElementGateEntity g = opened.get(i);
                    if (i > 0) {
                        where.append(", ");
                    }
                    where.append(Component.translatable("message." + ElementalBG.MODID + ".gate.where",
                            Component.translatable("direction." + ElementalBG.MODID + "." + compass(p, g)),
                            (int) Math.round(Math.sqrt(p.distanceToSqr(g)))));
                }
                p.sendSystemMessage(Component.translatable("message." + ElementalBG.MODID + ".gate.opened", opened.size(), where,
                        ElementalBGConfig.GATE_LIFE_MINUTES.get()).withStyle(ChatFormatting.LIGHT_PURPLE));
                p.playNotifySound(SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 0.35F, 1.4F);
            }
        }
        return total;
    }

    /** Opens one gate of this element in front of / around a player; {@code ahead} puts it 8 blocks ahead (command). */
    @Nullable
    public static ElementGateEntity openNear(ServerLevel level, ServerPlayer p, Element element, int life,
                                             List<ElementGateEntity> avoid) {
        RandomSource r = p.getRandom();
        for (int tries = 0; tries < 12; tries++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double d = 20.0D + r.nextDouble() * 20.0D;
            ElementGateEntity g = openAt(level, p, element, life, p.getX() + Math.cos(a) * d, p.getZ() + Math.sin(a) * d, avoid);
            if (g != null) {
                return g;
            }
        }
        return null;
    }

    @Nullable
    public static ElementGateEntity openAt(ServerLevel level, ServerPlayer p, Element element, int life, double x, double z,
                                           List<ElementGateEntity> avoid) {
        BlockPos col = BlockPos.containing(x, 0, z);
        if (!level.hasChunkAt(col)) {
            return null;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col.getX(), col.getZ());
        BlockPos below = new BlockPos(col.getX(), y - 1, col.getZ());
        if (!level.getFluidState(below).isEmpty() || y <= level.getMinBuildHeight() + 1 || Math.abs(y - p.getY()) > 24) {
            return null;
        }
        for (ElementGateEntity o : avoid) {
            if (o.distanceToSqr(x, y, z) < 10.0D * 10.0D) {
                return null;
            }
        }
        if (!level.getEntitiesOfClass(ElementGateEntity.class, new AABB(col).inflate(8.0D, 16.0D, 8.0D)).isEmpty()) {
            return null;
        }
        ElementGateEntity g = ElementalBGRegistries.ELEMENT_GATE.get().create(level);
        if (g == null) {
            return null;
        }
        double face = Math.atan2(p.getZ() - (col.getZ() + 0.5D), p.getX() - (col.getX() + 0.5D)) * Mth.RAD_TO_DEG + 90.0D;
        g.moveTo(col.getX() + 0.5D, y + 0.1D, col.getZ() + 0.5D, (float) face, 0.0F);
        g.setup(element, life, (float) face);
        level.addFreshEntity(g);
        return g;
    }

    /** Element of a new gate: elements the player does not own first, rarer ones less often. */
    public static Element pickElement(ServerPlayer p) {
        ElementalProgression data = ElementalProgressionCapability.get(p).orElse(null);
        List<Element> pool = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int sum = 0;
        for (Element e : ElementRegistry.all()) {
            if (data != null && data.hasElement(e.getId())) {
                continue;
            }
            int w = switch (e.getTier()) {
                case STARTER, BASIC -> 50;
                case COMMON_FUSION -> 30;
                case RARE -> 15;
                case SUPERIOR -> 6;
            };
            pool.add(e);
            weights.add(w);
            sum += w;
        }
        if (pool.isEmpty()) {
            List<Element> all = new ArrayList<>(ElementRegistry.all());
            return all.get(p.getRandom().nextInt(all.size()));
        }
        int roll = p.getRandom().nextInt(sum);
        for (int i = 0; i < pool.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
                return pool.get(i);
            }
        }
        return pool.get(0);
    }

    /** 8-point compass key (n, ne, e, ...) from the player to the gate. */
    static String compass(ServerPlayer p, ElementGateEntity g) {
        double ang = Math.toDegrees(Math.atan2(g.getX() - p.getX(), -(g.getZ() - p.getZ())));
        int i = Math.floorMod((int) Math.round(ang / 45.0D), 8);
        return new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"}[i];
    }

    /** Ticks until the next wave (for /elm gate). */
    public static long ticksToNext(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return data(overworld).next - overworld.getGameTime();
    }

    private static Data data(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(Data::load, Data::new, ElementalBG.MODID + "_gates");
    }

    static final class Data extends SavedData {
        long next;
        boolean warned;

        static Data load(CompoundTag tag) {
            Data d = new Data();
            d.next = tag.getLong("Next");
            d.warned = tag.getBoolean("Warned");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLong("Next", next);
            tag.putBoolean("Warned", warned);
            return tag;
        }
    }
}
