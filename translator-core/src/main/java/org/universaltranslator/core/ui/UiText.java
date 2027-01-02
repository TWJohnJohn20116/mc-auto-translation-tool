package org.universaltranslator.core.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Text fitting for the self-drawn screens: nothing they draw may run out of its own box. */
public final class UiText {
    private static final String ELLIPSIS = "...";

    private UiText() {
    }

    /** Cuts {@code value} so that it fits {@code maxWidth}, ending in an ellipsis when it was cut. */
    public static String ellipsize(UiMetrics metrics, String value, int maxWidth) {
        String text = value == null ? "" : value;
        if (maxWidth <= 0) {
            return "";
        }
        if (metrics.width(text) <= maxWidth) {
            return text;
        }
        int room = maxWidth - metrics.width(ELLIPSIS);
        if (room <= 0) {
            return "";
        }
        return text.substring(0, prefixThatFits(metrics, text, room)) + ELLIPSIS;
    }

    /**
     * Breaks {@code value} into at most {@code maxLines} lines, preferring to break after a space.
     *
     * <p>Chinese and Japanese text has no spaces to break at, so a line without one is cut at the
     * last character that fits. The last allowed line is ellipsized when text is left over.
     */
    public static List<String> wrap(UiMetrics metrics, String value, int maxWidth, int maxLines) {
        String rest = value == null ? "" : value.trim();
        if (rest.isEmpty() || maxWidth <= 0 || maxLines <= 0) {
            return Collections.emptyList();
        }
        List<String> lines = new ArrayList<String>(maxLines);
        while (!rest.isEmpty() && lines.size() < maxLines) {
            if (lines.size() == maxLines - 1 || metrics.width(rest) <= maxWidth) {
                lines.add(ellipsize(metrics, rest, maxWidth));
                break;
            }
            int cut = Math.max(Character.charCount(rest.codePointAt(0)),
                    prefixThatFits(metrics, rest, maxWidth));
            int space = cut < rest.length() && rest.charAt(cut) == ' '
                    ? cut : rest.lastIndexOf(' ', cut - 1);
            // A break that would leave most of the line empty is worse than splitting the word.
            if (space > cut / 2) {
                cut = space;
            }
            lines.add(rest.substring(0, cut).trim());
            rest = rest.substring(cut).trim();
        }
        return lines;
    }

    /** Like {@link #wrap}, for a text with lines of its own. */
    static List<String> wrapLines(UiMetrics metrics, String value, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<String>(maxLines);
        for (String line : value.split("\n")) {
            if (lines.size() == maxLines) {
                int last = maxLines - 1;
                lines.set(last, ellipsize(metrics, lines.get(last) + ' ' + ELLIPSIS, maxWidth));
                break;
            }
            lines.addAll(wrap(metrics, line, maxWidth, maxLines - lines.size()));
        }
        return lines;
    }

    /**
     * Turns a {@code "Name: %s"} option string into the bare name for a row label.
     *
     * <p>The button screens of the other generations still draw the combined string, so the same
     * reviewed translation serves both instead of a second set of keys that could drift from it.
     */
    public static String label(String formattedWithEmptyValue) {
        String label = formattedWithEmptyValue == null ? "" : formattedWithEmptyValue.trim();
        while (label.endsWith(":") || label.endsWith("\uFF1A")) {
            label = label.substring(0, label.length() - 1).trim();
        }
        return label;
    }

    /** Longest prefix that fits, never ending between the two halves of a surrogate pair. */
    private static int prefixThatFits(UiMetrics metrics, String text, int maxWidth) {
        int low = 0;
        int high = text.length();
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (metrics.width(text.substring(0, middle)) <= maxWidth) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        if (low > 0 && low < text.length() && Character.isHighSurrogate(text.charAt(low - 1))) {
            low--;
        }
        return low;
    }
}
