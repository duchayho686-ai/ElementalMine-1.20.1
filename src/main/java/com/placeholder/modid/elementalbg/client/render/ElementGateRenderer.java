package com.placeholder.modid.elementalbg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.gate.ElementGateEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 0.25.0: element gate. A standing ring of light in the element's colours with a slowly turning spiral inside (glow
 * quads, additive), the element's icon floating in the middle facing the camera, and a thin beam to the sky so the gate
 * can be spotted from afar. Opens over 1.5 s.
 */
@OnlyIn(Dist.CLIENT)
public class ElementGateRenderer extends EntityRenderer<ElementGateEntity> {
    private static final int SEG = 48;

    public ElementGateRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ElementGateEntity gate, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        Element e = gate.getElement();
        float age = gate.getAge() + pt;
        float open = Mth.clamp(age / 30.0F, 0.0F, 1.0F);
        open = 1.0F - (1.0F - open) * (1.0F - open);
        float R = ElementGateEntity.RADIUS * open;
        Vec3 ax = gate.across();
        float sx = (float) ax.x;
        float sz = (float) ax.z;
        float r1 = e.primaryRed();
        float g1 = e.primaryGreen();
        float b1 = e.primaryBlue();
        float r2 = e.secondaryRed();
        float g2 = e.secondaryGreen();
        float b2 = e.secondaryBlue();

        pose.pushPose();
        pose.translate(0.0D, ElementGateEntity.CENTER_Y, 0.0D);
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        float spin = age * 0.05F;
        // spiral disc: 4 rings, brightness turns along a 3-arm spiral
        for (int k = 0; k < 4; k++) {
            float ra = R * k / 4.0F;
            float rb = R * (k + 1) / 4.0F;
            for (int i = 0; i < SEG; i++) {
                float a0 = i * Mth.TWO_PI / SEG;
                float a1 = (i + 1) * Mth.TWO_PI / SEG;
                float w0a = arm(a0, k, spin);
                float w1a = arm(a1, k, spin);
                float w0b = arm(a0, k + 1, spin);
                float w1b = arm(a1, k + 1, spin);
                float fade = 0.6F + 0.15F * k;
                quad(vc, m, sx, sz, ra, rb, a0, a1,
                        mix(r2, r1, w0a) * fade * w0a, mix(g2, g1, w0a) * fade * w0a, mix(b2, b1, w0a) * fade * w0a,
                        mix(r2, r1, w1a) * fade * w1a, mix(g2, g1, w1a) * fade * w1a, mix(b2, b1, w1a) * fade * w1a,
                        mix(r2, r1, w0b) * fade * w0b, mix(g2, g1, w0b) * fade * w0b, mix(b2, b1, w0b) * fade * w0b,
                        mix(r2, r1, w1b) * fade * w1b, mix(g2, g1, w1b) * fade * w1b, mix(b2, b1, w1b) * fade * w1b);
            }
        }
        // bright rim and its soft halo
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.2F);
        for (int i = 0; i < SEG; i++) {
            float a0 = i * Mth.TWO_PI / SEG;
            float a1 = (i + 1) * Mth.TWO_PI / SEG;
            float c = pulse;
            quad(vc, m, sx, sz, R * 0.9F, R * 1.06F, a0, a1, r1 * c, g1 * c, b1 * c, r1 * c, g1 * c, b1 * c,
                    r1 * c, g1 * c, b1 * c, r1 * c, g1 * c, b1 * c);
            quad(vc, m, sx, sz, R * 1.06F, R * 1.3F, a0, a1, r2 * 0.5F, g2 * 0.5F, b2 * 0.5F, r2 * 0.5F, g2 * 0.5F, b2 * 0.5F,
                    0, 0, 0, 0, 0, 0);
        }
        // beam to the sky
        if (open >= 1.0F) {
            float h = 36.0F;
            float w = 0.18F;
            for (int s = 0; s < 2; s++) {
                float bx = s == 0 ? w : 0.0F;
                float bz = s == 0 ? 0.0F : w;
                beam(vc, m, -bx, -bz, bx, bz, R * 1.1F, R * 1.1F + h, r1 * 0.5F, g1 * 0.5F, b1 * 0.5F);
            }
        }
        pose.popPose();

        // the element icon in the middle, facing the camera
        pose.pushPose();
        pose.translate(0.0D, ElementGateEntity.CENTER_Y, 0.0D);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        float s = 1.25F * open * (0.95F + 0.05F * Mth.sin(age * 0.15F));
        pose.scale(s, s, s);
        Matrix4f im = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        ResourceLocation icon = e.getIconTexture();
        VertexConsumer ic = buffers.getBuffer(RenderType.entityTranslucent(icon));
        float a = 0.92F;
        iv(ic, im, nm, -0.5F, -0.5F, 0, 1, a);
        iv(ic, im, nm, 0.5F, -0.5F, 1, 1, a);
        iv(ic, im, nm, 0.5F, 0.5F, 1, 0, a);
        iv(ic, im, nm, -0.5F, 0.5F, 0, 0, a);
        pose.popPose();
        super.render(gate, yaw, pt, pose, buffers, light);
    }

    private static float arm(float a, int ring, float spin) {
        float v = Mth.sin(a * 3.0F + ring * 0.9F - spin * 3.0F);
        return 0.3F + 0.7F * Math.max(0.0F, v) * Math.max(0.0F, v);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float sx, float sz, float ra, float rb, float a0, float a1,
                             float r0a, float g0a, float b0a, float r1a, float g1a, float b1a,
                             float r0b, float g0b, float b0b, float r1b, float g1b, float b1b) {
        float c0 = Mth.cos(a0);
        float s0 = Mth.sin(a0);
        float c1 = Mth.cos(a1);
        float s1 = Mth.sin(a1);
        // front and back faces (the render type culls)
        for (int side = 0; side < 2; side++) {
            v(vc, m, sx * c0 * ra, s0 * ra, sz * c0 * ra, r0a, g0a, b0a);
            if (side == 0) {
                v(vc, m, sx * c1 * ra, s1 * ra, sz * c1 * ra, r1a, g1a, b1a);
                v(vc, m, sx * c1 * rb, s1 * rb, sz * c1 * rb, r1b, g1b, b1b);
            } else {
                v(vc, m, sx * c0 * rb, s0 * rb, sz * c0 * rb, r0b, g0b, b0b);
                v(vc, m, sx * c1 * rb, s1 * rb, sz * c1 * rb, r1b, g1b, b1b);
            }
            if (side == 0) {
                v(vc, m, sx * c0 * rb, s0 * rb, sz * c0 * rb, r0b, g0b, b0b);
            } else {
                v(vc, m, sx * c1 * ra, s1 * ra, sz * c1 * ra, r1a, g1a, b1a);
            }
        }
    }

    private static void beam(VertexConsumer vc, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1,
                             float r, float g, float b) {
        v(vc, m, x0, y0, z0, r, g, b);
        v(vc, m, x1, y0, z1, r, g, b);
        v(vc, m, x1, y1, z1, 0, 0, 0);
        v(vc, m, x0, y1, z0, 0, 0, 0);
        v(vc, m, x0, y0, z0, r, g, b);
        v(vc, m, x0, y1, z0, 0, 0, 0);
        v(vc, m, x1, y1, z1, 0, 0, 0);
        v(vc, m, x1, y0, z1, r, g, b);
    }

    private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, float g, float b) {
        vc.vertex(m, x, y, z).color(Math.min(1.0F, r), Math.min(1.0F, g), Math.min(1.0F, b), 1.0F).endVertex();
    }

    private static void iv(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v, float a) {
        vc.vertex(m, x, y, 0.0F).color(1.0F, 1.0F, 1.0F, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(ElementGateEntity gate) {
        return gate.getElement().getIconTexture();
    }
}
