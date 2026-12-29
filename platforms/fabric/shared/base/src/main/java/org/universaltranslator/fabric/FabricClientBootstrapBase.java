package org.universaltranslator.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/**
 * {@link ClientBootstrap} as a Fabric entry point.
 *
 * <p>A subclass is held by a {@code ClientModInitializer}, whose {@code onInitializeClient()} and public
 * statics forward to that one instance.
 */
public abstract class FabricClientBootstrapBase extends ClientBootstrap implements ClientModInitializer {
    protected FabricClientBootstrapBase() {
    }

    @Override
    public final void onInitializeClient() {
        initializeClient();
    }

    @Override
    protected final Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
