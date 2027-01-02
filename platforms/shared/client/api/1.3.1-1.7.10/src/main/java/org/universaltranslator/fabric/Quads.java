package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.lwjgl.opengl.GL11;

/**
 * Sends plain rectangles to the graphics card, many at once.
 *
 * <p>Up to Minecraft 1.7.10 nobody keeps track of what is switched on, so this leaves everything as it was.
 */
final class Quads {
    private static final BufferBuilder BUFFER = new BufferBuilder();

    private Quads() {
    }

    static BufferBuilder begin() {
        BUFFER.clear();
        return BUFFER;
    }

    static void end() {
        begin(false);
        BUFFER.draw();
        GL11.glPopAttrib();
    }

    /** Prepares for drawing with or without a picture; {@code glPopAttrib} ends it. */
    static void begin(boolean picture) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        // Nearly transparent colours would be left out otherwise.
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (picture) {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
        }
    }
}
