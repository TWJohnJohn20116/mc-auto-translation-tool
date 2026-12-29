package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;

/** Draws a part of a square picture. */
final class Pictures {
    private Pictures() {
    }

    static void draw(GamePainter painter, ResourceLocation picture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        painter.graphics.blit(picture, left, top, width, height, u, v, partWidth, partHeight, textureSize, textureSize);
        RenderSystem.disableBlend();
    }
}
