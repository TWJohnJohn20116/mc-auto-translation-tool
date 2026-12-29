package org.universaltranslator.forge;

import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.universaltranslator.fabric.GameClient;

import java.nio.file.Path;

/** Starts {@link GameClient} on NeoForge. */
final class UniversalTranslatorNeoForgeClient extends GameClient {
    UniversalTranslatorNeoForgeClient() {
        super("neoforge");
    }

    @Override
    protected Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> onTick.run());
    }

    @Override
    protected void registerSendMessageHooks() {
        NeoForge.EVENT_BUS.addListener(ClientChatEvent.class, event -> {
            if (!interceptOutgoingMessage(event.getMessage())) {
                event.setCanceled(true);
            }
        });
    }
}
