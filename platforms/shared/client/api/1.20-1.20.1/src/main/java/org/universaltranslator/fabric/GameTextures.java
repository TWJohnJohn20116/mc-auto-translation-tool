package org.universaltranslator.fabric;

import com.mojang.blaze3d.systems.RenderSystem;

/** Draws pictures. Up to Minecraft 1.20.1 the parts of the HUD are not pictures of their own but lie on two sheets. */
final class GameTextures {
    private static final int SHEET_SIZE = 256;

    private GameTextures() {
    }

    /** Draws the part of a square texture that starts at {@code u} and {@code v}. */
    static void draw(GamePainter painter, String namespace, String path, int left, int top, float u, float v,
            int width, int height, int partWidth, int partHeight, int textureSize) {
        painter.graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        painter.graphics.blit(GameIds.of(namespace, path),
                left, top, width, height, u, v, partWidth, partHeight, textureSize, textureSize);
        RenderSystem.disableBlend();
    }

    /** Draws a part of the HUD under the name it has in the interface atlas of later versions. */
    static void sprite(GamePainter painter, String name, int left, int top, int width, int height) {
        switch (name) {
            case "hud/hotbar":
                part(painter, "widgets", 0, 0, left, top, width, height);
                break;
            case "hud/hotbar_selection":
                part(painter, "widgets", 0, 22, left, top, width, height);
                break;
            case "hud/crosshair":
                part(painter, "icons", 0, 0, left, top, width, height);
                break;
            case "hud/experience_bar_background":
                part(painter, "icons", 0, 64, left, top, width, height);
                break;
            case "hud/heart/container":
                part(painter, "icons", 16, 0, left, top, width, height);
                break;
            case "hud/heart/full":
                part(painter, "icons", 52, 0, left, top, width, height);
                break;
            case "hud/food_empty":
                part(painter, "icons", 16, 27, left, top, width, height);
                break;
            case "hud/food_full":
                part(painter, "icons", 52, 27, left, top, width, height);
                break;
            default:
                throw new IllegalArgumentException("No place on the sheets is known for " + name);
        }
    }

    private static void part(GamePainter painter, String sheet, int u, int v, int left, int top, int width, int height) {
        draw(painter, "minecraft", "textures/gui/" + sheet + ".png", left, top, u, v,
                width, height, width, height, SHEET_SIZE);
    }
}
