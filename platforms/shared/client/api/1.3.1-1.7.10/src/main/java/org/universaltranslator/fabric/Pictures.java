package org.universaltranslator.fabric;

import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws a part of a square picture. The call the game has for it differs in nearly every version up to 1.7.10. */
final class Pictures {
    private Pictures() {
    }

    static void draw(GamePainter painter, ResourceLocation picture, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        float right = (u + partWidth) / textureSize;
        float bottom = (v + partHeight) / textureSize;
        painter.game(() -> {
            Quads.begin(true);
            PictureFile.bind(picture);
            GL11.glBegin(GL11.GL_QUADS);
            corner(u / textureSize, bottom, left, top + height);
            corner(right, bottom, left + width, top + height);
            corner(right, v / textureSize, left + width, top);
            corner(u / textureSize, v / textureSize, left, top);
            GL11.glEnd();
            GL11.glPopAttrib();
        });
    }

    private static void corner(float u, float v, int x, int y) {
        GL11.glTexCoord2f(u, v);
        GL11.glVertex3f(x, y, 0.0F);
    }
}
