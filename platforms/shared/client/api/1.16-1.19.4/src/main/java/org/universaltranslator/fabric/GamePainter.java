package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.lwjgl.opengl.GL11;
import org.universaltranslator.core.ui.UiRect;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The drawing calls of the game under names that do not depend on its version.
 *
 * <p>Up to Minecraft 1.19.4 there is only the pose to draw with. Whatever later versions do on top of it is done here:
 * collecting rectangles, because each one sent by itself is a draw call of its own, and cutting off at an edge.
 */
public final class GamePainter {
    /** Nearer than the items of the hotbar, and what the game itself uses for tooltips. */
    private static final float ON_TOP = 400.0F;
    /** The areas drawing is limited to, the innermost first; every painter of a frame is subject to them. */
    private static final Deque<UiRect> CLIPS = new ArrayDeque<UiRect>();

    final PoseStack pose;
    /** Rectangles that have not been drawn yet, or null. */
    private BufferBuilder pending;
    /** Layers begun so far, each one step nearer than the last. */
    private int depth;
    private final Deque<Integer> depths = new ArrayDeque<Integer>();

    public GamePainter(PoseStack pose) {
        this.pose = pose;
    }

    int width() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    int height() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    void fill(int left, int top, int right, int bottom, int argb) {
        if (left >= right || top >= bottom || argb >>> 24 == 0) {
            return;
        }
        if (pending == null) {
            pending = Quads.begin();
        }
        Matrix4f place = pose.last().pose();
        corner(place, left, bottom, argb);
        corner(place, right, bottom, argb);
        corner(place, right, top, argb);
        corner(place, left, top, argb);
    }

    private void corner(Matrix4f place, int x, int y, int argb) {
        pending.vertex(place, x, y, 0.0F)
                .color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).endVertex();
    }

    /** Draws the collected rectangles; has to come before anything the game draws by itself. */
    void flush() {
        if (pending != null) {
            pending = null;
            Quads.end();
        }
    }

    void text(Font font, String value, int x, int y, int argb) {
        // The font takes a colour without alpha for an opaque one.
        if ((argb >>> 24) > 3) {
            flush();
            font.draw(pose, value, x, y, argb);
        }
    }

    void centeredText(Font font, Component value, int x, int y, int argb) {
        flush();
        font.drawShadow(pose, value, x - font.width(value) / 2, y, argb);
    }

    void push() {
        depths.push(depth);
        pose.pushPose();
    }

    /** Forgets every change of the place and the scale since {@link #push}, but not the layers begun. */
    void pop() {
        pose.popPose();
        pose.translate(0.0F, 0.0F, depth - depths.pop());
    }

    void translate(float x, float y) {
        pose.translate(x, y, 0.0F);
    }

    void scale(float x, float y) {
        pose.scale(x, y, 1.0F);
    }

    /** Limits drawing to an area of the screen, whatever the pose is. */
    void clip(int left, int top, int right, int bottom) {
        flush();
        UiRect outer = CLIPS.peek();
        CLIPS.push(outer == null ? new UiRect(left, top, right, bottom)
                : new UiRect(Math.max(left, outer.left), Math.max(top, outer.top),
                        Math.min(right, outer.right), Math.min(bottom, outer.bottom)));
        applyClip();
    }

    void unclip() {
        flush();
        CLIPS.pop();
        applyClip();
    }

    /** Asks OpenGL itself: the game wraps these calls only from Minecraft 1.16.5 on. */
    private static void applyClip() {
        UiRect clip = CLIPS.peek();
        if (clip == null) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        Window window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        // Counted from the lower edge of the window, in its own pixels.
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (clip.left * scale), (int) (window.getHeight() - clip.bottom * scale),
                (int) (Math.max(0, clip.width()) * scale), (int) (Math.max(0, clip.height()) * scale));
    }

    /** Whatever is drawn from now on covers what has been drawn before. */
    void layer() {
        depth++;
        pose.translate(0.0F, 0.0F, 1.0F);
    }

    /** Draws in front of the rest of the HUD. */
    void onTop(Runnable drawing) {
        at(ON_TOP, drawing);
    }

    /** Draws at {@code nearness} and leaves the pose as it was, whatever layers {@code drawing} begins. */
    void at(float nearness, Runnable drawing) {
        int before = depth;
        pose.pushPose();
        try {
            pose.translate(0.0F, 0.0F, nearness);
            drawing.run();
        } finally {
            flush();
            pose.popPose();
            depth = before;
        }
    }
}
