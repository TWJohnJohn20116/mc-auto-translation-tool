package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/** How much larger than its pixels the interface is drawn. Up to Minecraft 1.7.2 this has to be told the options. */
final class WindowScale {
    private WindowScale() {
    }

    static ScaledResolution of(Minecraft client) {
        return new ScaledResolution(client.options, client.displayWidth, client.displayHeight);
    }
}
