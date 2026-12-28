package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.universaltranslator.core.ui.UiCanvas;
import org.universaltranslator.core.ui.UiMetrics;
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

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final int scale;

    SelfDrawnCanvas(GuiGraphicsExtractor graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
        this.scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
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
        graphics.fill(left, top, right, bottom, argb);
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
        graphics.pose().pushMatrix();
        try {
            graphics.pose().scale(1.0F / scale, 1.0F / scale);
            drawing.run();
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @Override
    public void logo(String name, int left, int top, int size) {
        graphics.blit(GuiPipeline.TEXTURED,
                Identifier.fromNamespaceAndPath("universal_translator", "textures/gui/services/" + name + ".png"),
                left, top, 0.0F, 0.0F, size, size, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE);
    }

    @Override
    public void text(String value, int x, int y, int argb) {
        TranslationRenderContext.pushTextInput();
        try {
            graphics.text(font, value, x, y, argb, false);
        } finally {
            TranslationRenderContext.popTextInput();
        }
    }
}
