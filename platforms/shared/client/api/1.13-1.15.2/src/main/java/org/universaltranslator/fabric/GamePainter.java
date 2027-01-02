package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The drawing calls of the game under names that do not depend on its version.
 *
 * <p>Before Minecraft 1.16 the game has no pose and moves OpenGL itself. Doing that for every rounded corner would send
 * each of them by itself, so the place is kept here, and OpenGL moves only for what the game draws.
 */
public final class GamePainter {
    /** Nearer than the items of the hotbar, and what the game itself uses for tooltips. */
    private static final float ON_TOP = 400.0F;

    /** Rectangles that have not been drawn yet, or null. */
    private BufferBuilder pending;
    private float x;
    private float y;
    private float z;
    private float scaleX = 1.0F;
    private float scaleY = 1.0F;
    private final Deque<float[]> places = new ArrayDeque<float[]>();

    private static Window window() {
        return GameWindow.of(Minecraft.getInstance());
    }

    int width() {
        return window().getGuiScaledWidth();
    }

    int height() {
        return window().getGuiScaledHeight();
    }

    void fill(int left, int top, int right, int bottom, int argb) {
        if (left >= right || top >= bottom || argb >>> 24 == 0) {
            return;
        }
        if (pending == null) {
            pending = Quads.begin();
        }
        corner(left, bottom, argb);
        corner(right, bottom, argb);
        corner(right, top, argb);
        corner(left, top, argb);
    }

    private void corner(int left, int top, int argb) {
        pending.vertex(x + left * scaleX, y + top * scaleY, z)
                .color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).endVertex();
    }

    /** Draws the collected rectangles; has to come before anything the game draws by itself. */
    void flush() {
        if (pending != null) {
            pending = null;
            Quads.end();
        }
    }

    /** Lets the game draw at the current place. */
    void game(Runnable drawing) {
        flush();
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, z);
            GL11.glScalef(scaleX, scaleY, 1.0F);
            drawing.run();
        } finally {
            GL11.glPopMatrix();
        }
    }

    void text(Font font, String value, int left, int top, int argb) {
        // The font takes a colour without alpha for an opaque one.
        if ((argb >>> 24) > 3) {
            game(() -> font.draw(value, left, top, argb));
        }
    }

    void centeredText(Font font, Component value, int center, int top, int argb) {
        String line = value.getColoredString();
        game(() -> font.drawShadow(line, center - font.width(line) / 2, top, argb));
    }

    void push() {
        places.push(new float[]{x, y, scaleX, scaleY});
    }

    /** Forgets every change of the place and the scale since {@link #push}, but not the layers begun. */
    void pop() {
        float[] place = places.pop();
        x = place[0];
        y = place[1];
        scaleX = place[2];
        scaleY = place[3];
    }

    void translate(float right, float down) {
        x += right * scaleX;
        y += down * scaleY;
    }

    void scale(float horizontally, float vertically) {
        scaleX *= horizontally;
        scaleY *= vertically;
    }

    /** Limits drawing to an area of the screen, whatever the place is. */
    void clip(int left, int top, int right, int bottom) {
        flush();
        ScreenClip.push(left, top, right, bottom);
    }

    void unclip() {
        flush();
        ScreenClip.pop();
    }

    /** Whatever is drawn from now on covers what has been drawn before. */
    void layer() {
        z += 1.0F;
    }

    /** Draws in front of the rest of the HUD. */
    void onTop(Runnable drawing) {
        at(ON_TOP, drawing);
    }

    /** Draws at {@code nearness} and comes back from there, whatever layers {@code drawing} begins. */
    void at(float nearness, Runnable drawing) {
        float before = z;
        push();
        try {
            z += nearness;
            drawing.run();
        } finally {
            flush();
            pop();
            z = before;
        }
    }
}
