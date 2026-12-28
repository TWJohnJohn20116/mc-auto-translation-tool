package org.universaltranslator.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Decides which style each character of a translation gets, from the styles of the original.
 *
 * <p>A translation has other words in another order, so there is no exact answer. What both texts
 * share is: names, numbers, addresses, symbols and punctuation. Those keep their own style, and they
 * cut both texts into stretches that belong together. A stretch of one style passes it on. A stretch
 * of several styles gets the one most of its letters have, and a highlighted phrase in it is found by
 * its own translation where the caller can supply one.
 *
 * <p>Styles are opaque numbers here; the platform keeps the list they index.
 */
public final class StyledTranslation {
    /** Beyond this many comparisons the line gets one style, rather than costing a visible frame. */
    private static final int MAXIMUM_COMPARISONS = 60_000;
    /** Longest phrase that is looked up on its own. */
    private static final int MAXIMUM_PHRASE = 40;
    private static final String PUNCTUATION =
            ".!?\u3002\uff01\uff1f\u2026,\uff0c\u3001:\uff1a;\uff1b(\uff08)\uff09[\u3010]\u3011\"\u201c\u201d\u300c\u300d\u300e\u300f";
    private static final String PUNCTUATION_KEYS = ".......,,,::;;(())[[]]\"\"\"\"\"\"\"";

    /** Translations of single phrases. */
    public interface Phrases {
        /** The translation of {@code phrase}, or {@code phrase} itself when there is none. */
        String translate(String phrase);
    }

    /** Something both texts can contain. */
    private static final class Anchor {
        private final int start;
        private final int end;
        private final String key;
        private final int weight;

        private Anchor(int start, int end, String key, int weight) {
            this.start = start;
            this.end = end;
            this.key = key;
            this.weight = weight;
        }
    }

    private StyledTranslation() {
    }

    /**
     * @param original       the visible text the styles belong to
     * @param originalStyles one style per character of {@code original}
     * @param translated     the text to style
     * @param phrases        translations of highlighted phrases, or {@code null}
     * @return one style per character of {@code translated}
     */
    public static int[] map(String original, int[] originalStyles, String translated, Phrases phrases) {
        int[] styles = new int[translated.length()];
        int common = dominant(original, originalStyles, 0, original.length(), 0);
        Arrays.fill(styles, common);
        if (original.isEmpty() || translated.isEmpty()) {
            return styles;
        }
        if (translated.length() > original.length() && translated.startsWith(original)) {
            // Both languages in one line: the first half is the original itself.
            int[] rest = map(original, originalStyles, translated.substring(original.length()), phrases);
            System.arraycopy(originalStyles, 0, styles, 0, original.length());
            System.arraycopy(rest, 0, styles, original.length(), rest.length);
            return styles;
        }
        List<Anchor> from = anchors(original);
        List<Anchor> to = anchors(translated);
        if ((long) from.size() * to.size() > MAXIMUM_COMPARISONS) {
            return styles;
        }
        int[] partner = align(from, to);
        int originalCursor = 0;
        int translatedCursor = 0;
        for (int index = 0; index < to.size(); index++) {
            if (partner[index] < 0) {
                continue;
            }
            Anchor source = from.get(partner[index]);
            Anchor target = to.get(index);
            fillStretch(original, originalStyles, originalCursor, source.start,
                    translated, styles, translatedCursor, target.start, common, phrases);
            copyAnchor(originalStyles, source, styles, target);
            originalCursor = source.end;
            translatedCursor = target.end;
        }
        fillStretch(original, originalStyles, originalCursor, original.length(),
                translated, styles, translatedCursor, translated.length(), common, phrases);
        placeMoved(from, originalStyles, to, partner, styles);
        return styles;
    }

    private static void fillStretch(
            String original, int[] originalStyles, int originalStart, int originalEnd,
            String translated, int[] styles, int start, int end, int common, Phrases phrases) {
        if (start >= end) {
            return;
        }
        int style = dominant(original, originalStyles, originalStart, originalEnd, common);
        Arrays.fill(styles, start, end, style);
        if (phrases == null) {
            return;
        }
        int runStart = originalStart;
        while (runStart < originalEnd) {
            int runEnd = runStart + 1;
            while (runEnd < originalEnd && originalStyles[runEnd] == originalStyles[runStart]) {
                runEnd++;
            }
            String phrase = original.substring(runStart, runEnd).trim();
            if (originalStyles[runStart] != style && phrase.length() > 1
                    && phrase.length() <= MAXIMUM_PHRASE && letters(phrase) > 0) {
                String known = phrases.translate(phrase);
                if (known != null && !known.equals(phrase)) {
                    place(known.trim(), translated, start, end, styles, originalStyles[runStart]);
                }
            }
            runStart = runEnd;
        }
    }

    /** Styles the longest part of {@code phrase} the stretch contains, when it is most of it. */
    private static void place(
            String phrase, String translated, int start, int end, int[] styles, int style) {
        for (int length = phrase.length(); length * 2 >= phrase.length() && length > 1; length--) {
            for (int from = 0; from + length <= phrase.length(); from++) {
                for (int at = start; at + length <= end; at++) {
                    if (translated.regionMatches(true, at, phrase, from, length)) {
                        Arrays.fill(styles, at, at + length, style);
                        return;
                    }
                }
            }
        }
    }

    private static void copyAnchor(int[] originalStyles, Anchor source, int[] styles, Anchor target) {
        boolean sameLength = source.end - source.start == target.end - target.start;
        for (int index = target.start; index < target.end; index++) {
            styles[index] = originalStyles[source.start + (sameLength ? index - target.start : 0)];
        }
    }

    /** Names and numbers the translation moved to another place still keep their style. */
    private static void placeMoved(
            List<Anchor> from, int[] originalStyles, List<Anchor> to, int[] partner, int[] styles) {
        boolean[] taken = new boolean[from.size()];
        for (int match : partner) {
            if (match >= 0) {
                taken[match] = true;
            }
        }
        for (int index = 0; index < to.size(); index++) {
            Anchor target = to.get(index);
            if (partner[index] >= 0 || !Character.isLetterOrDigit(target.key.charAt(0))) {
                continue;
            }
            for (int candidate = 0; candidate < taken.length; candidate++) {
                if (!taken[candidate] && from.get(candidate).key.equals(target.key)) {
                    taken[candidate] = true;
                    copyAnchor(originalStyles, from.get(candidate), styles, target);
                    break;
                }
            }
        }
    }

    /** The heaviest common subsequence: for each of {@code to}, its partner in {@code from} or -1. */
    private static int[] align(List<Anchor> from, List<Anchor> to) {
        int[][] best = new int[from.size() + 1][to.size() + 1];
        for (int left = from.size() - 1; left >= 0; left--) {
            for (int right = to.size() - 1; right >= 0; right--) {
                int skipped = Math.max(best[left + 1][right], best[left][right + 1]);
                best[left][right] = from.get(left).key.equals(to.get(right).key)
                        ? Math.max(skipped, best[left + 1][right + 1] + from.get(left).weight) : skipped;
            }
        }
        int[] partner = new int[to.size()];
        Arrays.fill(partner, -1);
        int left = 0;
        int right = 0;
        while (left < from.size() && right < to.size()) {
            if (from.get(left).key.equals(to.get(right).key)
                    && best[left][right] == best[left + 1][right + 1] + from.get(left).weight) {
                partner[right++] = left++;
            } else if (best[left][right] == best[left + 1][right]) {
                left++;
            } else {
                right++;
            }
        }
        return partner;
    }

    private static List<Anchor> anchors(String text) {
        List<Anchor> anchors = new ArrayList<Anchor>();
        int index = 0;
        while (index < text.length()) {
            char current = text.charAt(index);
            int start = index++;
            if (current == '\u00a7' && index < text.length()) {
                index++;
                continue;
            }
            if (isWord(current)) {
                while (index < text.length() && continuesWord(text, index)) {
                    index++;
                }
                anchors.add(new Anchor(start, index,
                        text.substring(start, index).toLowerCase(Locale.ROOT), 6 + index - start));
                continue;
            }
            int punctuation = PUNCTUATION.indexOf(current);
            if (punctuation >= 0) {
                char key = PUNCTUATION_KEYS.charAt(punctuation);
                // "!!!" and "..." are one mark, which the other language may write once.
                while (key == '.' && index < text.length()) {
                    int next = PUNCTUATION.indexOf(text.charAt(index));
                    if (next < 0 || PUNCTUATION_KEYS.charAt(next) != key) {
                        break;
                    }
                    index++;
                }
                anchors.add(new Anchor(start, index, String.valueOf(key), 3));
            } else if (!Character.isWhitespace(current) && !Character.isLetterOrDigit(current)
                    && !Character.isSurrogate(current)) {
                anchors.add(new Anchor(start, index, String.valueOf(current), 5));
            }
        }
        return anchors;
    }

    private static boolean continuesWord(String text, int index) {
        char current = text.charAt(index);
        if (isWord(current)) {
            return true;
        }
        // Joins "1,250", "02:45", "example.com" and "https://", but not the mark that ends a sentence.
        return "._:/-?=&%,@#'+~".indexOf(current) >= 0 && index + 1 < text.length()
                && (isWord(text.charAt(index + 1)) || (current == ':' || current == '/')
                        && text.charAt(index + 1) == '/');
    }

    private static boolean isWord(char value) {
        return (value >= '0' && value <= '9') || (value >= 'a' && value <= 'z')
                || (value >= 'A' && value <= 'Z') || value == '_';
    }

    /** The style most letters in the range have, or {@code otherwise} when it has none. */
    private static int dominant(String text, int[] styles, int start, int end, int otherwise) {
        int best = otherwise;
        int bestCount = 0;
        for (int index = start; index < end; index++) {
            int style = styles[index];
            boolean first = true;
            for (int earlier = start; earlier < index && first; earlier++) {
                first = styles[earlier] != style;
            }
            if (!first) {
                continue;
            }
            int count = 0;
            for (int later = index; later < end; later++) {
                if (styles[later] == style && Character.isLetterOrDigit(text.charAt(later))) {
                    count++;
                }
            }
            if (count > bestCount) {
                best = style;
                bestCount = count;
            }
        }
        return best;
    }

    private static int letters(String text) {
        int count = 0;
        for (int index = 0; index < text.length(); index++) {
            if (Character.isLetter(text.charAt(index))) {
                count++;
            }
        }
        return count;
    }
}
