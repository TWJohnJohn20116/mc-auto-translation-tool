package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.universaltranslator.core.ui.UiRect;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Cuts drawing off at the edges of an area of the screen.
 *
 * <p>The game does this itself only since Minecraft 1.20, and wraps the calls for it only since 1.16.5, so this asks
 * OpenGL.
 */
final class ScreenClip {
    /** The areas drawing is limited to, the innermost first; every painter of a frame is subject to them. */
    private static final Deque<UiRect> AREAS = new ArrayDeque<UiRect>();

    private ScreenClip() {
    }

    static void push(int left, int top, int right, int bottom) {
        UiRect outer = AREAS.peek();
        AREAS.push(outer == null ? new UiRect(left, top, right, bottom)
                : new UiRect(Math.max(left, outer.left), Math.max(top, outer.top),
                        Math.min(right, outer.right), Math.min(bottom, outer.bottom)));
        apply();
    }

    static void pop() {
        AREAS.pop();
        apply();
    }

    private static void apply() {
        UiRect area = AREAS.peek();
        if (area == null) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        Window window = GameWindow.of(Minecraft.getInstance());
        double scale = window.getGuiScale();
        // Counted from the lower edge of the window, in its own pixels.
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (area.left * scale), (int) (window.getHeight() - area.bottom * scale),
                (int) (Math.max(0, area.width()) * scale), (int) (Math.max(0, area.height()) * scale));
    }
}
