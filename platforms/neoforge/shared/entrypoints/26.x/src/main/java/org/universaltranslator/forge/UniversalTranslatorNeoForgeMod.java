package org.universaltranslator.forge;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.slf4j.Logger;
import org.universaltranslator.fabric.GameClient;

@Mod(value = UniversalTranslatorNeoForgeMod.MOD_ID, dist = Dist.CLIENT)
public final class UniversalTranslatorNeoForgeMod {
    public static final String MOD_ID = "universal_translator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public UniversalTranslatorNeoForgeMod(IEventBus modEventBus) {
        GameClient client = new UniversalTranslatorNeoForgeClient();
        modEventBus.addListener(RegisterKeyMappingsEvent.class, event -> client.keys().forEach(event::register));
        modEventBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(client::start));
        LOGGER.info("MC Auto Translation Tool NeoForge bootstrap loaded");
    }
}
