package org.universaltranslator.fabric;

import net.minecraft.client.gui.chat.NarratorChatListener;

/** Reads a text out, which does nothing while the narrator is off. Up to Minecraft 1.19 the chat does it. */
final class Narration {
    private Narration() {
    }

    static void say(String text) {
        NarratorChatListener.INSTANCE.sayNow(text);
    }
}
