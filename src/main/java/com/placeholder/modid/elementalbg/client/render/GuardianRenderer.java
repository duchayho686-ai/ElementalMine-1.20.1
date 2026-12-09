package com.placeholder.modid.elementalbg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.explore.GuardianEntity;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Locale;

/**
 * 0.19.0: Elemental Guardian, a large humanoid (x1.6) with one skin per essence and a full-bright layer for its
 * eyes and runes. Arms rise like a caster while it has a target.
 */
@OnlyIn(Dist.CLIENT)
public class GuardianRenderer extends HumanoidMobRenderer<GuardianEntity, GuardianRenderer.Model> {
    private static final float SCALE = 1.6F;

    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F * SCALE);
        addLayer(new Glow(this));
    }

    static ResourceLocation skin(GuardianEntity e, boolean glow) {
        return ElementalBG.id("textures/entity/guardian/" + e.getEssence().name().toLowerCase(Locale.ROOT)
                + (glow ? "_glow" : "") + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(GuardianEntity entity) {
        return skin(entity, false);
    }

    @Override
    protected void scale(GuardianEntity entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    public static class Model extends HumanoidModel<GuardianEntity> {
        public Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(GuardianEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            AnimationUtils.animateZombieArms(leftArm, rightArm, e.isAggressive(), attackTime, age);
        }
    }

    static class Glow extends RenderLayer<GuardianEntity, Model> {
        Glow(RenderLayerParent<GuardianEntity, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GuardianEntity e, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(skin(e, true)));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
