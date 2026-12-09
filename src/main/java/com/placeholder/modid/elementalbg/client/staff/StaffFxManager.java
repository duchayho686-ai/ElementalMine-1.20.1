package com.placeholder.modid.elementalbg.client.staff;

import com.placeholder.modid.elementalbg.staff.StaffElement;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Iterator;

/**
 * Quản lý toàn bộ VFX client: danh sách có giới hạn, tự xóa khi hết tuổi, xóa sạch khi thoát thế giới.
 * Mọi hình khối của mọi hiệu ứng được gộp vào MỘT lần begin()/end() mỗi frame.
 */
@OnlyIn(Dist.CLIENT)
public final class StaffFxManager {
    private static final int MAX_EFFECTS = 48;
    private static final double PARTICLE_DISTANCE_SQ = 48.0 * 48.0;
    private static final double RENDER_DISTANCE_SQ = 96.0 * 96.0;
    private static final DustParticleOptions ICE_DUST = new DustParticleOptions(new Vector3f(0.6f, 0.92f, 1.0f), 1.1f);
    private static final DustParticleOptions FIRE_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.35f, 0.05f), 1.2f);
    private static final DustParticleOptions BOLT_DUST = new DustParticleOptions(new Vector3f(0.8f, 0.8f, 1.0f), 0.9f);
    private static final DustParticleOptions EARTH_DUST = new DustParticleOptions(new Vector3f(0.5f, 0.35f, 0.18f), 1.4f);

    private static final ArrayDeque<StaffEffect> EFFECTS = new ArrayDeque<>();

    private StaffFxManager() {}

    public static void add(StaffEffect effect) {
        while (EFFECTS.size() >= MAX_EFFECTS) {
            EFFECTS.pollFirst();
        }
        EFFECTS.addLast(effect);
    }

    public static void clear() {
        EFFECTS.clear();
    }

    // ------------------------------------------------------------------ Vòng đời
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || EFFECTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        boolean particlesAllowed = mc.options.particles().get() != ParticleStatus.MINIMAL;
        Iterator<StaffEffect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            StaffEffect fx = it.next();
            if (particlesAllowed && fx.origin.distanceToSqr(mc.player.position()) <= PARTICLE_DISTANCE_SQ) {
                spawnParticles(mc.level, mc.player, fx);
            }
            fx.age++;
            if (fx.isExpired()) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ Hạt (tối đa ~10 hạt/tick/hiệu ứng)
    private static void spawnParticles(ClientLevel level, LocalPlayer player, StaffEffect fx) {
        RandomSource r = level.random;
        double progress = (double) fx.age / fx.maxAge;
        switch (fx.element) {
            case FIRE -> {
                if (fx.age > 6) {
                    return;
                }
                for (int i = 0; i < 10; i++) {
                    double dist = 0.5 + r.nextDouble() * StaffElement.FIRE.range;
                    double spread = dist * 0.45;
                    double a = (r.nextDouble() - 0.5) * 2 * spread;
                    double b = (r.nextDouble() - 0.5) * 2 * spread;
                    double x = fx.origin.x + fx.dirX * dist + fx.uX * a + fx.vX * b;
                    double y = fx.origin.y + fx.dirY * dist + fx.uY * a + fx.vY * b;
                    double z = fx.origin.z + fx.dirZ * dist + fx.uZ * a + fx.vZ * b;
                    level.addParticle(i % 3 == 0 ? FIRE_DUST : ParticleTypes.FLAME, x, y, z,
                            fx.dirX * 0.08, fx.dirY * 0.08 + 0.02, fx.dirZ * 0.08);
                }
            }
            case ICE -> {
                if (fx.age > 12) {
                    return;
                }
                double radius = StaffElement.ICE.range * easeOut(progress);
                for (int i = 0; i < 10; i++) {
                    int idx = r.nextInt(FxMath.SEGMENTS);
                    double x = fx.origin.x + FxMath.COS[idx] * radius;
                    double z = fx.origin.z + FxMath.SIN[idx] * radius;
                    level.addParticle(i % 2 == 0 ? ParticleTypes.SNOWFLAKE : ICE_DUST,
                            x, fx.origin.y + 0.2 + r.nextDouble() * 0.8, z, 0, 0.03, 0);
                }
            }
            case LIGHTNING -> {
                if (fx.age > 3) {
                    return;
                }
                int budget = 12;
                for (Vec3 p : fx.points) {
                    for (int i = 0; i < 3 && budget > 0; i++, budget--) {
                        level.addParticle(i == 0 ? BOLT_DUST : ParticleTypes.ELECTRIC_SPARK,
                                p.x + (r.nextDouble() - 0.5), p.y + (r.nextDouble() - 0.5),
                                p.z + (r.nextDouble() - 0.5), 0, 0, 0);
                    }
                }
            }
            case EARTH -> {
                double front = StaffElement.EARTH.range * progress;
                double cx = fx.origin.x + fx.dirX * front;
                double cz = fx.origin.z + fx.dirZ * front;
                BlockState ground = level.getBlockState(BlockPos.containing(cx, fx.origin.y - 0.5, cz));
                for (int i = 0; i < 8; i++) {
                    double side = (r.nextDouble() - 0.5) * 3.5;
                    double x = cx + fx.uX * side;
                    double z = cz + fx.uZ * side;
                    if (!ground.isAir() && i % 2 == 0) {
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                                x, fx.origin.y + 0.1, z, 0, 0.25, 0);
                    } else {
                        level.addParticle(EARTH_DUST, x, fx.origin.y + 0.2 + r.nextDouble() * 0.6, z, 0, 0.05, 0);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Render gộp lệnh
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || EFFECTS.isEmpty()) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        Matrix4f matrix = pose.last().pose();

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buf = tesselator.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (StaffEffect fx : EFFECTS) {
            if (fx.origin.distanceToSqr(cam) > RENDER_DISTANCE_SQ) {
                continue;
            }
            float progress = Math.min(1.0f, (fx.age + partial) / fx.maxAge);
            switch (fx.element) {
                case FIRE -> drawFire(buf, matrix, cam, fx, progress);
                case ICE -> drawIce(buf, matrix, cam, fx, progress);
                case LIGHTNING -> drawLightning(buf, matrix, cam, fx, progress);
                case EARTH -> drawEarth(buf, matrix, cam, fx, progress);
            }
        }
        tesselator.end();

        // Khôi phục nguyên trạng OpenGL cho Embeddium/Sodium/Oculus.
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void drawFire(BufferBuilder buf, Matrix4f m, Vec3 cam, StaffEffect fx, float p) {
        float alpha = (1.0f - p) * 0.7f;
        for (int k = 0; k < 4; k++) {
            float d = (float) StaffElement.FIRE.range * (p - k * 0.1f);
            if (d < 0.4f) {
                continue;
            }
            float radius = d * 0.5f;
            float cx = (float) (fx.origin.x - cam.x) + fx.dirX * d;
            float cy = (float) (fx.origin.y - cam.y) + fx.dirY * d;
            float cz = (float) (fx.origin.z - cam.z) + fx.dirZ * d;
            float g = StaffElement.FIRE.green + k * 0.1f;
            ring(buf, m, cx, cy, cz, fx.uX, fx.uY, fx.uZ, fx.vX, fx.vY, fx.vZ,
                    radius - 0.2f, radius, StaffElement.FIRE.red, g, StaffElement.FIRE.blue, alpha * (1.0f - k * 0.2f));
        }
    }

    private static void drawIce(BufferBuilder buf, Matrix4f m, Vec3 cam, StaffEffect fx, float p) {
        float radius = (float) (StaffElement.ICE.range * easeOut(p));
        float alpha = (1.0f - p) * 0.8f;
        float cx = (float) (fx.origin.x - cam.x);
        float cy = (float) (fx.origin.y - cam.y) + 0.08f;
        float cz = (float) (fx.origin.z - cam.z);
        StaffElement e = StaffElement.ICE;
        ring(buf, m, cx, cy, cz, 1, 0, 0, 0, 0, 1, Math.max(0, radius - 0.45f), radius, e.red, e.green, e.blue, alpha);
        ring(buf, m, cx, cy + 0.02f, cz, 1, 0, 0, 0, 0, 1, Math.max(0, radius * 0.6f - 0.2f), radius * 0.6f,
                0.9f, 1.0f, 1.0f, alpha * 0.7f);
    }

    private static void drawLightning(BufferBuilder buf, Matrix4f m, Vec3 cam, StaffEffect fx, float p) {
        if (fx.boltCore.length == 0) {
            return;
        }
        float flicker = (fx.age % 2 == 0) ? 1.0f : 0.6f;
        float alpha = (1.0f - p) * flicker;
        StaffElement e = StaffElement.LIGHTNING;
        quads(buf, m, cam, fx.boltGlow, e.red, e.green, e.blue, alpha * 0.45f);
        quads(buf, m, cam, fx.boltCore, 1.0f, 1.0f, 1.0f, alpha);
    }

    private static void drawEarth(BufferBuilder buf, Matrix4f m, Vec3 cam, StaffEffect fx, float p) {
        StaffElement e = StaffElement.EARTH;
        float alpha = (1.0f - p) * 0.75f;
        for (int k = 0; k < 3; k++) {
            float d = (float) e.range * p - k * 1.2f;
            if (d < 0.3f) {
                continue;
            }
            float cx = (float) (fx.origin.x - cam.x) + fx.dirX * d;
            float cy = (float) (fx.origin.y - cam.y) + 0.06f;
            float cz = (float) (fx.origin.z - cam.z) + fx.dirZ * d;
            float radius = 1.6f - k * 0.35f;
            ring(buf, m, cx, cy, cz, 1, 0, 0, 0, 0, 1, radius - 0.35f, radius,
                    e.red, e.green, e.blue, alpha * (1.0f - k * 0.25f));
        }
    }

    /** Vành tròn dùng bảng COS/SIN tính sẵn; (u, v) là 2 trục của mặt phẳng vòng. */
    private static void ring(BufferBuilder buf, Matrix4f m, float cx, float cy, float cz,
                             float ux, float uy, float uz, float vx, float vy, float vz,
                             float rIn, float rOut, float r, float g, float b, float a) {
        if (a <= 0.01f || rOut <= 0) {
            return;
        }
        for (int i = 0; i < FxMath.SEGMENTS; i++) {
            float c0 = FxMath.COS[i], s0 = FxMath.SIN[i];
            float c1 = FxMath.COS[i + 1], s1 = FxMath.SIN[i + 1];
            float ox0 = ux * c0 + vx * s0, oy0 = uy * c0 + vy * s0, oz0 = uz * c0 + vz * s0;
            float ox1 = ux * c1 + vx * s1, oy1 = uy * c1 + vy * s1, oz1 = uz * c1 + vz * s1;
            buf.vertex(m, cx + ox0 * rIn, cy + oy0 * rIn, cz + oz0 * rIn).color(r, g, b, a * 0.2f).endVertex();
            buf.vertex(m, cx + ox0 * rOut, cy + oy0 * rOut, cz + oz0 * rOut).color(r, g, b, a).endVertex();
            buf.vertex(m, cx + ox1 * rOut, cy + oy1 * rOut, cz + oz1 * rOut).color(r, g, b, a).endVertex();
            buf.vertex(m, cx + ox1 * rIn, cy + oy1 * rIn, cz + oz1 * rIn).color(r, g, b, a * 0.2f).endVertex();
        }
    }

    private static void quads(BufferBuilder buf, Matrix4f m, Vec3 cam, float[] v,
                              float r, float g, float b, float a) {
        if (a <= 0.01f) {
            return;
        }
        float ox = (float) cam.x, oy = (float) cam.y, oz = (float) cam.z;
        for (int i = 0; i + 2 < v.length; i += 3) {
            buf.vertex(m, v[i] - ox, v[i + 1] - oy, v[i + 2] - oz).color(r, g, b, a).endVertex();
        }
    }

    private static double easeOut(double t) {
        double inv = 1.0 - t;
        return 1.0 - inv * inv;
    }
}
