package org.universaltranslator.fabric;

import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.PlainTextContents;

/** Tells written-out text from text the game looks up. Minecraft 1.20.3 renamed the class. */
final class LiteralText {
    private LiteralText() {
    }

    /** @return the text, or null for contents of another kind */
    static String of(ComponentContents contents) {
        return contents instanceof PlainTextContents ? ((PlainTextContents) contents).text() : null;
    }
}
