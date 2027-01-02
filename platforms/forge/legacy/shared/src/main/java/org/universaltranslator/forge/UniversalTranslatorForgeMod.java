package org.universaltranslator.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(
        modid = UniversalTranslatorForgeMod.MOD_ID,
        name = "MC Auto Translation Tool",
        // Empty, so that Forge takes the version from mcmod.info.
        version = "",
        clientSideOnly = true,
        acceptableRemoteVersions = "*")
public final class UniversalTranslatorForgeMod {
    public static final String MOD_ID = "universal_translator";

    @Mod.EventHandler
    public void preInitialize(FMLPreInitializationEvent event) {
        UniversalTranslatorForgeClient.launch();
    }
}
