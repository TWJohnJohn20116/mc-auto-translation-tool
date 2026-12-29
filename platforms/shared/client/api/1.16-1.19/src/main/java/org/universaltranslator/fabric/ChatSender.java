package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Sends a chat line as if the player had typed it. Up to Minecraft 1.19 the player does it. */
final class ChatSender {
    private ChatSender() {
    }

    static void send(Minecraft client, String message) {
        if (client.player != null) {
            client.player.chat(message);
        }
    }
}
