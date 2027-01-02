package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box for one line that casts no shadow.
 *
 * <p>From Minecraft 1.21.6 on the box can do without one by itself.
 */
class TextBox extends EditBox {
    private final boolean clipped;

    /** @param clipped whether the box never draws outside its bounds */
    TextBox(Font font, Component label, boolean clipped) {
        super(font, 0, 0, 10, 10, label);
        this.clipped = clipped;
        setTextShadow(false);
    }

    @Override
    public final void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!clipped) {
            super.renderWidget(graphics, mouseX, mouseY, delta);
            return;
        }
        graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        try {
            super.renderWidget(graphics, mouseX, mouseY, delta);
        } finally {
            graphics.disableScissor();
        }
    }
}
