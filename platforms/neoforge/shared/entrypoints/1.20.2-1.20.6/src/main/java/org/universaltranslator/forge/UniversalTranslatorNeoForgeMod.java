package org.universaltranslator.forge;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/** These versions cannot limit a mod class to the client, so it looks at the side itself. */
@Mod(UniversalTranslatorNeoForgeMod.MOD_ID)
public final class UniversalTranslatorNeoForgeMod {
    public static final String MOD_ID = "universal_translator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public UniversalTranslatorNeoForgeMod(IEventBus modEventBus) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            UniversalTranslatorNeoForgeClient.register(modEventBus);
        }
        LOGGER.info("MC Auto Translation Tool NeoForge bootstrap loaded");
    }
}
