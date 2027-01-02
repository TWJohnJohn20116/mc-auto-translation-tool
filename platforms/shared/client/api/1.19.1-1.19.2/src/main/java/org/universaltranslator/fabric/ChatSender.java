package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Sends a chat line as if the player had typed it. Minecraft 1.19.1 and 1.19.2 ask for a preview as well. */
final class ChatSender {
    private ChatSender() {
    }

    static void send(Minecraft client, String message) {
        if (client.player != null) {
            client.player.chatSigned(message, null);
        }
    }
}
