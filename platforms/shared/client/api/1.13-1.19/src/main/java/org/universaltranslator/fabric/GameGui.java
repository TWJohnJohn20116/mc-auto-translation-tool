package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Where this version keeps the open screen, the chat and the line above the hotbar.
 *
 * <p>Up to Minecraft 1.19 a row of the chat does not know its place, so the text in it is asked.
 * One line per method on purpose: whatever else a class needs belongs in {@code common}.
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
        client.gui.setOverlayMessage(line, false);
    }

    /** Whether a row the chat keeps is the last one of its message. */
    static boolean endsMessage(Object row) {
        return ChatMessages.isLastLine(((GuiMessage) row).getMessage());
    }
}
