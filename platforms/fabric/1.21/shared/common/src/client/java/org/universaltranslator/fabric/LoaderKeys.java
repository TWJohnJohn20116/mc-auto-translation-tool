package org.universaltranslator.fabric;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

/** Registers a key with Fabric API, which renamed this helper in 26.1. */
final class LoaderKeys {
    private LoaderKeys() {
    }

    static void register(KeyMapping key) {
        KeyBindingHelper.registerKeyBinding(key);
    }
}
