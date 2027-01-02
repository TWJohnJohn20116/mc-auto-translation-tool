package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;

/** The text beside the pointer. Up to Minecraft 1.11.2 a screen shows it for nobody else. */
final class GameTooltip {
    private GameTooltip() {
    }

    static void show(Screen screen, String text, int mouseX, int mouseY) {
        screen.renderTooltip(text, mouseX, mouseY);
    }
}
