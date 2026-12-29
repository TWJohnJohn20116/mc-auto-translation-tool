package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box that never draws outside its bounds.
 *
 * <p>Minecraft 26.4 dropped the pointer and the partial tick from every drawing method.
 */
abstract class ClippedTextBox extends EditBox {
    ClippedTextBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label);
    }

    @Override
    public final void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        try {
            super.extractWidgetRenderState(graphics);
        } finally {
            graphics.disableScissor();
        }
    }
}
