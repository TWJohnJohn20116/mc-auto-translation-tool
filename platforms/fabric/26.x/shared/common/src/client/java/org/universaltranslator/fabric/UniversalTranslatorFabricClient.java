package org.universaltranslator.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** Starts {@link GameClient} on Fabric. */
public final class UniversalTranslatorFabricClient extends GameClient implements ClientModInitializer {
    public UniversalTranslatorFabricClient() {
        super("fabric");
    }

    @Override
    public void onInitializeClient() {
        keys().forEach(KeyMappingHelper::registerKeyMapping);
        start();
    }

    @Override
    protected Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> onTick.run());
    }

    @Override
    protected void registerStopHook(Runnable onStop) {
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> onStop.run());
    }

    @Override
    protected void registerSendMessageHooks() {
        ClientSendMessageEvents.ALLOW_CHAT.register(this::interceptOutgoingMessage);
        ClientSendMessageEvents.CHAT.register(FabricTranslationRuntime::protectOutgoingMessage);
    }
}
