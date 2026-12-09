package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.gate.GateRealm;
import com.placeholder.modid.elementalbg.gate.GateStyle;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.event.TickEvent;

import javax.annotation.Nullable;

/**
 * 0.25.0 client side of the gate realm: the sky and fog take the colour of the island's element (no sun, moon, stars
 * or clouds) and the element's weather drifts around the player (rain, snow, embers, leaves, motes...), at most 3
 * particles a tick. The element arrives with {@code RealmEnvPacket} on entering.
 */
@OnlyIn(Dist.CLIENT)
public final class GateRealmClient {
    private static int element = -1;

    private GateRealmClient() {
    }

    public static void set(int elementIndex) {
        element = elementIndex;
    }

    @Nullable
    private static ElementNature nature() {
        Minecraft mc = Minecraft.getInstance();
        if (element < 0 || mc.level == null || mc.level.dimension() != GateRealm.KEY) {
            return null;
        }
        Element e = ElementRegistry.byIndex(element);
        return e == null ? null : ElementNature.of(e.getId());
    }

    public static void onRegisterEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ElementalBG.id("gate_realm"), new Effects());
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        ElementNature n = nature();
        Player p = mc.player;
        ClientLevel level = mc.level;
        if (n == null || p == null || level == null) {
            return;
        }
        RandomSource r = level.random;
        boolean falls = GateStyle.falls(n);
        for (int i = 0; i < 3; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5D) * 22.0D;
            double z = p.getZ() + (r.nextDouble() - 0.5D) * 22.0D;
            double y = falls ? p.getY() + 6.0D + r.nextDouble() * 6.0D : p.getY() - 1.0D + r.nextDouble() * 4.0D;
            level.addParticle(GateStyle.particle(n, r), x, y, z, (r.nextDouble() - 0.5D) * 0.02D,
                    falls ? -0.15D : 0.03D, (r.nextDouble() - 0.5D) * 0.02D);
        }
    }

    /** Flat coloured sky: fog and clear colour come from the element (the vanilla sky is not drawn). */
    static final class Effects extends DimensionSpecialEffects {
        Effects() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
            ElementNature n = nature();
            if (n == null) {
                return fog;
            }
            int c = GateStyle.sky(n);
            return new Vec3(((c >> 16) & 255) / 255.0D, ((c >> 8) & 255) / 255.0D, (c & 255) / 255.0D);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean renderClouds(ClientLevel level, int ticks, float partialTick, com.mojang.blaze3d.vertex.PoseStack pose,
                                    double camX, double camY, double camZ, org.joml.Matrix4f projection) {
            return true;
        }
    }
}
