package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;

/** The clipboard, which any screen can reach before Minecraft 1.13. */
final class Clipboard {
    private Clipboard() {
    }

    static String get() {
        return Screen.getClipboard();
    }

    static void set(String text) {
        Screen.setClipboard(text);
    }
}
