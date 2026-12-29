package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphics;

/** Collects what is drawn. Up to Minecraft 1.21.1 every rectangle is sent to the graphics card by itself. */
final class DrawBatch {
    private DrawBatch() {
    }

    /** Must not be nested: the inner one would end the outer one. */
    static void run(GuiGraphics graphics, Runnable drawing) {
        graphics.drawManaged(drawing);
    }
}
