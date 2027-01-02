package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/** Translates what the game is about to measure and hands over as neither a string nor a component. */
public final class MeasuredText {
    private MeasuredText() {
    }

    public static FormattedText translate(FormattedText text) {
        if (text == null) {
            return null;
        }
        if (text instanceof Component) {
            return RenderedTextBridge.translate((Component) text);
        }
        if (!FabricTranslationRuntime.renderTranslationActive()) {
            return text;
        }
        String original = PlainText.of(text);
        // Drawing and measuring ask for the same line, so the second call is handed what the first one
        // already translated.
        if (TranslationRenderContext.isTranslatedResult(original)
                || TranslationRenderContext.isUnchangedResult(original)) {
            return text;
        }
        String translated = RenderedTextBridge.translateRaw(original);
        if (original.equals(translated)) {
            TranslationRenderContext.rememberUnchanged(original);
            return text;
        }
        FormattedText styled = FormattedText.of(translated, RenderedTextBridge.translatedStyle(Styles.empty()));
        TranslationRenderContext.rememberTranslation(translated);
        return styled;
    }
}
