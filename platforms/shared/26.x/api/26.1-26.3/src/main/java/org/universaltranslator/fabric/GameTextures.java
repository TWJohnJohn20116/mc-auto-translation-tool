package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Draws pictures. Up to Minecraft 26.3 the pipelines of the interface are part of {@code RenderPipelines}. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, top, u, v, width, height, partWidth, partHeight,
                textureSize, textureSize);
    }

    static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int left, int top, int width,
            int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left, top, width, height);
    }
}
