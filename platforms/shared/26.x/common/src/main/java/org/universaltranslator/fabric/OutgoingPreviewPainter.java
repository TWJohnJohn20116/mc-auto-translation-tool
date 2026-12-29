package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.OutgoingTranslationPreview;

/** Shows the translation of an outgoing chat message as far as it has been generated. */
final class OutgoingPreviewPainter {
    private static String cachedText;
    private static Component cachedComponent;

    private OutgoingPreviewPainter() {
    }

    /** Draws only while that translation is running, so the answer is seen arriving. */
    static void paint(GuiGraphicsExtractor graphics) {
        String preview = OutgoingTranslationPreview.text();
        Font font = Minecraft.getInstance().font;
        // The game has no font while it reloads resources, and keeps drawing the HUD.
        if (preview == null || font == null) {
            return;
        }
        // This is already the translated answer, and centeredText is itself hooked: without the mark
        // the preview would be translated again on every frame and drift.
        TranslationRenderContext.pushTextInput();
        try {
            graphics.centeredText(font, component(preview), graphics.guiWidth() / 2,
                    Math.max(0, graphics.guiHeight() - 60), 0xFFFFFFFF);
        } finally {
            TranslationRenderContext.popTextInput();
        }
    }

    private static Component component(String preview) {
        if (!preview.equals(cachedText)) {
            cachedText = preview;
            cachedComponent = Component.literal(preview);
        }
        return cachedComponent;
    }
}
