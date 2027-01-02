package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/** The window of the game, a bare field up to Minecraft 1.14.4. */
final class GameWindow {
    private GameWindow() {
    }

    static Window of(Minecraft client) {
        return client.window;
    }
}
