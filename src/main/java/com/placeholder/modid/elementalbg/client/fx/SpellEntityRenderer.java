package com.placeholder.modid.elementalbg.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.placeholder.modid.elementalbg.entity.AbstractSpellEntity;
import com.placeholder.modid.elementalbg.entity.SpellConstructEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renderer of all four spell entities. It draws nothing itself: an entity that passed frustum
 * culling is queued and painted by {@link VfxManager} in the single batched VFX pass. The only
 * real model drawn here is the decoy / illusion clone, which reuses the caster's own player model
 * (the "3D body" of the clone, no extra model files).
 */
@OnlyIn(Dist.CLIENT)
public class SpellEntityRenderer<T extends AbstractSpellEntity> extends EntityRenderer<T> {

    public SpellEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // 0.15.0: the VFX are picked and drawn by VfxManager (its own culling); only decoy clones render here
        if (entity instanceof SpellConstructEntity construct && construct.isDecoyLike()) {
            renderClones(construct, partialTick, poseStack, buffers, light);
        }
    }

    private void renderClones(SpellConstructEntity construct, float partialTick, PoseStack poseStack,
                              MultiBufferSource buffers, int light) {
        Entity owner = construct.getOwnerEntity();
        if (!(owner instanceof AbstractClientPlayer player)) {
            return;
        }
        // fade in / out by skipping the model in the first and last few ticks (sparkle covers it)
        int age = construct.tickCount;
        if (age < 3 || age > construct.getLifetime() - 2) {
            return;
        }
        double ex = Mth.lerp(partialTick, construct.xo, construct.getX());
        double ey = Mth.lerp(partialTick, construct.yo, construct.getY());
        double ez = Mth.lerp(partialTick, construct.zo, construct.getZ());
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super AbstractClientPlayer> renderer = dispatcher.getRenderer(player);
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        for (int c = 0; c < construct.getCloneCount(); c++) {
            Vec3 p = construct.clonePos(c);
            poseStack.pushPose();
            poseStack.translate(p.x - ex, p.y - ey, p.z - ez);
            renderer.render(player, bodyYaw, partialTick, poseStack, buffers, light);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return McVfxSink.ATLAS;
    }
}
