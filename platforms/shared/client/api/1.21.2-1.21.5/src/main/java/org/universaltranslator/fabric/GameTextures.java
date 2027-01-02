package org.universaltranslator.fabric;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Draws pictures. Minecraft 1.21.2 to 1.21.5 want to know the render type. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GamePainter painter, String namespace, String path, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.blit(RenderType::guiTextured, ResourceLocation.fromNamespaceAndPath(namespace, path),
                left, top, u, v, width, height, partWidth, partHeight, textureSize, textureSize);
    }

    /** Draws one of the pictures the game keeps in its interface atlas. */
    static void sprite(GamePainter painter, String name, int left, int top, int width, int height) {
        painter.graphics.blitSprite(RenderType::guiTextured, ResourceLocation.withDefaultNamespace(name),
                left, top, width, height);
    }
}
