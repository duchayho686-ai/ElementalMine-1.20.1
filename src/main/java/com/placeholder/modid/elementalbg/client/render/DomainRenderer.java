package com.placeholder.modid.elementalbg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.placeholder.modid.elementalbg.domain.DomainEntity;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.gate.GateStyle;
import net.minecraft.client.Minecraft;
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
 * 0.26.0: the Domain sphere. A dark shell in the element's realm colour (more opaque when the camera is inside, so the
 * outside world fades away), with glowing meridians and parallels that slowly turn and a bright rim where the shell
 * meets the ground. While forming it grows from the caster with an ease-out. One mesh of 32 x 16 quads.
 */
@OnlyIn(Dist.CLIENT)
public class DomainRenderer extends EntityRenderer<DomainEntity> {
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
    private static final int LON = 32;
    private static final int LAT = 16;

    public DomainRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(DomainEntity d, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        Element e = d.getElement();
        float age = d.getAge(pt);
        float form = Mth.clamp(age / DomainEntity.FORM, 0.0F, 1.0F);
        form = 1.0F - (1.0F - form) * (1.0F - form) * (1.0F - form);
        float left = d.ticksLeft() - pt;
        float fadeOut = Mth.clamp(left / 10.0F, 0.0F, 1.0F);
        float R = d.radius() * form;
        if (R < 0.2F) {
            return;
        }
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        boolean inside = cam.distanceToSqr(d.getX(), d.getY(), d.getZ()) < (double) (R * R);
        int sky = GateStyle.sky(d.nature());
        float sr = ((sky >> 16) & 255) / 255.0F * 0.55F;
        float sg = ((sky >> 8) & 255) / 255.0F * 0.55F;
        float sb = (sky & 255) / 255.0F * 0.55F;
        float alpha = (inside ? 0.9F : 0.78F) * Math.min(1.0F, form * 1.4F) * fadeOut;

        pose.pushPose();
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        // shell
        VertexConsumer shell = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
        for (int j = 0; j < LAT; j++) {
            float b0 = j * Mth.PI / LAT;
            float b1 = (j + 1) * Mth.PI / LAT;
            // a little darker at the top, lighter near the horizon
            float k0 = 0.7F + 0.3F * Mth.sin(b0);
            float k1 = 0.7F + 0.3F * Mth.sin(b1);
            for (int i = 0; i < LON; i++) {
                float a0 = i * Mth.TWO_PI / LON;
                float a1 = (i + 1) * Mth.TWO_PI / LON;
                sv(shell, m, nm, R, a0, b0, sr * k0, sg * k0, sb * k0, alpha);
                sv(shell, m, nm, R, a1, b0, sr * k0, sg * k0, sb * k0, alpha);
                sv(shell, m, nm, R, a1, b1, sr * k1, sg * k1, sb * k1, alpha);
                sv(shell, m, nm, R, a0, b1, sr * k1, sg * k1, sb * k1, alpha);
            }
        }
        // glowing veins (additive): 12 thin turning meridians that fade toward the top, 2 parallels and the ground rim
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        float pulse = (0.42F + 0.18F * Mth.sin(age * 0.12F)) * fadeOut * form;
        float pr = e.primaryRed() * pulse;
        float pg = e.primaryGreen() * pulse;
        float pb = e.primaryBlue() * pulse;
        float qr = e.secondaryRed() * pulse;
        float qg = e.secondaryGreen() * pulse;
        float qb = e.secondaryBlue() * pulse;
        float spin = age * 0.006F;
        // veins sit just in front of the shell from where the camera looks (inside or outside), else the shell hides them
        float Rv = R * (inside ? 0.995F : 1.006F);
        float mw = 0.09F / Math.max(4.0F, R);
        for (int k = 0; k < 12; k++) {
            float a = spin + k * Mth.TWO_PI / 12.0F;
            for (int j = 2; j < LAT / 2; j++) {
                float b0 = j * Mth.PI / LAT;
                float b1 = (j + 1) * Mth.PI / LAT;
                float f = Mth.sin(b1) * Mth.sin(b1);
                band(glow, m, Rv, a - mw * 2.5F, a + mw * 2.5F, b0, b1, pr * f, pg * f, pb * f);
            }
        }
        for (int p = 0; p < 2; p++) {
            float b = (0.3F + 0.1F * p) * Mth.PI + 0.03F * Mth.sin(age * 0.05F + p);
            float k = 0.7F;
            for (int i = 0; i < LON; i++) {
                float a0 = i * Mth.TWO_PI / LON;
                float a1 = (i + 1) * Mth.TWO_PI / LON;
                band(glow, m, Rv, a0, a1, b - mw * 3, b + mw * 3, qr * k, qg * k, qb * k);
            }
        }
        // 64 twinkling motes on the upper dome, placed from the entity id so they stay put
        java.util.Random rnd = new java.util.Random(d.getId() * 7919L);
        for (int i = 0; i < 64; i++) {
            float a = rnd.nextFloat() * Mth.TWO_PI;
            float b = (0.05F + rnd.nextFloat() * 0.43F) * Mth.PI;
            float tw = 0.5F + 0.5F * Mth.sin(age * (0.08F + rnd.nextFloat() * 0.1F) + i);
            float sz = (0.6F + rnd.nextFloat() * 0.8F) * mw * 1.8F;
            float k = tw * fadeOut * form * 0.9F;
            boolean alt = (i & 1) == 0;
            band(glow, m, Rv * (inside ? 0.99F : 1.004F), a - sz, a + sz, b - sz, b + sz, (alt ? e.secondaryRed() : 1.0F) * k,
                    (alt ? e.secondaryGreen() : 1.0F) * k, (alt ? e.secondaryBlue() : 1.0F) * k);
        }
        // the rim at ground level is the brightest line: where the world ends
        float rim = Mth.HALF_PI;
        for (int i = 0; i < LON; i++) {
            float a0 = i * Mth.TWO_PI / LON;
            float a1 = (i + 1) * Mth.TWO_PI / LON;
            band(glow, m, Rv, a0, a1, rim - 0.03F, rim, pr * 1.6F, pg * 1.6F, pb * 1.6F);
        }
        pose.popPose();
        super.render(d, yaw, pt, pose, buffers, light);
    }

    /** a = longitude, b = angle from the top (0 = straight up). */
    private static void sv(VertexConsumer vc, Matrix4f m, Matrix3f n, float R, float a, float b, float r, float g, float bl,
                           float alpha) {
        float x = Mth.cos(a) * Mth.sin(b);
        float z = Mth.sin(a) * Mth.sin(b);
        float y = Mth.cos(b);
        vc.vertex(m, x * R, y * R, z * R).color(r, g, bl, alpha).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(n, x, y, z).endVertex();
    }

    /** One additive patch on the sphere, both windings (the lightning render type culls back faces). */
    private static void band(VertexConsumer vc, Matrix4f m, float R, float a0, float a1, float b0, float b1,
                             float r, float g, float b) {
        float[][] p = {pt(R, a0, b0), pt(R, a1, b0), pt(R, a1, b1), pt(R, a0, b1)};
        int[] fwd = {0, 1, 2, 3};
        int[] back = {0, 3, 2, 1};
        for (int[] order : new int[][]{fwd, back}) {
            for (int idx : order) {
                vc.vertex(m, p[idx][0], p[idx][1], p[idx][2]).color(Math.min(1.0F, r), Math.min(1.0F, g),
                        Math.min(1.0F, b), 1.0F).endVertex();
            }
        }
    }

    private static float[] pt(float R, float a, float b) {
        return new float[]{Mth.cos(a) * Mth.sin(b) * R, Mth.cos(b) * R, Mth.sin(a) * Mth.sin(b) * R};
    }

    @Override
    public boolean shouldRender(DomainEntity d, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y,
                                double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(DomainEntity d) {
        return WHITE;
    }
}
