package org.universaltranslator.fabric;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Draws pictures. Up to Minecraft 26.3 the pipelines of the interface are part of {@code RenderPipelines}. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GamePainter painter, String namespace, String path, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath(namespace, path),
                left, top, u, v, width, height, partWidth, partHeight, textureSize, textureSize);
    }

    /** Draws one of the pictures the game keeps in its interface atlas. */
    static void sprite(GamePainter painter, String name, int left, int top, int width, int height) {
        painter.graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(name),
                left, top, width, height);
    }
}
