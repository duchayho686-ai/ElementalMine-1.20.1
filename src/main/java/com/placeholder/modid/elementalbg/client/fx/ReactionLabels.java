package com.placeholder.modid.elementalbg.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.placeholder.modid.elementalbg.spell.ElementReactions;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * 0.17.0: floating name of an element reaction above the target ("Hơi Nước!"), rising and fading over 1.5 s.
 * Fixed pool of {@link #MAX} labels; client only, no extra traffic (driven by the reaction FX packet).
 */
public final class ReactionLabels {
    private static final int MAX = 16;
    private static final int LIFE = 30;

    private static final int[] ENTITY = new int[MAX];
    private static final double[] X = new double[MAX];
    private static final double[] Y = new double[MAX];
    private static final double[] Z = new double[MAX];
    private static final long[] START = new long[MAX];
    private static final ElementReactions.Reaction[] REACTION = new ElementReactions.Reaction[MAX];
    private static int count;

    private ReactionLabels() {
    }

    static void add(int entityId, double x, double y, double z, ElementReactions.Reaction r) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int slot = count < MAX ? count++ : oldest();
        ENTITY[slot] = entityId;
        X[slot] = x;
        Y[slot] = y;
        Z[slot] = z;
        START[slot] = level.getGameTime();
        REACTION[slot] = r;
    }

    private static int oldest() {
        int o = 0;
        for (int i = 1; i < count; i++) {
            if (START[i] < START[o]) {
                o = i;
            }
        }
        return o;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (count == 0 || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            count = 0;
            return;
        }
        float pt = event.getPartialTick();
        long now = level.getGameTime();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Font font = mc.font;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack ps = event.getPoseStack();
        for (int i = 0; i < count; i++) {
            float age = now - START[i] + pt;
            if (age >= LIFE || age < -1.0F) {
                count--;
                ENTITY[i] = ENTITY[count];
                X[i] = X[count];
                Y[i] = Y[count];
                Z[i] = Z[count];
                START[i] = START[count];
                REACTION[i] = REACTION[count];
                i--;
                continue;
            }
            Entity e = level.getEntity(ENTITY[i]);
            double x = X[i];
            double y = Y[i];
            double z = Z[i];
            if (e != null) {
                Vec3 p = e.getPosition(pt);
                x = p.x;
                y = p.y + e.getBbHeight() + 0.35D;
                z = p.z;
            }
            y += age / LIFE * 0.8D;
            double dx = x - cam.x;
            double dy = y - cam.y;
            double dz = z - cam.z;
            if (dx * dx + dy * dy + dz * dz > 48.0D * 48.0D) {
                continue;
            }
            float pop = age < 4.0F ? 0.6F + 0.1F * age : 1.0F;
            int alpha = age > LIFE - 10 ? (int) (255 * (LIFE - age) / 10.0F) : 255;
            if (alpha < 8) {
                continue;
            }
            ElementReactions.Reaction r = REACTION[i];
            Component text = Component.translatable(r.key()).append("!");
            ps.pushPose();
            ps.translate(dx, dy, dz);
            ps.mulPose(camera.rotation());
            float s = 0.042F * pop;
            ps.scale(-s, -s, s);
            Matrix4f m = ps.last().pose();
            float w = -font.width(text) / 2.0F;
            int color = (alpha << 24) | (r.color & 0xFFFFFF);
            font.drawInBatch(text, w, 0.0F, color, true, m, buffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            ps.popPose();
        }
        buffers.endBatch();
    }
}
