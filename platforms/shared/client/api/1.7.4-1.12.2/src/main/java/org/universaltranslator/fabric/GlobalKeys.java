package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** The keys that work on every screen: screenshots, the full screen and, later, the narrator. */
final class GlobalKeys {
    private GlobalKeys() {
    }

    static void handle(Minecraft client) {
        client.handleGlobalKeys();
    }
}
