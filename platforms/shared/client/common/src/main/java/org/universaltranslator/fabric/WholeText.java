package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.universaltranslator.core.StyledTranslation;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationTextColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A text that is translated as a whole before the game wraps it into lines.
 *
 * <p>Render thread only, like the texts themselves.
 */
class WholeText {
    /** A line is drawn and measured several times per frame, and one look per frame is enough. */
    private static final long LOOK_INTERVAL_NANOS = 15_000_000L;

    final String text;
    private final TextKind kind;
    private final Component original;
    private Component shown;
    private String shownText;
    private TranslationTextColor shownColor;
    /** Highlighted phrases of the original that have no translation yet. */
    private List<String> missing = Collections.emptyList();
    private long lookedAt;
    private boolean looked;

    WholeText(Component original, TextKind kind) {
        this.original = original;
        this.kind = kind;
        this.text = original.getString();
        this.shown = original;
        this.shownText = text;
    }

    /** What the game has to wrap: the translation once there is one. */
    final Component shown() {
        return shown;
    }

    final boolean isOf(Component other) {
        return original.equals(other);
    }

    /** Looks for a translation, or for another one; true when there is something else to wrap now. */
    final boolean look() {
        long now = System.nanoTime();
        if (looked && now - lookedAt < LOOK_INTERVAL_NANOS) {
            return false;
        }
        looked = true;
        lookedAt = now;
        String translated = answer(text);
        boolean unchanged = translated.equals(text);
        TranslationTextColor color = unchanged ? null : FabricTranslationRuntime.translatedTextColor();
        boolean marked = markChanges(unchanged, now);
        if (translated.equals(shownText) && color == shownColor && !marked && !phraseArrived()) {
            return false;
        }
        shownText = translated;
        shownColor = color;
        missing = Collections.emptyList();
        shown = unchanged ? untranslated(original) : style(translated);
        return true;
    }

    /** What to show for {@code words}, which is either the whole text or a phrase of it. */
    String answer(String words) {
        return FabricTranslationRuntime.translateForRender(words, kind);
    }

    /** Whether what stands for a missing translation is another one than at the last look. */
    boolean markChanges(boolean missing, long now) {
        return false;
    }

    /** What stands for a missing translation. */
    Component untranslated(Component original) {
        return original;
    }

    private boolean phraseArrived() {
        for (String phrase : missing) {
            if (!phrase.equals(answer(phrase))) {
                return true;
            }
        }
        return false;
    }

    private Component style(String translated) {
        final List<String> unknown = new ArrayList<String>();
        // With both languages in one line the highlighted words are there in the original.
        StyledTranslation.Phrases phrases = translated.startsWith(text) ? null : phrase -> {
            String known = answer(phrase);
            if (known.equals(phrase)) {
                unknown.add(phrase);
            } else if (known.startsWith(phrase)) {
                return phrase;
            }
            return known;
        };
        FormattedCharSequence characters = Texts.ordered(original);
        Component styled = StyledLines.restyle(characters, text, translated, phrases);
        missing = unknown;
        return styled != null ? styled : RenderedTextBridge.singleStyle(characters, translated);
    }
}
