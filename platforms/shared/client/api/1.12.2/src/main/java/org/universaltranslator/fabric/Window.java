package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** What the shared sources ask the window for. Minecraft 1.12.2 has no class for it and works the scale out each time. */
final class Window {
    private final Minecraft client;
    private final ScaledResolution scaled;

    Window(Minecraft client) {
        this.client = client;
        this.scaled = new ScaledResolution(client);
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
