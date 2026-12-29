package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a part of a square picture. */
final class Pictures {
    private Pictures() {
    }

    static void draw(GamePainter painter, ResourceLocation picture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.flush();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, picture);
        GuiComponent.blit(painter.pose, left, top, width, height, u, v, partWidth, partHeight, textureSize, textureSize);
        RenderSystem.disableBlend();
    }
}
