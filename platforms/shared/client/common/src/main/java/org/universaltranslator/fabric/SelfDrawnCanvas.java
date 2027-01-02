package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import org.universaltranslator.core.ui.UiCanvas;
import org.universaltranslator.core.ui.UiMetrics;
import org.universaltranslator.core.ui.UiRect;
import org.universaltranslator.core.ui.UiShapes;

/**
 * Draws the self-drawn interface with the mod's own translation switched off.
 *
 * <p>These texts are already localized, and some of them are endpoints, model names and error
 * messages, which must not be sent to a translation service.
 */
final class SelfDrawnCanvas implements UiCanvas {
    /** Width and height of every logo file. */
    private static final int LOGO_SIZE = 64;
    /** The first view of the title screen; the texture coordinates only depend on the proportions. */
    private static final String LANDSCAPE = "textures/gui/title/background/panorama_0.png";
    private static final int LANDSCAPE_SIZE = 1024;
    /** How far below its middle the landscape is cut, where there is more ground than sky. */
    private static final int LANDSCAPE_SHIFT = 85;

    private final GamePainter painter;
    private final Font font;
    private final int scale;

    SelfDrawnCanvas(GamePainter painter, Font font) {
        this.painter = painter;
        this.font = font;
        // A whole number in every version, though some return it as a double.
        this.scale = Math.max(1, (int) GameWindow.of(Minecraft.getInstance()).getGuiScale());
    }

    static UiMetrics metrics(Font font) {
        return value -> {
            TranslationRenderContext.pushTextInput();
            try {
                return font.width(value);
            } finally {
                TranslationRenderContext.popTextInput();
            }
        };
    }

    @Override
    public void fill(int left, int top, int right, int bottom, int argb) {
        painter.fill(left, top, right, bottom, argb);
    }

    /** Rounds in display pixels, so a corner is a curve and not a few interface-sized steps. */
    @Override
    public void roundFill(int left, int top, int right, int bottom, int radius, int argb) {
        inDisplayPixels(() -> UiShapes.roundFill(this, left * scale, top * scale, right * scale,
                bottom * scale, radius * scale, argb));
    }

    @Override
    public void softFill(int left, int top, int right, int bottom, int radius, int argb) {
        inDisplayPixels(() -> UiShapes.softFill(this, left * scale, top * scale, right * scale,
                bottom * scale, radius * scale, argb));
    }

    private void inDisplayPixels(Runnable drawing) {
        painter.push();
        try {
            painter.scale(1.0F / scale, 1.0F / scale);
            drawing.run();
        } finally {
            painter.pop();
        }
    }

    @Override
    public void corners(int left, int top, int right, int bottom, int radius, int argb) {
        inDisplayPixels(() -> UiShapes.corners(this, left * scale, top * scale, right * scale,
                bottom * scale, radius * scale, argb));
    }

    /** The game orders drawing by whole interface pixels, so anything smaller needs a layer of its own. */
    @Override
    public void layer() {
        painter.layer();
    }

    @Override
    public void view(UiRect window, int originX, int originY, float zoom, Runnable drawing) {
        painter.clip(window.left, window.top, window.right, window.bottom);
        painter.push();
        try {
            painter.translate(window.left, window.top);
            painter.scale(zoom, zoom);
            painter.translate(-originX, -originY);
            drawing.run();
        } finally {
            painter.pop();
            painter.unclip();
        }
    }

    /** Uses the pictures of the game itself, so a resource pack changes the preview as well. */
    @Override
    public void gameScene(int width, int height) {
        int shownWidth = LANDSCAPE_SIZE;
        int shownHeight = LANDSCAPE_SIZE * height / width;
        if (height > width) {
            shownWidth = LANDSCAPE_SIZE * width / height;
            shownHeight = LANDSCAPE_SIZE;
        }
        int spare = LANDSCAPE_SIZE - shownHeight;
        GameTextures.draw(painter, "minecraft", LANDSCAPE, 0, 0, (LANDSCAPE_SIZE - shownWidth) / 2.0F,
                Math.min(spare, spare / 2.0F + LANDSCAPE_SHIFT), width, height, shownWidth, shownHeight,
                LANDSCAPE_SIZE);
        layer();
        int center = width / 2;
        sprite("crosshair", center - 7, height / 2 - 7, 15, 15);
        sprite("hotbar", center - 91, height - 22, 182, 22);
        sprite("experience_bar_background", center - 91, height - 29, 182, 5);
        for (int index = 0; index < 10; index++) {
            sprite("heart/container", center - 91 + index * 8, height - 39, 9, 9);
            sprite("food_empty", center + 82 - index * 8, height - 39, 9, 9);
        }
        layer();
        sprite("hotbar_selection", center - 92, height - 23, 24, 23);
        for (int index = 0; index < 10; index++) {
            sprite("heart/full", center - 91 + index * 8, height - 39, 9, 9);
            sprite("food_full", center + 82 - index * 8, height - 39, 9, 9);
        }
    }

    private void sprite(String name, int left, int top, int width, int height) {
        GameTextures.sprite(painter, "hud/" + name, left, top, width, height);
    }

    @Override
    public void logo(String name, int left, int top, int size) {
        GameTextures.draw(painter, "universal_translator", "textures/gui/services/" + name + ".png",
                left, top, 0.0F, 0.0F, size, size, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE);
    }

    @Override
    public void text(String value, int x, int y, int argb) {
        TranslationRenderContext.pushTextInput();
        try {
            painter.text(font, value, x, y, argb);
        } finally {
            TranslationRenderContext.popTextInput();
        }
    }
}
