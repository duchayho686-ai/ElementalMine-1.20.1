package com.placeholder.modid.elementalbg.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.trial.AwakenLooks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

/**
 * 0.24.0: glowing eyes in the element's colour, drawn full-bright on the head only (four pixels of a 64x64 mask on the
 * face). Players show them from the first awakening tier in combat mode; element shadows always show them.
 */
@OnlyIn(Dist.CLIENT)
public class AwakenEyesLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ResourceLocation EYES = ElementalBG.id("textures/entity/awaken_eyes.png");

    public AwakenEyesLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    /** The element and tier of an entity's look (players: from {@link AwakenLooks#KEY}), or null. */
    @Nullable
    protected Element element(T entity) {
        var tag = entity.getPersistentData();
        if (!tag.contains(AwakenLooks.KEY)) {
            return null;
        }
        int look = tag.getInt(AwakenLooks.KEY);
        return look < 0 ? null : ElementRegistry.byIndex(look >> 2);
    }

    protected int tier(T entity) {
        return entity.getPersistentData().getInt(AwakenLooks.KEY) & 3;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        Element e = element(entity);
        if (e == null) {
            return;
        }
        float pulse = 0.82F + 0.18F * Mth.sin(age * 0.18F) + 0.06F * tier(entity);
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(EYES));
        // colours above 1.0 wrap around when packed to bytes: clamp
        getParentModel().head.render(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, Math.min(1.0F, e.primaryRed() * pulse),
                Math.min(1.0F, e.primaryGreen() * pulse), Math.min(1.0F, e.primaryBlue() * pulse), 1.0F);
    }
}
