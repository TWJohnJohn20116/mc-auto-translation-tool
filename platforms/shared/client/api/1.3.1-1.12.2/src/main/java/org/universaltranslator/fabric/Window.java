package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** What the shared sources ask the window for. Before Minecraft 1.13 no class has it, and the game works the scale out each time. */
final class Window {
    private final Minecraft client;
    private final ScaledResolution scaled;

    Window(Minecraft client) {
        this.client = client;
        this.scaled = WindowScale.of(client);
    }

    int getGuiScaledWidth() {
        return scaled.getScaledWidth();
    }

    int getGuiScaledHeight() {
        return scaled.getScaledHeight();
    }

    double getGuiScale() {
        return scaled.getScaleFactor();
    }

    /** Height in pixels of the display. */
    int getHeight() {
        return client.displayHeight;
    }
}
