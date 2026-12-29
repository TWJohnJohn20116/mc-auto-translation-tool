package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;

/** Draws pictures. Up to Minecraft 1.21.1 a picture is drawn at once, ahead of everything still collected. */
final class GameTextures {
    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GamePainter painter, String namespace, String path, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        painter.graphics.blit(ResourceLocation.fromNamespaceAndPath(namespace, path),
                left, top, width, height, u, v, partWidth, partHeight, textureSize, textureSize);
        RenderSystem.disableBlend();
    }

    /** Draws one of the pictures the game keeps in its interface atlas. */
    static void sprite(GamePainter painter, String name, int left, int top, int width, int height) {
        painter.graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        painter.graphics.blitSprite(ResourceLocation.withDefaultNamespace(name), left, top, width, height);
        RenderSystem.disableBlend();
    }
}
