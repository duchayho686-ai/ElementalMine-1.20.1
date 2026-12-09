package com.placeholder.modid.elementalbg.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.client.vfx.ElementStyle;
import com.placeholder.modid.elementalbg.client.vfx.VfxPainter;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;

/**
 * Renderer for every spell projectile. All projectiles are still queued for the batched in-house VFX pass
 * ({@link VfxManager}); BEAST_CHARGE projectiles additionally get a full-bright, translucent, element-tinted
 * <b>GeckoLib</b> creature (dragon or phoenix) with flapping wings, swaying tail and snapping jaw, turned along
 * its flight direction and growing in over the first ticks. The VFX pass then only adds glow, trail and
 * flames around it ({@link VfxPainter#beastModel}).
 */
@OnlyIn(Dist.CLIENT)
public class BeastRenderer extends GeoReplacedEntityRenderer<SpellProjectileEntity, BeastAnimatable> {
    private static final int GROW_TICKS = 6;

    private final BeastModel beastModel;
    private int tint = 0xFFFFFF;
    private float grow = 1.0F;
    private int lastLoggedTick = -1;
    private int glowTint = 0xFFFFFF;

    public BeastRenderer(EntityRendererProvider.Context context) {
        this(context, new BeastModel());
    }

    private BeastRenderer(EntityRendererProvider.Context context, BeastModel model) {
        super(context, model, new BeastAnimatable());
        this.beastModel = model;
        this.shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer(this));
        VfxPainter.beastModel = true;
    }

    @Override
    public void render(SpellProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        // 0.15.0: the painted VFX are picked by VfxManager itself
        if (!entity.isBeast()) {
            return;
        }
        Element element = entity.getElement();
        if (element == null) {
            return;
        }
        ElementStyle style = VfxManager.style(element);
        beastModel.phoenix = BeastModel.isPhoenix(entity);
        tint = mix(style.main, style.core, beastModel.phoenix ? 0.45F : 0.2F);
        glowTint = style.main;
        float age = entity.tickCount + partialTick;
        grow = Mth.clamp(age / GROW_TICKS, 0.25F, 1.0F);
        float size = Mth.clamp((float) entity.getRadius() * 0.32F, 1.0F, 2.0F) * grow;
        withScale(size);
        if (VfxDemo.active && entity.tickCount != lastLoggedTick) {
            lastLoggedTick = entity.tickCount;
            ElementalBG.LOGGER.info("[EBG VFX demo] beast render id={} age={} pos=({}, {}, {}) vel={} size={} phoenix={}",
                    entity.getId(), entity.tickCount, String.format("%.2f", entity.getX()),
                    String.format("%.2f", entity.getY()), String.format("%.2f", entity.getZ()), entity.getDeltaMovement(),
                    size, beastModel.phoenix);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, LightTexture.FULL_BRIGHT);
    }

    @Override
    protected void applyRotations(BeastAnimatable animatable, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick) {
        SpellProjectileEntity e = getCurrentEntity();
        Vec3 v = e.getDeltaMovement();
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        float yaw = h < 1.0E-4D && Math.abs(v.y) < 1.0E-4D ? e.getYRot()
                : (float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(v.y, Math.max(h, 1.0E-4D)) * Mth.RAD_TO_DEG);
        // model nose points to -Z: turn it onto the flight direction, then tilt nose up/down
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        // gentle banking roll so the beast does not look rail-mounted
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(ageInTicks * 0.12F) * 8.0F));
    }

    @Override
    public Color getRenderColor(BeastAnimatable animatable, float partialTick, int packedLight) {
        float alpha = 0.45F + 0.45F * grow;
        return Color.ofRGBA(((tint >> 16) & 0xFF) / 255.0F, ((tint >> 8) & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F,
                alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellProjectileEntity entity) {
        return beastModel.getTextureResource(animatable);
    }

    @Override
    public boolean shouldShowName(SpellProjectileEntity entity) {
        return false;
    }

    /**
     * Second pass of the same model with additive blending ({@link RenderType#eyes}), so the creature glows in its
     * element colour instead of reading as a dull solid body in daylight.
     */
    private static final class GlowLayer extends GeoRenderLayer<BeastAnimatable> {
        private final BeastRenderer owner;

        GlowLayer(BeastRenderer owner) {
            super(owner);
            this.owner = owner;
        }

        @Override
        public void render(PoseStack poseStack, BeastAnimatable animatable, BakedGeoModel bakedModel,
                           RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                           float partialTick, int packedLight, int packedOverlay) {
            RenderType glow = RenderType.eyes(getTextureResource(animatable));
            int c = owner.glowTint;
            float k = 0.55F * owner.grow;
            getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow),
                    partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ((c >> 16) & 0xFF) / 255.0F * k,
                    ((c >> 8) & 0xFF) / 255.0F * k, (c & 0xFF) / 255.0F * k, 1.0F);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int g = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
        return (r << 16) | (g << 8) | bl;
    }
}
