package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/** The window of the game. */
final class GameWindow {
    private GameWindow() {
    }

    static Window of(Minecraft client) {
        return client.getWindow();
    }
}
