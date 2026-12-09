package com.placeholder.modid.elementalbg;

import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionEvents;
import com.placeholder.modid.elementalbg.client.ElementalBGClient;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.SpellCombatEvents;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import com.placeholder.modid.elementalbg.spell.data.SpellData;
import com.placeholder.modid.elementalbg.spell.terrain.TerrainManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Single wiring point of the module. Everything is registered explicitly (no
 * {@code @EventBusSubscriber} scanning) so the module can live inside any host mod.
 */
public final class ElementalBGModule {
    private static boolean bootstrapped;

    private ElementalBGModule() {
    }

    public static void bootstrap(IEventBus modEventBus) {
        if (bootstrapped) {
            throw new IllegalStateException("ElementalBG module bootstrapped twice");
        }
        bootstrapped = true;

        ElementalBGConfig.register();
        ElementRegistry.bootstrap();
        SpellData.registerAll();
        SpellRegistry.bootstrap();
        ElementalBGRegistries.register(modEventBus);

        modEventBus.addListener(ElementalProgressionCapability::onRegisterCapabilities);
        MinecraftForge.EVENT_BUS.register(ElementalProgressionEvents.class);
        MinecraftForge.EVENT_BUS.register(SpellCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.spell.SpellHitFeed.class);
        MinecraftForge.EVENT_BUS.register(TerrainManager.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.spell.Aftermath.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.spell.WorldReactions.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.spell.CombatFlair.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.trial.AwakeningTrial.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.trial.AwakenLooks.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.gate.GateScheduler.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.gate.GateDuel.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.gate.GateRealm.class);
        MinecraftForge.EVENT_BUS.register(com.placeholder.modid.elementalbg.domain.DomainSkill.class);
        MinecraftForge.EVENT_BUS.addListener(com.placeholder.modid.elementalbg.command.EbgCommand::onRegisterCommands);
        com.placeholder.modid.elementalbg.spell.ElmGameRules.init();

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ElementalBGClient.init(modEventBus));
    }

    /**
     * Registers all packets of this module on the given channel.
     *
     * @return the next free packet id for the host mod
     */
    public static int registerNetwork(SimpleChannel channel, int startId) {
        return ElementalBGNetwork.registerPackets(channel, startId);
    }
}
