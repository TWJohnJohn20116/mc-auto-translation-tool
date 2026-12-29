package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Draws pictures. Minecraft 26.4 gave the interface pipelines of its own. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        graphics.blit(GuiPipeline.TEXTURED, texture, left, top, u, v, width, height, partWidth, partHeight,
                textureSize, textureSize);
    }

    static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int left, int top, int width,
            int height) {
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, left, top, width, height);
    }
}
