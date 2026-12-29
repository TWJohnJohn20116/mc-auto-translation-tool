package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The drawing calls of the game under names that do not depend on its version.
 *
 * <p>Up to Minecraft 1.21.5 the interface is drawn with a three-dimensional pose and sorted by depth.
 */
public final class GamePainter {
    /** Nearer than everything the HUD draws, whose parts are 200 apart. */
    private static final float ON_TOP = 9_000.0F;

    final GuiGraphics graphics;
    /** Layers begun so far, each one step nearer than the last. */
    private int depth;
    private final Deque<Integer> depths = new ArrayDeque<Integer>();

    public GamePainter(GuiGraphics graphics) {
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
        // The font takes a colour without alpha for an opaque one.
        if ((argb >>> 24) > 3) {
            graphics.drawString(font, value, x, y, argb, false);
        }
    }

    void centeredText(Font font, Component value, int x, int y, int argb) {
        graphics.drawCenteredString(font, value, x, y, argb);
    }

    void push() {
        depths.push(depth);
        graphics.pose().pushPose();
    }

    /** Forgets every change of the place and the scale since {@link #push}, but not the layers begun. */
    void pop() {
        graphics.pose().popPose();
        graphics.pose().translate(0.0F, 0.0F, depth - depths.pop());
    }

    void translate(float x, float y) {
        graphics.pose().translate(x, y, 0.0F);
    }

    void scale(float x, float y) {
        graphics.pose().scale(x, y, 1.0F);
    }

    void clip(int left, int top, int right, int bottom) {
        graphics.enableScissor(left, top, right, bottom);
    }

    void unclip() {
        graphics.disableScissor();
    }

    /** Whatever is drawn from now on covers what has been drawn before. */
    void layer() {
        depth++;
        graphics.pose().translate(0.0F, 0.0F, 1.0F);
    }

    /** Draws in front of the rest of the HUD. */
    void onTop(Runnable drawing) {
        at(ON_TOP, drawing);
    }

    /** Draws at {@code nearness} and leaves the pose as it was, whatever layers {@code drawing} begins. */
    void at(float nearness, Runnable drawing) {
        int before = depth;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, nearness);
            DrawBatch.run(graphics, drawing);
        } finally {
            graphics.pose().popPose();
            depth = before;
        }
    }
}
