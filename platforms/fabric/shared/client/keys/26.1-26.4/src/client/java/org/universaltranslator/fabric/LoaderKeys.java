package org.universaltranslator.fabric;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** Registers a key with Fabric API, which renamed this helper in 26.1. */
final class LoaderKeys {
    private LoaderKeys() {
    }

    static void register(KeyMapping key) {
        KeyMappingHelper.registerKeyMapping(key);
    }
}
