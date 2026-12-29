package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import org.lwjgl.opengl.GL11;

/** Sends plain rectangles to the graphics card, many at once. Before Minecraft 1.17 there are no shaders. */
final class Quads {
    /** Not the one of the game, which text and items use in between. */
    private static final Tesselator TESSELATOR = new Tesselator(4096);

    private Quads() {
    }

    static BufferBuilder begin() {
        BufferBuilder buffer = TESSELATOR.getBuilder();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    static void end() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableTexture();
        // Nearly transparent colours would be left out otherwise.
        RenderSystem.disableAlphaTest();
        TESSELATOR.end();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
    }
}
