package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** How much larger than its pixels the interface is drawn. Up to Minecraft 1.8.1 this has to be told the size. */
final class WindowScale {
    private WindowScale() {
    }

    static ScaledResolution of(Minecraft client) {
        return new ScaledResolution(client, client.displayWidth, client.displayHeight);
    }
}
