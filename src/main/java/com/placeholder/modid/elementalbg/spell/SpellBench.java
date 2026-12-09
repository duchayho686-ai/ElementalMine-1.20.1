package com.placeholder.modid.elementalbg.spell;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.entity.AbstractSpellEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 0.16.0: balance bench (admin tool, {@code /elm bench [filter]}). Every selected spell is cast for free at a
 * dummy (a pillager with no AI, neutral essence, 1000 health, no knockback) 8 blocks in front of the player, with four more dummies
 * 2.5 blocks around it. After the spell has played out the damage taken by the main dummy and by all five is
 * written to {@code elm_bench.csv} in the game folder. Terrain changes are switched off while it runs. One bench
 * at a time, server thread only; it never runs unless an admin starts it.
 */
public final class SpellBench {
    private static final float HP = 1000.0F;
    private static final double DIST = 8.0D;

    private static List<Spell> queue;
    private static int index;
    private static int phase;
    private static int timer;
    private static int window;
    private static ServerPlayer player;
    private static Vec3 origin;
    private static final List<Mob> targets = new ArrayList<>();
    private static PrintWriter out;
    private static boolean terrainWas;
    private static boolean registered;

    private SpellBench() {
    }

    public static boolean running() {
        return queue != null;
    }

    /** @return number of spells queued, or -1 when a bench is already running */
    public static int start(ServerPlayer p, String filter) throws IOException {
        if (queue != null) {
            return -1;
        }
        List<Spell> list = new ArrayList<>();
        String f = filter == null ? "all" : filter.toLowerCase(Locale.ROOT);
        for (Spell s : SpellRegistry.all()) {
            String key = s.getElement().getId() + ":" + s.getIndex();
            boolean hit = false;
            for (String part : f.trim().split("[, ]+")) {
                hit |= part.equals("all") || part.equals(s.getElement().getId()) || part.equals(key);
            }
            if (hit) {
                list.add(s);
            }
        }
        list.sort(Comparator.comparing((Spell s) -> s.getElement().getTier().ordinal())
                .thenComparing(s -> s.getElement().getId()).thenComparingInt(Spell::getIndex));
        if (list.isEmpty()) {
            return 0;
        }
        Path file = p.server.getServerDirectory().toPath().resolve("elm_bench.csv");
        out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8));
        out.println("element,tier,index,id,archetype,shape,mana,cooldown,charge,duration,damage_stat,main,total,window");
        queue = list;
        index = 0;
        phase = 0;
        timer = 0;
        player = p;
        origin = new Vec3(Math.floor(p.getX()) + 0.5D, Math.floor(p.getY()), Math.floor(p.getZ()) + 0.5D);
        terrainWas = ElementalBGConfig.TERRAIN_EFFECTS.get();
        ElementalBGConfig.TERRAIN_EFFECTS.set(false);
        if (!registered) {
            registered = true;
            MinecraftForge.EVENT_BUS.addListener(SpellBench::onServerTick);
        }
        return list.size();
    }

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || queue == null) {
            return;
        }
        if (player == null || player.isRemoved() || player.hasDisconnected()) {
            finish("player left");
            return;
        }
        try {
            step();
        } catch (RuntimeException ex) {
            ElementalBG.LOGGER.error("ElementalMine bench failed at {}", index, ex);
            finish("error: " + ex);
        }
    }

    private static void step() {
        ServerLevel level = player.serverLevel();
        Spell spell = queue.get(index);
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            finish("no data");
            return;
        }
        switch (phase) {
            case 0 -> {
                clearArea(level);
                player.teleportTo(level, origin.x, origin.y, origin.z, 0.0F, 0.0F);
                player.setHealth(player.getMaxHealth());
                player.removeAllEffects();
                data.endChannel();
                data.clearCharge();
                data.clearCooldowns();
                data.refill();
                Summons.clear(player);
                Aftermath.clear(player.getUUID());
                Vec3 c = origin.add(0.0D, 0.0D, DIST);
                spawn(level, c);
                spawn(level, c.add(2.5D, 0.0D, 0.0D));
                spawn(level, c.add(-2.5D, 0.0D, 0.0D));
                spawn(level, c.add(0.0D, 0.0D, 2.5D));
                spawn(level, c.add(0.0D, 0.0D, -2.5D));
                timer = 0;
                phase = 1;
            }
            case 1 -> {
                if (++timer < 5) {
                    return;
                }
                aim();
                SpellCaster.castFree(player, data, spell);
                window = Math.max(100, Math.min(420, spell.getDurationTicks() + spell.getChargeTicks() + 70));
                timer = 0;
                phase = 2;
            }
            case 2 -> {
                aim();
                if (++timer < window) {
                    return;
                }
                float main = targets.isEmpty() ? 0.0F : lost(targets.get(0));
                float total = 0.0F;
                for (Mob m : targets) {
                    total += lost(m);
                }
                out.printf(Locale.ROOT, "%s,%s,%d,%s,%s,%s,%.1f,%d,%d,%d,%.2f,%.2f,%.2f,%d%n",
                        spell.getElement().getId(), spell.getElement().getTier().name(), spell.getIndex(), spell.getId(),
                        spell.getArchetype().name(), spell.getShape().name(), spell.getManaCost(), spell.getCooldownTicks(),
                        spell.getChargeTicks(), spell.getDurationTicks(), spell.getDamage(), main, total, window);
                out.flush();
                index++;
                phase = 0;
                if (index >= queue.size()) {
                    finish("done");
                } else if (index % 10 == 0) {
                    player.sendSystemMessage(Component.literal("[bench] " + index + "/" + queue.size()));
                }
            }
            default -> phase = 0;
        }
    }

    /** Looks at the main dummy's chest (the player is kept on the spot, dashes included). */
    private static void aim() {
        if (player.position().distanceToSqr(origin) > 0.25D && phase == 2 && timer > 40) {
            player.teleportTo(player.serverLevel(), origin.x, origin.y, origin.z, 0.0F, 0.0F);
        }
        Vec3 eye = player.getEyePosition();
        Vec3 t = origin.add(0.0D, 1.0D, DIST);
        Vec3 d = t.subtract(eye);
        float yaw = (float) (Math.toDegrees(Math.atan2(-d.x, d.z)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(yaw);
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    private static float lost(Mob m) {
        float start = m.getPersistentData().getFloat("elm_bench_hp");
        return m.isAlive() ? Math.max(0.0F, start - m.getHealth()) : start;
    }

    private static void spawn(ServerLevel level, Vec3 pos) {
        Mob m = EntityType.PILLAGER.create(level);
        if (m == null) {
            return;
        }
        m.setNoAi(true);
        m.setSilent(true);
        m.setPersistenceRequired();
        m.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        var hp = m.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(HP);
        }
        var kb = m.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.setBaseValue(1.0D);
        }
        m.setHealth(HP);
        m.getPersistentData().putFloat("elm_bench_hp", m.getHealth());
        level.addFreshEntity(m);
        targets.add(m);
    }

    private static void clearArea(ServerLevel level) {
        for (Mob m : targets) {
            m.discard();
        }
        targets.clear();
        AABB box = new AABB(origin, origin).inflate(96.0D);
        for (AbstractSpellEntity e : level.getEntitiesOfClass(AbstractSpellEntity.class, box)) {
            e.discard();
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, box)) {
            m.discard();
        }
    }

    private static void finish(String why) {
        if (player != null && !player.isRemoved()) {
            clearArea(player.serverLevel());
            player.sendSystemMessage(Component.literal("[bench] " + why + " (" + index + " spells)"));
        }
        ElementalBG.LOGGER.info("[EBG bench] {} ({} spells)", why, index);
        if (out != null) {
            out.close();
            out = null;
        }
        ElementalBGConfig.TERRAIN_EFFECTS.set(terrainWas);
        queue = null;
        player = null;
        targets.clear();
    }
}
