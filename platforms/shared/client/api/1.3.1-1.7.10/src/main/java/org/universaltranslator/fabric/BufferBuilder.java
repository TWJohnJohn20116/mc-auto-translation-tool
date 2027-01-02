package org.universaltranslator.fabric;

import org.lwjgl.opengl.GL11;

import java.util.Arrays;

/**
 * Corners of rectangles that are to be drawn together; stands in for the type of the same name from Minecraft 1.8 on.
 *
 * <p>Before, the game has one set of corners for everything and lets nobody make another.
 */
final class BufferBuilder {
    private float[] places = new float[3 * 1024];
    private int[] colors = new int[1024];
    private int count;

    void clear() {
        count = 0;
    }

    void add(float x, float y, float z, int argb) {
        if (count == colors.length) {
            places = Arrays.copyOf(places, places.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        places[3 * count] = x;
        places[3 * count + 1] = y;
        places[3 * count + 2] = z;
        colors[count++] = argb;
    }

    void draw() {
        GL11.glBegin(GL11.GL_QUADS);
        for (int index = 0; index < count; index++) {
            int argb = colors[index];
            GL11.glColor4ub((byte) (argb >> 16), (byte) (argb >> 8), (byte) argb, (byte) (argb >>> 24));
            GL11.glVertex3f(places[3 * index], places[3 * index + 1], places[3 * index + 2]);
        }
        GL11.glEnd();
    }
}
