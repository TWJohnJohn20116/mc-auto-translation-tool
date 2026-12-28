package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.universaltranslator.core.StyledTranslation;
import org.universaltranslator.core.TranslationStyleRuns;
import org.universaltranslator.core.TranslationTextColor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gives a translated line the colours, formatting and click events of its original. */
final class StyledLines {
    private static final int MEMO_SIZE = 128;
    /** Lines are drawn and measured every frame; the mapping only changes with one of its inputs. */
    private static final Map<String, Styled> MEMO = new LinkedHashMap<String, Styled>(64, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Styled> eldest) {
            return size() > MEMO_SIZE;
        }
    };

    private static final class Styled {
        private final List<Style> styles;
        private final int[] places;
        private final TranslationTextColor color;
        private final Component line;

        private Styled(List<Style> styles, int[] places, TranslationTextColor color, Component line) {
            this.styles = styles;
            this.places = places;
            this.color = color;
            this.line = line;
        }
    }

    private StyledLines() {
    }

    /**
     * @param characters the original with its styles
     * @param original   the same text as {@code characters}, possibly with legacy formatting codes
     * @param phrases    translations of highlighted phrases, or {@code null}
     * @return the styled translation, or {@code null} when the original has a single style or its
     *         styles cannot be told apart by position (right-to-left text is reordered)
     */
    static Component restyle(FormattedCharSequence characters, String original, String translated,
            StyledTranslation.Phrases phrases) {
        List<Style> styles = new ArrayList<Style>();
        int[] places = new int[original.length()];
        if (!locate(characters, original, styles, places) || styles.size() < 2) {
            return null;
        }
        boolean coloured = false;
        for (Style style : styles) {
            coloured |= style.getColor() != null;
        }
        TranslationTextColor color = TranslationStyleRuns.resolveTranslatedColor(
                coloured, FabricTranslationRuntime.translatedTextColor());
        String key = original + '\u0000' + translated;
        Styled known = phrases == null ? MEMO.get(key) : null;
        if (known != null && known.color == color && known.styles.equals(styles)
                && Arrays.equals(known.places, places)) {
            return known.line;
        }
        Component line = build(translated,
                StyledTranslation.map(original, places, translated, phrases), styles, color);
        if (phrases == null) {
            MEMO.put(key, new Styled(styles, places, color, line));
        }
        return line;
    }

    /** Fills in the style of every character of {@code text}; false when the two do not match. */
    private static boolean locate(
            FormattedCharSequence characters, String text, List<Style> styles, int[] places) {
        int[] cursor = {0};
        boolean matched = characters.accept((index, style, codePoint) -> {
            int at = cursor[0];
            int place = styles.indexOf(style);
            if (place < 0) {
                place = styles.size();
                styles.add(style);
            }
            // The game applies legacy codes to the style and leaves them out of the characters.
            while (at + 1 < text.length() && text.charAt(at) == '\u00a7' && codePoint != '\u00a7') {
                places[at] = place;
                places[at + 1] = place;
                at += 2;
            }
            if (at >= text.length() || text.codePointAt(at) != codePoint) {
                return false;
            }
            for (int end = at + Character.charCount(codePoint); at < end; at++) {
                places[at] = place;
            }
            cursor[0] = at;
            return true;
        });
        return matched && (cursor[0] == text.length() || text.charAt(cursor[0]) == '\u00a7');
    }

    private static Component build(
            String text, int[] places, List<Style> styles, TranslationTextColor color) {
        Style clickable = onlyClickable(styles, places);
        MutableComponent line = Component.empty();
        int start = 0;
        while (start < text.length()) {
            int end = start + 1;
            while (end < text.length() && places[end] == places[start]) {
                end++;
            }
            Style style = RenderedTextBridge.applyColor(styles.get(places[start]), color);
            if (clickable != null) {
                style = style.withClickEvent(clickable.getClickEvent())
                        .withHoverEvent(clickable.getHoverEvent());
            }
            line.append(Component.literal(text.substring(start, end)).setStyle(style));
            start = end;
        }
        return line;
    }

    /**
     * The one clickable style of the original when no word of the translation got it, so that the
     * link still works; its place in the sentence is what could not be found.
     */
    private static Style onlyClickable(List<Style> styles, int[] places) {
        Style found = null;
        for (int index = 0; index < styles.size(); index++) {
            if (styles.get(index).getClickEvent() == null) {
                continue;
            }
            for (int place : places) {
                if (place == index) {
                    return null;
                }
            }
            if (found == null) {
                found = styles.get(index);
            }
        }
        return found;
    }
}
