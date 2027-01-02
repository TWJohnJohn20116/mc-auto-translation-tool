package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/**
 * Where this version keeps the open screen, the chat and the line above the hotbar.
 *
 * <p>Up to 26.1.2 the client itself keeps the open screen, and {@code Gui} the rest.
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
        client.gui.getChat().addClientSystemMessage(line);
    }

    static void setOverlay(Minecraft client, Component line) {
        client.gui.setOverlayMessage(line, false);
    }

    /** Whether a row the chat keeps is the last one of its message. */
    static boolean endsMessage(Object row) {
        return ((GuiMessage.Line) row).endOfEntry();
    }
}
