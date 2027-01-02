package org.universaltranslator.fabric;

import net.minecraft.network.chat.FormattedText;

/** Reads a text without its styles. Minecraft 26.4 only reads up to a limit. */
final class PlainText {
    private PlainText() {
    }

    static String of(FormattedText text) {
        return text.getString(Integer.MAX_VALUE);
    }
}
