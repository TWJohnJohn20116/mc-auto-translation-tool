package org.universaltranslator.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.universaltranslator.fabric.GameClient;

import java.nio.file.Path;

/** Starts {@link GameClient} on Forge, with the event bus every version before 1.21.6 has. */
public final class UniversalTranslatorForgeClient extends GameClient {
    private static final GameClient CLIENT = new UniversalTranslatorForgeClient();

    private UniversalTranslatorForgeClient() {
        super("forge");
    }

    @Override
    protected Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        MinecraftForge.EVENT_BUS.addListener(
                EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, event -> {
                    // 1.20.1 has no event of its own for the end of a tick, only this field.
                    if (event.phase == TickEvent.Phase.END) {
                        onTick.run();
                    }
                });
    }

    @Override
    protected void registerSendMessageHooks() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientChatEvent.class, event -> {
            if (!interceptOutgoingMessage(event.getMessage())) {
                event.setCanceled(true);
            }
        });
    }

    @Mod.EventBusSubscriber(
            modid = UniversalTranslatorForgeMod.MOD_ID,
            value = Dist.CLIENT,
            bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            CLIENT.keys().forEach(event::register);
        }

        @SubscribeEvent
        public static void clientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(CLIENT::start);
        }
    }
}
