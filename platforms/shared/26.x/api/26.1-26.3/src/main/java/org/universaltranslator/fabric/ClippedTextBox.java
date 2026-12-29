package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box that never draws outside its bounds.
 *
 * <p>Up to Minecraft 26.3 every drawing method receives the pointer and the partial tick.
 */
abstract class ClippedTextBox extends EditBox {
    ClippedTextBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label);
    }

    @Override
    public final void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        try {
            super.extractWidgetRenderState(graphics, mouseX, mouseY, delta);
        } finally {
            graphics.disableScissor();
        }
    }
}
