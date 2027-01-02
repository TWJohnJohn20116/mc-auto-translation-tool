package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** The window of the game; see {@link Window}. */
final class GameWindow {
    private GameWindow() {
    }

    static Window of(Minecraft client) {
        return new Window(client);
    }
}
