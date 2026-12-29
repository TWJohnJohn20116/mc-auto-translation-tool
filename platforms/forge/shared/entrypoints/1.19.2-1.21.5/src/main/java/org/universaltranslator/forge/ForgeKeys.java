package org.universaltranslator.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers the keys with the event Forge has for it since Minecraft 1.19. */
@Mod.EventBusSubscriber(
        modid = UniversalTranslatorForgeMod.MOD_ID,
        value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ForgeKeys {
    private ForgeKeys() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        UniversalTranslatorForgeClient.client().keys().forEach(event::register);
    }
}
