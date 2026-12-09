package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.ElementalBG;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderPlayerEvent;

/**
 * Casting body language for player models, driven by the same VFX packets.
 * <p>
 * 0.7.0: full-body keyframe animations through <b>PlayerAnimator</b> (KosmX), loaded from
 * {@code assets/elementalbg/player_animation/*.json}:
 * <ul>
 *     <li>{@code ebg_charge}: hands drawn forward and apart while a spell gathers,</li>
 *     <li>{@code ebg_release}: lunge and thrust on release,</li>
 *     <li>{@code ebg_ult_charge}: arms raised overhead, looping, while an ultimate charges,</li>
 *     <li>{@code ebg_ult_release}: overhead slam into a deep lean,</li>
 *     <li>{@code ebg_dash}: forward lean with arms swept back for dashes.</li>
 * </ul>
 * Every player gets one animation layer ({@link #LAYER}) created by the library's factory; switches fade over a
 * couple of ticks. If an animation cannot be found (resource pack override, failed mixin), the old vanilla arm
 * poses are used instead, applied in {@link RenderPlayerEvent.Pre}.
 * <p>
 * Transient visual state keyed by entity id in fixed arrays (no player data), cleared on logout.
 */
@OnlyIn(Dist.CLIENT)
public final class CasterPoses {
    static final int AIM = 1;
    static final int OVERHEAD = 2;
    static final int THRUST = 3;
    static final int SLAM = 4;
    static final int DASH = 5;
    // 0.15.0: one release animation per kind of spell, and held-movement poses that loop until the hold ends
    static final int THROW = 6;
    static final int BEAM = 7;
    static final int GROUND = 8;
    static final int SKY = 9;
    static final int GUARD = 10;
    static final int FLY = 11;
    static final int SURF = 12;
    static final int LEAP = 13;
    static final int RIDE = 14;
    private static final int SLOTS = 32;

    static final ResourceLocation LAYER = new ResourceLocation(ElementalBG.MODID, "cast");
    private static final ResourceLocation[] ANIMS = {
            null,
            new ResourceLocation(ElementalBG.MODID, "ebg_charge"),
            new ResourceLocation(ElementalBG.MODID, "ebg_ult_charge"),
            new ResourceLocation(ElementalBG.MODID, "ebg_release"),
            new ResourceLocation(ElementalBG.MODID, "ebg_ult_release"),
            new ResourceLocation(ElementalBG.MODID, "ebg_dash"),
            new ResourceLocation(ElementalBG.MODID, "ebg_throw"),
            new ResourceLocation(ElementalBG.MODID, "ebg_beam"),
            new ResourceLocation(ElementalBG.MODID, "ebg_ground"),
            new ResourceLocation(ElementalBG.MODID, "ebg_sky"),
            new ResourceLocation(ElementalBG.MODID, "ebg_guard"),
            new ResourceLocation(ElementalBG.MODID, "ebg_fly"),
            new ResourceLocation(ElementalBG.MODID, "ebg_surf"),
            new ResourceLocation(ElementalBG.MODID, "ebg_leap"),
            new ResourceLocation(ElementalBG.MODID, "ebg_ride")
    };

    static boolean held(int pose) {
        return pose >= FLY;
    }

    private static final int[] IDS = new int[SLOTS];
    private static final int[] POSES = new int[SLOTS];
    private static final int[] TICKS = new int[SLOTS];
    private static final boolean[] ANIMATED = new boolean[SLOTS];
    /** 0.15.0: whole-body lean / turn of held poses, eased per tick (prev for partial ticks). */
    private static final float[] BLEND = new float[SLOTS];
    private static final float[] BLEND_PREV = new float[SLOTS];
    private static final boolean[] ENDING = new boolean[SLOTS];
    private static int count;

    private CasterPoses() {
    }

    /** Registers the animation layer factory. Call once during client mod construction. */
    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1000, player -> new ModifierLayer<>());
    }

    static void set(int entityId, int pose, int ticks) {
        if (entityId < 0) {
            return;
        }
        int slot = -1;
        for (int i = 0; i < count; i++) {
            if (IDS[i] == entityId) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            if (count < SLOTS) {
                slot = count++;
            } else {
                slot = 0;
            }
        }
        boolean keepBlend = IDS[slot] == entityId && held(POSES[slot]) && held(pose);
        IDS[slot] = entityId;
        POSES[slot] = pose;
        TICKS[slot] = ticks;
        ENDING[slot] = false;
        if (!keepBlend) {
            BLEND[slot] = 0.0F;
            BLEND_PREV[slot] = 0.0F;
        }
        ANIMATED[slot] = play(entityId, pose);
    }

    static void tick() {
        for (int i = 0; i < count; i++) {
            BLEND_PREV[i] = BLEND[i];
            float target = held(POSES[i]) && !ENDING[i] ? 1.0F : 0.0F;
            BLEND[i] += Math.max(-0.25F, Math.min(0.25F, target - BLEND[i]));
        }
        for (int i = 0; i < count; ) {
            if (--TICKS[i] <= 0) {
                // a charge that never released (cancelled, out of mana): ease the arms back down
                if (ANIMATED[i] && (POSES[i] == AIM || POSES[i] == OVERHEAD || held(POSES[i]))) {
                    stop(IDS[i]);
                }
                count--;
                IDS[i] = IDS[count];
                POSES[i] = POSES[count];
                TICKS[i] = TICKS[count];
                ANIMATED[i] = ANIMATED[count];
                BLEND[i] = BLEND[count];
                BLEND_PREV[i] = BLEND_PREV[count];
                ENDING[i] = ENDING[count];
            } else {
                i++;
            }
        }
    }

    static void clear() {
        count = 0;
    }

    /** 0.15.0: the held movement of this caster ended: its looping pose eases out. */
    static void end(int entityId) {
        for (int i = 0; i < count; i++) {
            if (IDS[i] == entityId) {
                if (held(POSES[i]) && !ENDING[i]) {
                    if (ANIMATED[i]) {
                        stop(entityId);
                    }
                    ENDING[i] = true;
                    TICKS[i] = 5; // the body straightens up over these ticks
                }
                return;
            }
        }
    }

    // ------------------------------------------------------------------ PlayerAnimator

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> layer(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        Entity e = mc.level.getEntity(entityId);
        if (!(e instanceof AbstractClientPlayer player)) {
            return null;
        }
        try {
            IAnimation anim = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
            return anim instanceof ModifierLayer<?> ml ? (ModifierLayer<IAnimation>) ml : null;
        } catch (IllegalArgumentException ex) {
            return null; // library mixins not applied to this player object
        }
    }

    private static boolean play(int entityId, int pose) {
        if (pose <= 0 || pose >= ANIMS.length) {
            return false;
        }
        ModifierLayer<IAnimation> layer = layer(entityId);
        if (layer == null) {
            return false;
        }
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(ANIMS[pose]);
        if (anim == null) {
            return false;
        }
        int fade = pose == THRUST || pose == SLAM || pose == THROW ? 2 : held(pose) ? 4 : 3;
        KeyframeAnimationPlayer player = new KeyframeAnimationPlayer(anim);
        if (!held(pose)) {
            // casting shows in first person too: the arms of the animated model are drawn in the player's view
            player.setFirstPersonMode(dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode.THIRD_PERSON_MODEL);
            player.setFirstPersonConfiguration(
                    new dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration(true, true, true, true));
        }
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fade, Ease.INOUTSINE), player);
        return true;
    }

    private static void stop(int entityId) {
        ModifierLayer<IAnimation> layer = layer(entityId);
        if (layer != null && layer.getAnimation() != null) {
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(5, Ease.INOUTSINE), null);
        }
    }

    // ------------------------------------------------------------------ first-person body lock

    /**
     * First-person cast animations draw the animated model's arms (THIRD_PERSON_MODEL), and those arms hang off the
     * body. Vanilla lets the body yaw trail the view by up to 50 degrees and then swing to catch up, so while casting
     * the arms slid left and right across the screen instead of staying in front. While an animation plays on the
     * local player in first person, the body is snapped to the view for this frame. Visual only: the server keeps
     * its own body rotation, and the model itself is not rotated.
     */
    public static void onRenderTick(net.minecraftforge.event.TickEvent.RenderTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.player.LocalPlayer p = mc.player;
        if (p == null || mc.getCameraEntity() != p || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        ModifierLayer<IAnimation> layer = layer(p.getId());
        if (layer == null || !layer.isActive()) {
            return;
        }
        p.yBodyRotO = p.yHeadRotO;
        p.yBodyRot = p.yHeadRot;
    }

    // ------------------------------------------------------------------ vanilla fallback

    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (count == 0 || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        int pose = 0;
        int id = player.getId();
        for (int i = 0; i < count; i++) {
            if (IDS[i] == id) {
                pose = ANIMATED[i] ? 0 : POSES[i];
                break;
            }
        }
        if (pose == 0) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        switch (pose) {
            case AIM, THRUST, DASH, THROW, BEAM, GUARD -> {
                model.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
                model.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
            case OVERHEAD, SLAM, SKY, GROUND -> {
                model.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
                model.leftArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
            }
            default -> {
            }
        }
    }
}
