package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.domain.DomainEntity;
import com.placeholder.modid.elementalbg.gate.GateStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * 0.26.0: when the camera is inside a Domain the fog takes the realm colour of its element and closes in to the wall,
 * so the inside reads as its own little world. Fades in while the Domain forms and out in its last half second.
 */
@OnlyIn(Dist.CLIENT)
public final class DomainClient {
    private DomainClient() {
    }

    @Nullable
    private static DomainEntity around(Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        for (DomainEntity d : mc.level.getEntitiesOfClass(DomainEntity.class, new AABB(cam, cam).inflate(16.0D))) {
            double r = d.radius();
            if (d.position().distanceToSqr(cam) < r * r) {
                return d;
            }
        }
        return null;
    }

    private static float strength(DomainEntity d, float pt) {
        float form = Mth.clamp(d.getAge(pt) / DomainEntity.FORM, 0.0F, 1.0F);
        return form * Mth.clamp((d.ticksLeft() - pt) / 10.0F, 0.0F, 1.0F);
    }

    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        DomainEntity d = around(event.getCamera().getPosition());
        if (d == null) {
            return;
        }
        float k = strength(d, (float) event.getPartialTick()) * 0.85F;
        int c = GateStyle.sky(d.nature());
        event.setRed(Mth.lerp(k, event.getRed(), ((c >> 16) & 255) / 255.0F * 0.6F));
        event.setGreen(Mth.lerp(k, event.getGreen(), ((c >> 8) & 255) / 255.0F * 0.6F));
        event.setBlue(Mth.lerp(k, event.getBlue(), (c & 255) / 255.0F * 0.6F));
    }

    public static void onRenderFog(ViewportEvent.RenderFog event) {
        DomainEntity d = around(event.getCamera().getPosition());
        if (d == null) {
            return;
        }
        float k = strength(d, (float) event.getPartialTick());
        float far = d.radius() * 2.6F;
        if (event.getFarPlaneDistance() > far) {
            event.setFarPlaneDistance(Mth.lerp(k, event.getFarPlaneDistance(), far));
            event.setNearPlaneDistance(Mth.lerp(k, event.getNearPlaneDistance(), far * 0.25F));
            event.setCanceled(true);
        }
    }
}
