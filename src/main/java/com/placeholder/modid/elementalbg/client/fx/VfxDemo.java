package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.entity.AbstractSpellEntity;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellCaster;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Developer tool, OFF unless the JVM is started with {@code -Delementalbg.vfxdemo=<elements>}
 * ({@code all} or a comma list such as {@code fire,water}). It opens the singleplayer world
 * {@code -Delementalbg.vfxdemo.world} (default {@code ebgdemo}, must exist), then for every spell of
 * the listed elements: resets the arena, casts the spell from the player (no cost, normal wind-up)
 * at a dummy target and saves screenshots of the three stages (charge, release, hit) into
 * {@code screenshots/ebg_<element>_<n>_<stage>.png}. Quits the game when done unless
 * {@code -Delementalbg.vfxdemo.quit=false}. {@code -Delementalbg.vfxdemo.night=true} films at night.
 * <p>
 * Nothing here runs for normal players: {@link #init()} returns immediately without the property.
 */
@OnlyIn(Dist.CLIENT)
public final class VfxDemo {
    private static final String TARGET_TAG = "ebg_demo_target";
    private static final double TARGET_DISTANCE = 9.0D;
    private static final float CAST_PITCH = 10.0F;
    private static final int SETTLE_TICKS = 80;

    private static String worldName = "ebgdemo";
    private static boolean quit = true;
    private static boolean night;
    /** {@code -Delementalbg.vfxdemo.dense=true}: ultimates are filmed every 2 ticks after release. */
    private static boolean dense;
    /** {@code -Delementalbg.vfxdemo.side=true}: camera looks across the flight path instead of along it. */
    private static boolean side;
    /** True while the demo runs (enables a little render logging for beasts). */
    static boolean active;
    private static final List<Spell> SPELLS = new ArrayList<>();

    private static int state;
    private static int spellIndex;
    private static long clock;
    private static long castTick;
    private static int[] shotOffsets = new int[0];
    private static String[] shotNames = new String[0];
    private static int nextShot;
    private static int baseY;
    @Nullable
    private static ArmorStand camera;
    @Nullable
    private static UUID targetId;

    private VfxDemo() {
    }

    public static void init() {
        String list = System.getProperty("elementalbg.vfxdemo");
        if (list == null || list.isBlank()) {
            return;
        }
        worldName = System.getProperty("elementalbg.vfxdemo.world", worldName);
        quit = !"false".equalsIgnoreCase(System.getProperty("elementalbg.vfxdemo.quit", "true"));
        night = "true".equalsIgnoreCase(System.getProperty("elementalbg.vfxdemo.night", "false"));
        dense = "true".equalsIgnoreCase(System.getProperty("elementalbg.vfxdemo.dense", "false"));
        side = "true".equalsIgnoreCase(System.getProperty("elementalbg.vfxdemo.side", "false"));
        VfxManager.hideBeastPaint = "true".equalsIgnoreCase(System.getProperty("elementalbg.vfxdemo.nopaint", "false"));
        active = true;
        String wanted = "," + list.toLowerCase(Locale.ROOT).replace(" ", "") + ",";
        boolean all = wanted.contains(",all,");
        String onlyList = System.getProperty("elementalbg.vfxdemo.only", "").replace(" ", "");
        String only = onlyList.isEmpty() ? "" : "," + onlyList + ",";
        for (Element element : ElementRegistry.all()) {
            if (all || wanted.contains("," + element.getId() + ",")) {
                for (int i = 0; i < 6; i++) {
                    if (!only.isEmpty() && !only.contains("," + (i + 1) + ",")) {
                        continue;
                    }
                    Spell spell = SpellRegistry.get(element, i);
                    if (spell != null) {
                        SPELLS.add(spell);
                    }
                }
            }
        }
        ElementalBG.LOGGER.info("[EBG VFX demo] enabled: {} spells, world '{}'", SPELLS.size(), worldName);
        MinecraftForge.EVENT_BUS.addListener(VfxDemo::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(VfxDemo::onRenderTick);
    }

    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        switch (state) {
            case 0 -> {
                if (mc.screen instanceof TitleScreen && mc.level == null) {
                    if (!mc.getLevelSource().levelExists(worldName)) {
                        // dev only: create a creative superflat world for the demo
                        ElementalBG.LOGGER.info("[EBG VFX demo] creating superflat world '{}'", worldName);
                        mc.options.pauseOnLostFocus = false;
                        net.minecraft.world.level.LevelSettings settings = new net.minecraft.world.level.LevelSettings(worldName,
                                GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new GameRules(),
                                net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
                        mc.createWorldOpenFlows().createFreshLevel(worldName, settings,
                                new net.minecraft.world.level.levelgen.WorldOptions(worldName.startsWith("ebgnormal") ? worldName.hashCode() : 1234L, worldName.startsWith("ebgnormal"), false),
                                access -> access.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                                        .getHolderOrThrow(worldName.startsWith("ebgnormal")
                                                ? net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL
                                                : net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value()
                                        .createWorldDimensions());
                        state = 1;
                        clock = 0;
                        return;
                    }
                    ElementalBG.LOGGER.info("[EBG VFX demo] opening world '{}'", worldName);
                    mc.options.pauseOnLostFocus = false;
                    mc.createWorldOpenFlows().loadLevel(mc.screen, worldName);
                    state = 1;
                    clock = 0;
                }
            }
            case 1 -> {
                if (mc.level != null && mc.player != null && mc.screen == null) {
                    if (++clock >= SETTLE_TICKS) {
                        setupArena(mc);
                        state = 2;
                        clock = 0;
                    }
                }
            }
            case 2 -> {
                clock++;
                if (clock == 20) {
                    placeCamera(mc);
                    state = 3;
                    spellIndex = 0;
                    clock = 0;
                    startSpell(mc);
                }
            }
            case 3 -> {
                clock++;
                if (mc.getCameraEntity() != camera && camera != null) {
                    mc.setCameraEntity(camera);
                }
                if (nextShot >= shotOffsets.length && clock >= castTick + shotOffsets[shotOffsets.length - 1] + 12) {
                    spellIndex++;
                    if (spellIndex >= SPELLS.size()) {
                        ElementalBG.LOGGER.info("[EBG VFX demo] done, {} spells filmed", SPELLS.size());
                        state = 4;
                        clock = 0;
                    } else {
                        startSpell(mc);
                    }
                }
            }
            case 4 -> {
                if (++clock == 40 && quit) {
                    mc.stop();
                } else if (clock == 40 && mc.player != null) {
                    // interactive session after the demo: hand the camera back to the player
                    mc.setCameraEntity(mc.player);
                }
            }
            default -> {
            }
        }
    }

    /** Screenshots are taken right after a frame finished, so they show the newest frame. */
    private static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || state != 3 || nextShot >= shotOffsets.length) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (clock < castTick + shotOffsets[nextShot]) {
            return;
        }
        Spell spell = SPELLS.get(spellIndex);
        String name = String.format(Locale.ROOT, "ebg_%s_%d_%s.png", spell.getElement().getId(), spell.getIndex() + 1,
                shotNames[nextShot]);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> {
        });
        nextShot++;
    }

    // ------------------------------------------------------------------ arena

    @Nullable
    private static ServerPlayer serverPlayer(Minecraft mc, IntegratedServer server) {
        return mc.player == null ? null : server.getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static void setupArena(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            state = 99;
            return;
        }
        mc.options.hideGui = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        server.execute(() -> {
            ServerPlayer player = serverPlayer(mc, server);
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            GameRules rules = level.getGameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            level.setDayTime(night ? 18000L : 6000L);
            level.setWeatherParameters(12000, 0, false, false);
            player.setGameMode(GameType.CREATIVE);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            player.teleportTo(level, 0.5D, y, 0.5D, 0.0F, CAST_PITCH);
            ElementalProgressionCapability.get(player).ifPresent(data -> {
                for (Spell spell : SPELLS) {
                    data.unlockElement(spell.getElement().getId());
                    data.unlockSpell(spell.getElement().getId(), spell.getIndex());
                }
            });
        });
    }

    private static void placeCamera(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        baseY = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        // side view: caster on the right, target and impact area in the middle
        double cx = -8.5D;
        double cy = baseY + 4.2D;
        double cz = -0.5D;
        double tx = 0.5D;
        double ty = baseY + 1.2D;
        double tz = 5.0D;
        if (side) {
            // broadside view of the flight path beyond the target (for checking beast models)
            cx = -15.0D;
            cy = baseY + 3.5D;
            cz = 13.0D;
            ty = baseY + 2.4D;
            tz = 13.0D;
        }
        double lx = tx - cx;
        double ly = ty - cy;
        double lz = tz - cz;
        double horizontal = Math.sqrt(lx * lx + lz * lz);
        float yaw = (float) Math.toDegrees(Math.atan2(-lx, lz));
        float pitch = (float) -Math.toDegrees(Math.atan2(ly, horizontal));
        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.moveTo(cx, cy, cz, yaw, pitch);
        stand.setYHeadRot(yaw);
        stand.yHeadRotO = yaw;
        stand.yRotO = yaw;
        stand.xRotO = pitch;
        stand.xo = cx;
        stand.yo = cy;
        stand.zo = cz;
        camera = stand;
        mc.setCameraEntity(stand);
    }

    private static void aim(net.minecraft.world.entity.Entity stand, double cx, double cy, double cz, double tx, double ty,
                            double tz) {
        double lx = tx - cx;
        double ly = ty - cy;
        double lz = tz - cz;
        double horizontal = Math.sqrt(lx * lx + lz * lz);
        float yaw = (float) Math.toDegrees(Math.atan2(-lx, lz));
        float pitch = (float) -Math.toDegrees(Math.atan2(ly, horizontal));
        stand.moveTo(cx, cy, cz, yaw, pitch);
        stand.setYHeadRot(yaw);
        stand.yRotO = yaw;
        stand.xRotO = pitch;
        stand.xo = cx;
        stand.yo = cy;
        stand.zo = cz;
        if (stand instanceof net.minecraft.world.entity.LivingEntity living) {
            living.yHeadRotO = yaw;
        }
    }

    private static void startSpell(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            state = 99;
            return;
        }
        Spell spell = SPELLS.get(spellIndex);
        int windup = SpellCaster.windupTicks(spell);
        boolean ultimate = spell.getArchetype().requiresCharge();
        int charge = Math.max(1, Math.round(windup * 0.6F));
        if (ultimate && dense) {
            shotOffsets = new int[]{charge, windup + 1, windup + 3, windup + 5, windup + 7, windup + 9, windup + 12,
                    windup + 16};
            shotNames = new String[]{"1charge", "2t01", "2t03", "2t05", "2t07", "2t09", "2t12", "2t16"};
        } else if (ultimate) {
            shotOffsets = new int[]{charge, windup + 2, windup + 10, windup + 24, windup + 45};
            shotNames = new String[]{"1charge", "2release", "3body", "4hit", "5late"};
        } else {
            shotOffsets = new int[]{charge, windup + 2, windup + 6, windup + 11, windup + 18};
            shotNames = new String[]{"1charge", "2release", "3body", "4hit", "5late"};
        }
        nextShot = 0;
        castTick = clock + 1;
        if (camera != null && !side) {
            // ultimates are much bigger since 0.9.0: film them from further away
            if (ultimate) {
                aim(camera, -24.0D, baseY + 13.0D, -12.0D, 0.5D, baseY + 3.0D, 9.0D);
            } else {
                aim(camera, -8.5D, baseY + 4.2D, -0.5D, 0.5D, baseY + 1.2D, 5.0D);
            }
        }
        ElementalBG.LOGGER.info("[EBG VFX demo] {} / {}: {}", spellIndex + 1, SPELLS.size(), spell.getId());
        server.execute(() -> {
            ServerPlayer player = serverPlayer(mc, server);
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            AABB arena = new AABB(-40, y - 20, -40, 40, y + 40, 40);
            for (AbstractSpellEntity old : level.getEntitiesOfClass(AbstractSpellEntity.class, arena)) {
                old.discard();
            }
            player.setDeltaMovement(0.0D, 0.0D, 0.0D);
            player.teleportTo(level, 0.5D, y, 0.5D, 0.0F, CAST_PITCH);
            player.setYHeadRot(0.0F);
            player.heal(player.getMaxHealth());
            player.clearFire();
            player.removeAllEffects();
            Husk target = targetId == null ? null : (level.getEntity(targetId) instanceof Husk h ? h : null);
            if (target == null || !target.isAlive()) {
                target = EntityType.HUSK.create(level);
                if (target == null) {
                    return;
                }
                target.setNoAi(true);
                target.setSilent(true);
                target.setPersistenceRequired();
                target.addTag(TARGET_TAG);
                AttributeInstance health = target.getAttribute(Attributes.MAX_HEALTH);
                if (health != null) {
                    health.setBaseValue(1024.0D);
                }
                target.moveTo(0.5D, y, 0.5D + TARGET_DISTANCE, 180.0F, 0.0F);
                level.addFreshEntity(target);
                targetId = target.getUUID();
            }
            target.setHealth(target.getMaxHealth());
            target.clearFire();
            target.removeAllEffects();
            target.setDeltaMovement(0.0D, 0.0D, 0.0D);
            target.teleportTo(0.5D, y, 0.5D + TARGET_DISTANCE);
            ElementalProgressionCapability.get(player).ifPresent(data -> SpellCaster.castFree(player, data, spell));
        });
    }

    /** For logs / debugging. */
    static String describe() {
        return "state=" + state + " spell=" + spellIndex + " shots=" + Arrays.toString(shotOffsets);
    }
}
