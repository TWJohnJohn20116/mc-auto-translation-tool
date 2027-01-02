package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * A text box for one line that casts no shadow.
 *
 * <p>Up to Minecraft 1.21.5 the box itself cannot do without one; see {@link BoxInk}.
 */
class TextBox extends SpokenBox {
    private final boolean clipped;
    private int ink = -1;

    /** @param clipped whether the box never draws outside its bounds */
    TextBox(Font font, Component label, boolean clipped) {
        super(font, label);
        this.clipped = clipped;
    }

    /** Before Minecraft 1.20.2 nothing else can. */
    void resize(int height) {
        this.height = height;
    }

    @Override
    public final void setTextColor(int argb) {
        super.setTextColor(argb);
        ink = argb;
    }

    @Override
    public final void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        drawContent(new GamePainter(pose), () -> super.renderButton(pose, mouseX, mouseY, delta));
    }

    /** @param game draws the box of the game */
    void drawContent(GamePainter painter, Runnable game) {
        int left = WidgetPlace.left(this);
        int top = WidgetPlace.top(this);
        if (clipped) {
            painter.clip(left, top, left + getWidth(), top + getHeight());
        }
        try {
            BoxInk.draw(ink, game);
        } finally {
            if (clipped) {
                painter.unclip();
            }
        }
    }
}
