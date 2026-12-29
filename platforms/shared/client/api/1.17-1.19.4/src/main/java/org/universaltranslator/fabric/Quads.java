package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;

/** Sends plain rectangles to the graphics card, many at once. */
final class Quads {
    /** Not the one of the game, which text and items use in between. */
    private static final Tesselator TESSELATOR = new Tesselator(4096);

    private Quads() {
    }

    static BufferBuilder begin() {
        BufferBuilder buffer = TESSELATOR.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    static void end() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        TESSELATOR.end();
        RenderSystem.disableBlend();
    }
}
