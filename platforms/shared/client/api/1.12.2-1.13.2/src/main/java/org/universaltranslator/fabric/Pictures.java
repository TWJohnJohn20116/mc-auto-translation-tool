package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws a part of a square picture. Before Minecraft 1.16 there is no pose. */
final class Pictures {
    private Pictures() {
    }

    static void draw(GamePainter painter, ResourceLocation picture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.game(() -> {
            RenderSystem.enableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                    GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getInstance().getTextureManager().bind(picture);
            GuiComponent.blit(left, top, u, v, partWidth, partHeight, width, height, textureSize, textureSize);
            RenderSystem.disableBlend();
        });
    }
}
