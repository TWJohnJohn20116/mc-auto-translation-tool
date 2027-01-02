package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.resources.ResourceLocation;

/** Draws a part of a square picture. Before Minecraft 1.17 there are no shaders. */
final class Pictures {
    private Pictures() {
    }

    static void draw(GamePainter painter, ResourceLocation picture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.flush();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getInstance().getTextureManager().bind(picture);
        GuiComponent.blit(painter.pose, left, top, width, height, u, v, partWidth, partHeight, textureSize, textureSize);
        RenderSystem.disableBlend();
    }
}
