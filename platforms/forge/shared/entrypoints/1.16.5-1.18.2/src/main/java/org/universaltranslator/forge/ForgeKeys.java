package org.universaltranslator.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Registers the keys while the client starts; Forge has an event for it only since Minecraft 1.19. */
@Mod.EventBusSubscriber(
        modid = UniversalTranslatorForgeMod.MOD_ID,
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeKeys {
    private ForgeKeys() {
    }

    @SubscribeEvent
    public static void registerKeys(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                UniversalTranslatorForgeClient.client().keys().forEach(ClientRegistry::registerKeyBinding));
    }
}
