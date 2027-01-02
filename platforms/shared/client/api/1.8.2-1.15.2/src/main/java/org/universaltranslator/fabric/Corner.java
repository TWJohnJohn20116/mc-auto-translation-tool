package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.BufferBuilder;

/** One corner of a rectangle. Up to Minecraft 1.8.1 its colour comes before its place. */
final class Corner {
    private Corner() {
    }

    static void add(BufferBuilder buffer, float x, float y, float z, int argb) {
        buffer.vertex(x, y, z)
                .color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24).endVertex();
    }
}
