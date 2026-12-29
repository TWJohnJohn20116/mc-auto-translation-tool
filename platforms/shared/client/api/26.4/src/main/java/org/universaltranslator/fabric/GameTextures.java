package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Draws pictures. Minecraft 26.4 gave the interface pipelines of its own. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GamePainter painter, String namespace, String path, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath(namespace, path),
                left, top, u, v, width, height, partWidth, partHeight, textureSize, textureSize);
    }

    /** Draws one of the pictures the game keeps in its interface atlas. */
    static void sprite(GamePainter painter, String name, int left, int top, int width, int height) {
        painter.graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(name),
                left, top, width, height);
    }
}
