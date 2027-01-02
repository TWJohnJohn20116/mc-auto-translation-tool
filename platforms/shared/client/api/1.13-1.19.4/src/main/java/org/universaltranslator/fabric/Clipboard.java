package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** The clipboard, which belongs to the keyboard since Minecraft 1.13. */
final class Clipboard {
    private Clipboard() {
    }

    static String get() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    static void set(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }
}
