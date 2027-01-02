package org.universaltranslator.fabric;

import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.network.chat.ChatType;

/**
 * Reads a text out, which does nothing while the narrator is off.
 *
 * <p>In Minecraft 1.13 the chat does it, and only for messages: this one is a message of the system.
 */
final class Narration {
    private Narration() {
    }

    static void say(String text) {
        NarratorChatListener.INSTANCE.clear();
        NarratorChatListener.INSTANCE.handle(ChatType.SYSTEM, Texts.literal(text));
    }
}
