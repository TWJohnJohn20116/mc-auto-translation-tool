package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Sends a chat line as if the player had typed it. */
final class ChatSender {
    private ChatSender() {
    }

    static void send(Minecraft client, String message) {
        client.getConnection().sendChat(message);
    }
}
