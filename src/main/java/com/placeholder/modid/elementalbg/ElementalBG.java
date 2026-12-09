package com.placeholder.modid.elementalbg;

import com.mojang.logging.LogUtils;
import com.placeholder.modid.elementalbg.network.ElementalBGNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Standalone entry point. When this module is merged into another mod, delete the
 * {@link Mod} annotation (or this whole class), change {@link #MODID} to the host mod id and call
 * {@link ElementalBGModule#bootstrap(IEventBus)} plus {@link ElementalBGModule#registerNetwork}
 * from the host mod constructor.
 */
@Mod(ElementalBG.MODID)
public final class ElementalBG {
    public static final String MODID = "elementalbg";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ElementalBG() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ElementalBGModule.bootstrap(modEventBus);
        int nextId = ElementalBGModule.registerNetwork(ElementalBGNetwork.createStandaloneChannel(), 0);
        LOGGER.debug("ElementalMine registered packets 0..{}", nextId - 1);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
