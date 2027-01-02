package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

/** The keys that work on every screen. Up to Minecraft 1.7.2 the full screen is the only one a screen has to see to. */
final class GlobalKeys {
    private GlobalKeys() {
    }

    static void handle(Minecraft client) {
        if (Keyboard.getEventKeyState() && Keyboard.getEventKey() == Keyboard.KEY_F11) {
            client.toggleFullscreen();
        }
    }
}
