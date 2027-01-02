package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.BufferBuilder;

/** One corner of a rectangle. */
final class Corner {
    private Corner() {
    }

    static void add(BufferBuilder buffer, float x, float y, float z, int argb) {
        buffer.add(x, y, z, argb);
    }
}
