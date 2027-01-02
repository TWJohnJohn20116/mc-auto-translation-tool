package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphics;

/** Collects what is drawn, which the game does by itself from Minecraft 1.21.2 on. */
final class DrawBatch {
    private DrawBatch() {
    }

    static void run(GuiGraphics graphics, Runnable drawing) {
        drawing.run();
    }
}
