package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * The drawing calls of the game under names that do not depend on its version.
 *
 * <p>Minecraft 26.1 renamed the graphics and the calls that draw text.
 */
public final class GamePainter {
    final GuiGraphicsExtractor graphics;

    public GamePainter(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    int width() {
        return graphics.guiWidth();
    }

    int height() {
        return graphics.guiHeight();
    }

    void fill(int left, int top, int right, int bottom, int argb) {
        graphics.fill(left, top, right, bottom, argb);
    }

    void text(Font font, String value, int x, int y, int argb) {
        graphics.text(font, value, x, y, argb, false);
    }

    void centeredText(Font font, Component value, int x, int y, int argb) {
        graphics.centeredText(font, value, x, y, argb);
    }

    void push() {
        graphics.pose().pushMatrix();
    }

    /** Forgets every change of the place and the scale since {@link #push}, but not the layers begun. */
    void pop() {
        graphics.pose().popMatrix();
    }

    void translate(float x, float y) {
        graphics.pose().translate(x, y);
    }

    void scale(float x, float y) {
        graphics.pose().scale(x, y);
    }

    void clip(int left, int top, int right, int bottom) {
        graphics.enableScissor(left, top, right, bottom);
    }

    void unclip() {
        graphics.disableScissor();
    }

    /** Whatever is drawn from now on covers what has been drawn before. */
    void layer() {
        graphics.nextStratum();
    }

    /** Draws in front of the rest of the HUD, which was drawn before and is covered anyway. */
    void onTop(Runnable drawing) {
        drawing.run();
    }
}
