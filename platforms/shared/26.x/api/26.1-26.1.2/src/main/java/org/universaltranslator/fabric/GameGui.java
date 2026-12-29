package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Where this version keeps the open screen, the chat and the line above the hotbar.
 *
 * <p>26.1 through 26.1.2 keep the open screen in {@link Minecraft} and the chat in {@code Gui}.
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
}
