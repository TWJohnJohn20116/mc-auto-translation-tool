package org.universaltranslator.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** Starts {@link GameClient} on Fabric. */
public final class UniversalTranslatorFabricClient extends GameClient implements ClientModInitializer {
    public UniversalTranslatorFabricClient() {
        super("fabric");
    }

    @Override
    public void onInitializeClient() {
        keys().forEach(LoaderKeys::register);
        start();
    }

    @Override
    protected Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    protected void registerTickHook(Runnable onTick) {
        LoaderEvents.onTick(onTick);
    }

    @Override
    protected void registerStopHook(Runnable onStop) {
        if (!LoaderEvents.onStop(onStop)) {
            super.registerStopHook(onStop);
        }
    }

    @Override
    protected void registerSendMessageHooks() {
        LoaderEvents.onSend(this::interceptOutgoingMessage, FabricTranslationRuntime::protectOutgoingMessage);
    }
}
