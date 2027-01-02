package org.universaltranslator.forge;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.universaltranslator.fabric.GameClient;

import java.nio.file.Path;

/**
 * Starts {@link GameClient} on NeoForge.
 *
 * <p>Every listener names its event class: the overloads that infer it from the lambda, or take the class
 * alone, are not in every version of the event bus this is compiled against.
 */
final class UniversalTranslatorNeoForgeClient extends GameClient {
    private UniversalTranslatorNeoForgeClient() {
        super("neoforge");
    }

    /** Kept out of the mod class, which a dedicated server loads too in some versions. */
    static void register(IEventBus modEventBus) {
        GameClient client = new UniversalTranslatorNeoForgeClient();
        modEventBus.addListener(EventPriority.NORMAL, false, RegisterKeyMappingsEvent.class,
                event -> client.keys().forEach(event::register));
        modEventBus.addListener(EventPriority.NORMAL, false, FMLClientSetupEvent.class,
                event -> event.enqueueWork(client::start));
    }

    @Override
    protected Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        ClientTicks.onEnd(onTick);
    }

    @Override
    protected void registerSendMessageHooks() {
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ClientChatEvent.class, event -> {
            if (!interceptOutgoingMessage(event.getMessage())) {
                event.setCanceled(true);
            }
        });
    }
}
