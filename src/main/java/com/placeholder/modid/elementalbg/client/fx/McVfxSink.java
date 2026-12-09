package com.placeholder.modid.elementalbg.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.client.vfx.VfxSink;
import com.placeholder.modid.elementalbg.client.vfx.VfxSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Minecraft implementation of {@link VfxSink}. Collects the whole frame of spell VFX into two
 * buffers (alpha underlay and additive glow) and draws them with exactly two draw calls, after
 * which every touched GL state is restored (Embeddium / Sodium / Oculus friendly).
 * <p>
 * Positions are made camera-relative in double precision and then transformed by the level pose
 * matrix by hand (no per-vertex allocation).
 */
@OnlyIn(Dist.CLIENT)
final class McVfxSink implements VfxSink {
    static final ResourceLocation ATLAS = ElementalBG.id("textures/vfx/atlas.png");
    private static final int BUFFER_BYTES = 1 << 20;
    /** Hard cap per frame and per pass (quads), so a pathological fight can never stall a frame. */
    private static final int MAX_QUADS = 24000;
    /** Every camera-facing sprite and ribbon is drawn larger than the painter asks (0.7.0: 20%, 0.14.0: 45%). */
    private static final float SIZE = 1.45F;

    /** Full-bright packed lightmap (block 15, sky 15). */
    private static final int FULL_BRIGHT = 0xF000F0;

    private boolean shaderPack;
    private VertexFormat format = DefaultVertexFormat.POSITION_TEX_COLOR;
    private BufferBuilder alphaBuf;
    private BufferBuilder addBuf;
    private boolean alphaBegun;
    private boolean addBegun;
    private int alphaQuads;
    private int addQuads;

    private double camX;
    private double camY;
    private double camZ;
    // camera right / up (world space)
    private float rx, ry, rz, ux, uy, uz;
    // pose matrix
    private float m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32;

    void beginFrame(Matrix4f pose, double cx, double cy, double cz, Vector3f left, Vector3f up) {
        if (alphaBuf == null) {
            alphaBuf = new BufferBuilder(BUFFER_BYTES);
            addBuf = new BufferBuilder(BUFFER_BYTES);
        }
        camX = cx;
        camY = cy;
        camZ = cz;
        // 0.8.1: with an Oculus shader pack the frame goes through the particle program (full-bright
        // lightmap) so the pack lights it like an emissive particle instead of a dim unlit quad.
        shaderPack = com.placeholder.modid.elementalbg.client.fx.photon.PhotonFx.shaderPackInUse();
        format = shaderPack ? DefaultVertexFormat.PARTICLE : DefaultVertexFormat.POSITION_TEX_COLOR;
        rx = -left.x();
        ry = -left.y();
        rz = -left.z();
        ux = up.x();
        uy = up.y();
        uz = up.z();
        // JOML is column-major: mCR = column C, row R
        m00 = pose.m00();
        m01 = pose.m01();
        m02 = pose.m02();
        m10 = pose.m10();
        m11 = pose.m11();
        m12 = pose.m12();
        m20 = pose.m20();
        m21 = pose.m21();
        m22 = pose.m22();
        m30 = pose.m30();
        m31 = pose.m31();
        m32 = pose.m32();
        alphaQuads = 0;
        addQuads = 0;
    }

    /** Uploads and draws both passes, then restores GL state. */
    void endFrame() {
        if (!alphaBegun && !addBegun) {
            return;
        }
        // 0.8.1: POSITION_TEX_COLOR, not POSITION_COLOR_TEX. Oculus/Iris swaps the shader for its own
        // "textured" program whose attributes are laid out as position, uv, colour; with the old order the
        // colour was read as UV (flat, stretched triangles across the screen when a shader pack was on).
        LightTexture light = shaderPack ? Minecraft.getInstance().gameRenderer.lightTexture() : null;
        if (light != null) {
            RenderSystem.setShader(GameRenderer::getParticleShader);
            light.turnOnLightLayer();
        } else {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        }
        RenderSystem.setShaderTexture(0, ATLAS);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        try {
            if (alphaBegun) {
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                BufferUploader.drawWithShader(alphaBuf.end());
            }
            if (addBegun) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                BufferUploader.drawWithShader(addBuf.end());
            }
        } finally {
            alphaBegun = false;
            addBegun = false;
            if (light != null) {
                light.turnOffLightLayer();
            }
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    /** Drops a half-built frame (e.g. after an exception in a painter). */
    void abortFrame() {
        if (alphaBegun) {
            alphaBuf.end().release();
            alphaBegun = false;
        }
        if (addBegun) {
            addBuf.end().release();
            addBegun = false;
        }
    }

    private BufferBuilder target(boolean additive) {
        if (additive) {
            if (addQuads >= MAX_QUADS) {
                return null;
            }
            addQuads++;
            if (!addBegun) {
                addBuf.begin(VertexFormat.Mode.QUADS, format);
                addBegun = true;
            }
            return addBuf;
        }
        if (alphaQuads >= MAX_QUADS) {
            return null;
        }
        alphaQuads++;
        if (!alphaBegun) {
            alphaBuf.begin(VertexFormat.Mode.QUADS, format);
            alphaBegun = true;
        }
        return alphaBuf;
    }

    private void vertex(BufferBuilder b, double x, double y, double z, int argb, float u, float v) {
        float px = (float) (x - camX);
        float py = (float) (y - camY);
        float pz = (float) (z - camZ);
        float tx = m00 * px + m10 * py + m20 * pz + m30;
        float ty = m01 * px + m11 * py + m21 * pz + m31;
        float tz = m02 * px + m12 * py + m22 * pz + m32;
        b.vertex(tx, ty, tz)
                .uv(u, v)
                .color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24));
        if (shaderPack) {
            b.uv2(FULL_BRIGHT);
        }
        b.endVertex();
    }

    // ------------------------------------------------------------------ VfxSink

    @Override
    public void sprite(int sprite, double x, double y, double z, float size, float rotation, int argb, boolean additive) {
        if ((argb >>> 24) == 0 || size <= 0.0F) {
            return;
        }
        BufferBuilder b = target(additive);
        if (b == null) {
            return;
        }
        size *= SIZE;
        float c = (float) Math.cos(rotation);
        float s = (float) Math.sin(rotation);
        float ax = (rx * c + ux * s) * size;
        float ay = (ry * c + uy * s) * size;
        float az = (rz * c + uz * s) * size;
        float bx = (-rx * s + ux * c) * size;
        float by = (-ry * s + uy * c) * size;
        float bz = (-rz * s + uz * c) * size;
        quadAxes(b, sprite, x, y, z, ax, ay, az, bx, by, bz, argb);
    }

    @Override
    public void plane(int sprite, double x, double y, double z, float pux, float puy, float puz, float pvx, float pvy,
                      float pvz, float size, int argb, boolean additive) {
        if ((argb >>> 24) == 0 || size <= 0.0F) {
            return;
        }
        BufferBuilder b = target(additive);
        if (b == null) {
            return;
        }
        // planes (ground runes, rings) stay exact: they show the real area of effect
        quadAxes(b, sprite, x, y, z, pux * size, puy * size, puz * size, pvx * size, pvy * size, pvz * size, argb);
    }

    private void quadAxes(BufferBuilder b, int sprite, double x, double y, double z, float ax, float ay, float az,
                          float bx, float by, float bz, int argb) {
        // one-texel inset: big sprites (clouds) otherwise sample the neighbouring atlas cell at their edge and
        // show a thin line (0.11.0 fix)
        float u0 = VfxSprite.u0(sprite) + VfxSprite.EDGE_INSET;
        float u1 = VfxSprite.u1(sprite) - VfxSprite.EDGE_INSET;
        float v0 = VfxSprite.v0(sprite) + VfxSprite.EDGE_INSET;
        float v1 = VfxSprite.v1(sprite) - VfxSprite.EDGE_INSET;
        vertex(b, x - ax - bx, y - ay - by, z - az - bz, argb, u0, v1);
        vertex(b, x + ax - bx, y + ay - by, z + az - bz, argb, u1, v1);
        vertex(b, x + ax + bx, y + ay + by, z + az + bz, argb, u1, v0);
        vertex(b, x - ax + bx, y - ay + by, z - az + bz, argb, u0, v0);
    }

    @Override
    public void beam(int sprite, double ax, double ay, double az, double bx, double by, double bz, float widthA,
                     float widthB, int argbA, int argbB, boolean additive) {
        if ((argbA >>> 24) == 0 && (argbB >>> 24) == 0) {
            return;
        }
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double mx = (ax + bx) * 0.5D - camX;
        double my = (ay + by) * 0.5D - camY;
        double mz = (az + bz) * 0.5D - camZ;
        double sx = dy * mz - dz * my;
        double sy = dz * mx - dx * mz;
        double sz = dx * my - dy * mx;
        double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (l < 1.0E-9D) {
            return;
        }
        BufferBuilder b = target(additive);
        if (b == null) {
            return;
        }
        sx /= l;
        sy /= l;
        sz /= l;
        double ha = widthA * 0.5D * SIZE;
        double hb = widthB * 0.5D * SIZE;
        float u0 = VfxSprite.u0(sprite) + VfxSprite.BEAM_INSET;
        float u1 = VfxSprite.u1(sprite) - VfxSprite.BEAM_INSET;
        float v0 = VfxSprite.v0(sprite);
        float v1 = VfxSprite.v1(sprite);
        vertex(b, ax - sx * ha, ay - sy * ha, az - sz * ha, argbA, u0, v1);
        vertex(b, bx - sx * hb, by - sy * hb, bz - sz * hb, argbB, u1, v1);
        vertex(b, bx + sx * hb, by + sy * hb, bz + sz * hb, argbB, u1, v0);
        vertex(b, ax + sx * ha, ay + sy * ha, az + sz * ha, argbA, u0, v0);
    }

    @Override
    public void quad(int sprite, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2,
                     double z2, double x3, double y3, double z3, int argb, boolean additive) {
        if ((argb >>> 24) == 0) {
            return;
        }
        BufferBuilder b = target(additive);
        if (b == null) {
            return;
        }
        float uc = (VfxSprite.u0(sprite) + VfxSprite.u1(sprite)) * 0.5F;
        float vc = (VfxSprite.v0(sprite) + VfxSprite.v1(sprite)) * 0.5F;
        vertex(b, x0, y0, z0, argb, uc, vc);
        vertex(b, x1, y1, z1, argb, uc, vc);
        vertex(b, x2, y2, z2, argb, uc, vc);
        vertex(b, x3, y3, z3, argb, uc, vc);
    }

    @Override
    public double camX() {
        return camX;
    }

    @Override
    public double camY() {
        return camY;
    }

    @Override
    public double camZ() {
        return camZ;
    }
}
