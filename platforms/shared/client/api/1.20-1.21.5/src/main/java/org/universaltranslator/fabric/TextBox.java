package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box for one line that casts no shadow.
 *
 * <p>Up to Minecraft 1.21.5 the box itself cannot do without one; see {@link BoxInk}.
 */
class TextBox extends EditBox {
    private final boolean clipped;
    private int ink = -1;

    /** @param clipped whether the box never draws outside its bounds */
    TextBox(Font font, Component label, boolean clipped) {
        super(font, 0, 0, 10, 10, label);
        this.clipped = clipped;
    }

    /** For Minecraft 1.20.1, where nothing else can. */
    void resize(int height) {
        this.height = height;
    }

    @Override
    public final void setTextColor(int argb) {
        super.setTextColor(argb);
        ink = argb;
    }

    @Override
    public final void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (clipped) {
            graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        }
        try {
            BoxInk.draw(ink, () -> super.renderWidget(graphics, mouseX, mouseY, delta));
        } finally {
            if (clipped) {
                graphics.disableScissor();
            }
        }
    }
}
