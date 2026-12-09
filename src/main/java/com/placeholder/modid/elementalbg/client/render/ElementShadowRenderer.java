package com.placeholder.modid.elementalbg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.trial.ElementShadowEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.UUID;

/**
 * 0.24.0: Element Shadow: its owner's skin on a player model, drawn dark and a little see-through with a tint of the
 * element, plus glowing element eyes. Both arms rise while it charges a spell (the server marks it aggressive then).
 */
@OnlyIn(Dist.CLIENT)
public class ElementShadowRenderer extends LivingEntityRenderer<ElementShadowEntity, ElementShadowRenderer.Model> {

    public ElementShadowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new AwakenEyesLayer<>(this) {
            @Override
            protected Element element(ElementShadowEntity entity) {
                return entity.getElement();
            }

            @Override
            protected int tier(ElementShadowEntity entity) {
                return entity.getTier();
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(ElementShadowEntity entity) {
        UUID owner = entity.getOwnerUuid();
        if (owner == null) {
            return DefaultPlayerSkin.getDefaultSkin();
        }
        var connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(owner);
        return info != null ? info.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(owner);
    }

    @Override
    protected RenderType getRenderType(ElementShadowEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }

    @Override
    protected boolean shouldShowName(ElementShadowEntity entity) {
        return false; // the boss bar carries the name
    }

    public static class Model extends PlayerModel<ElementShadowEntity> {
        private float r = 0.2F;
        private float g = 0.2F;
        private float b = 0.2F;

        public Model(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(ElementShadowEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw,
                              float headPitch) {
            super.setupAnim(e, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            if (e.isAggressive()) {
                float sway = Mth.sin(age * 0.6F) * 0.06F;
                rightArm.xRot = -1.45F + sway;
                leftArm.xRot = -1.45F - sway;
                rightArm.yRot = -0.15F;
                leftArm.yRot = 0.15F;
                rightSleeve.copyFrom(rightArm);
                leftSleeve.copyFrom(leftArm);
            }
            Element el = e.getElement();
            float flicker = 0.9F + 0.1F * Mth.sin(age * 0.25F);
            r = (0.16F + el.primaryRed() * 0.22F) * flicker;
            g = (0.16F + el.primaryGreen() * 0.22F) * flicker;
            b = (0.18F + el.primaryBlue() * 0.22F) * flicker;
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float red, float green,
                                   float blue, float alpha) {
            super.renderToBuffer(pose, vc, light, overlay, red * r, green * g, blue * b, alpha * 0.88F);
        }
    }
}
