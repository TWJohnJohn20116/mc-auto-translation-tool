package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Where this version keeps the open screen, the chat and the line above the hotbar.
 *
 * <p>Up to Minecraft 1.5.2 the line above the hotbar is only there for the music.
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
        client.gui.getChat().addMessage(ColoredText.codes(line));
    }

    static void setOverlay(Minecraft client, Component line) {
        ((OverlayLine) client.gui).universalTranslator$show(ColoredText.codes(line));
    }

    /** Whether a row the chat keeps is the last one of its message. */
    static boolean endsMessage(Object row) {
        return ChatMessages.isLastLine(((KeptRow) row).universalTranslator$line());
    }
}
