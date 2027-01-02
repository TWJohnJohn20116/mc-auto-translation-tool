package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Where this version keeps the open screen, the chat and the line above the hotbar.
 *
 * <p>Up to Minecraft 1.7.10 the line above the hotbar is a string, as is every line of the chat.
 */
final class GameGui {
    private GameGui() {
    }

    static void open(Minecraft client, Screen screen) {
        client.setScreen(screen);
    }

    static Screen currentScreen(Minecraft client) {
        return client == null ? null : client.screen;
    }

    static void addChatLine(Minecraft client, Component line) {
        client.gui.getChat().addMessage(line);
    }

    static void setOverlay(Minecraft client, Component line) {
        client.gui.setOverlayMessage(ColoredText.codes(line), false);
    }

    /** Whether a row the chat keeps is the last one of its message. */
    static boolean endsMessage(Object row) {
        return ChatMessages.isLastLine(((KeptRow) row).universalTranslator$line());
    }
}
