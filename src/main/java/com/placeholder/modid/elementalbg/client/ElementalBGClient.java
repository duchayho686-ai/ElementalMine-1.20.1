package com.placeholder.modid.elementalbg.client;

import com.placeholder.modid.elementalbg.client.fx.BeastRenderer;
import com.placeholder.modid.elementalbg.client.fx.CasterPoses;
import com.placeholder.modid.elementalbg.client.fx.SpellEntityRenderer;
import com.placeholder.modid.elementalbg.client.fx.VfxDemo;
import com.placeholder.modid.elementalbg.client.fx.VfxManager;
import com.placeholder.modid.elementalbg.client.hud.CombatHud;
import com.placeholder.modid.elementalbg.client.hud.ManaHud;
import com.placeholder.modid.elementalbg.client.hud.SkillHud;
import com.placeholder.modid.elementalbg.client.render.ElementSparkParticle;
import com.placeholder.modid.elementalbg.client.staff.StaffFxManager;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import com.placeholder.modid.elementalbg.entity.SpellVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Client-only bootstrap. Loaded exclusively through DistExecutor on the physical client.
 */
@OnlyIn(Dist.CLIENT)
public final class ElementalBGClient {

    private ElementalBGClient() {
    }

    public static void init(IEventBus modEventBus) {
        ElementalBGClientConfig.register();
        modEventBus.addListener(ElementalBGClient::onRegisterParticles);
        modEventBus.addListener(ElementalBGClient::onRegisterRenderers);
        modEventBus.addListener(ElementalBGClient::onAddLayers);
        modEventBus.addListener(com.placeholder.modid.elementalbg.client.fx.GateRealmClient::onRegisterEffects);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.fx.GateRealmClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.fx.DomainClient::onFogColor);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.fx.DomainClient::onRenderFog);
        modEventBus.addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.Item e) -> e.register((stack, tint) -> {
            var element = com.placeholder.modid.elementalbg.explore.ElementCoreItem.element(stack);
            return tint == 1 && element != null ? element.getPrimaryColor() : -1;
        }, ElementalBGRegistries.ELEMENT_CORE.get()));
        modEventBus.addListener(ElementalBGClient::onRegisterOverlays);
        modEventBus.addListener(ModKeys::onRegisterKeys);
        MinecraftForge.EVENT_BUS.addListener(ElementalBGClient::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(StaffFxManager::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(StaffFxManager::onRenderLevel);
        MinecraftForge.EVENT_BUS.addListener(ElementalBGClient::onLoggingOut);
        MinecraftForge.EVENT_BUS.addListener(ElementalBGClient::onRenderOverlayPre);
        MinecraftForge.EVENT_BUS.addListener(VfxManager::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.fx.AwakenLookFx::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.fx.ReactionLabels::onRenderLevel);
        MinecraftForge.EVENT_BUS.addListener(VfxManager::onRenderLevel);
        MinecraftForge.EVENT_BUS.addListener(CasterPoses::onRenderPlayer);
        MinecraftForge.EVENT_BUS.addListener(CasterPoses::onRenderTick);
        MinecraftForge.EVENT_BUS.addListener(CombatHands::onMouseScroll);
        MinecraftForge.EVENT_BUS.addListener(CombatHands::onInteractionKey);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.client.hud.MindEffectsHud::onMovementInput);
        CasterPoses.init();
        VfxDemo.init();
    }

    private static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ElementalBGRegistries.ELEMENT_SPARK.get(), ElementSparkParticle.Provider::new);
        event.registerSpriteSet(ElementalBGRegistries.ELEMENT_GLOW.get(), ElementSparkParticle.Provider::new);
        event.registerSpriteSet(ElementalBGRegistries.ELEMENT_RING.get(), ElementSparkParticle.Provider::new);
    }

    /** Phase 5: spell entities are queued by one renderer and painted in the batched VFX pass. */
    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ElementalBGRegistries.SPELL_PROJECTILE.get(), BeastRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.SPELL_BEAM.get(), SpellEntityRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.SPELL_ZONE.get(), SpellEntityRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.SPELL_CONSTRUCT.get(), SpellEntityRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.SPELL_SUMMON.get(), SpellEntityRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.GUARDIAN.get(),
                com.placeholder.modid.elementalbg.client.render.GuardianRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.ELEMENT_SHADOW.get(),
                com.placeholder.modid.elementalbg.client.render.ElementShadowRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.ELEMENT_GATE.get(),
                com.placeholder.modid.elementalbg.client.render.ElementGateRenderer::new);
        event.registerEntityRenderer(ElementalBGRegistries.DOMAIN.get(),
                com.placeholder.modid.elementalbg.client.render.DomainRenderer::new);
    }

    /** 0.24.0: awakening eyes on both player models. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer renderer) {
                renderer.addLayer(new com.placeholder.modid.elementalbg.client.render.AwakenEyesLayer(renderer));
            }
        }
    }

    private static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "mana_bar",
                (gui, graphics, partialTick, width, height) -> ManaHud.render(graphics, width, height));
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "skill_hud",
                (gui, graphics, partialTick, width, height) -> SkillHud.render(graphics, width, height));
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "combat_hud",
                (gui, graphics, partialTick, width, height) ->
                        com.placeholder.modid.elementalbg.client.hud.SkillBar.render(gui, graphics, partialTick, width, height));
        // 0.22.0: Ultimate darkening and the Ultra banner sit over everything
        event.registerAboveAll("cinematic",
                (gui, graphics, partialTick, width, height) ->
                        com.placeholder.modid.elementalbg.client.hud.CinematicHud.render(graphics, partialTick, width, height));
        // 0.12.0: under every HUD element except chat / titles, so the white-out still hides the world
        event.registerBelow(VanillaGuiOverlay.CROSSHAIR.id(), "mind_effects",
                (gui, graphics, partialTick, width, height) ->
                        com.placeholder.modid.elementalbg.client.hud.MindEffectsHud.render(graphics, width, height));
    }

    /** In combat mode the 5-spell bar takes the hotbar's place (keys 1-5 cast instead of switching items). */
    private static void onRenderOverlayPre(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()) && CombatHud.replacesHotbar()) {
            event.setCanceled(true);
        }
        // 0.22.0: the horizontal combat HUD sits where the experience bar was
        if ((event.getOverlay().id().equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())
                || event.getOverlay().id().equals(VanillaGuiOverlay.JUMP_BAR.id()))
                && CombatHud.replacesHotbar() && ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_LAYOUT,
                ElementalBGClientConfig.Layout.HORIZONTAL) == ElementalBGClientConfig.Layout.HORIZONTAL) {
            event.setCanceled(true);
        }
    }

    /** VFX lifetimes and budgets are counted in client ticks, never in frames (Dynamic FPS safe). */
    private static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            ClientInputHandler.onClientTickStart();
            return;
        }
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer != null) {
            SpellVisuals.beginTick(viewer.getX(), viewer.getEyeY(), viewer.getZ());
        }
        ClientPacketHandlers.onClientTick();
        ClientSpellFx.onClientTick();
        ClientInputHandler.onClientTick();
        com.placeholder.modid.elementalbg.client.hud.HudFx.tick();
        com.placeholder.modid.elementalbg.client.hud.CinematicHud.tick();
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPacketHandlers.clear();
        ClientSpellFx.clear();
        SpellVisuals.reset();
        StaffFxManager.clear();
        VfxManager.clear();
        SkillHud.invalidate();
        CombatHud.invalidate();
        ClientInputHandler.reset();
        com.placeholder.modid.elementalbg.client.hud.HudFx.reset();
        com.placeholder.modid.elementalbg.client.hud.CinematicHud.clear();
    }
}
