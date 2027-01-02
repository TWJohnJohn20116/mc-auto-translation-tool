package org.universaltranslator.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A line whose protected values stand inside its sentences, to be translated in one piece.
 *
 * <p>Translating only the text between the values keeps them safe, but
 * {@code "The arena closes in 30 seconds. Leave now"} then reaches the provider as
 * {@code "The arena closes in"} and {@code "seconds. Leave now"}: fragments whose translations do not
 * make a sentence, and small words such as the "of" in {@code "3 of 12"} are never translated.
 *
 * <p>The provider still must not see the values: that names, addresses and numbers stay on the
 * player's computer is documented behaviour. It gets the whole line with a made-up value of the same
 * sort in each place, {@code "The arena closes in 71 seconds. Leave now"}, and its answer only counts
 * when each of them comes back exactly once. Lines that differ in their values alone are one request.
 */
final class SentenceFrame {
    /** Longer lines are more likely to lose a value than to gain from being read as a whole. */
    private static final int MAXIMUM_LENGTH = 600;
    private static final int MAXIMUM_VALUES = 24;
    /**
     * Two digits throughout, so that no stand-in begins with another one. They depend on nothing but
     * the place in the line: choosing them by the values would tell something about those, and every
     * step of a countdown would be a sentence of its own.
     */
    private static final int FIRST_STAND_IN = 71;
    private static final Pattern NUMBER = Pattern.compile("[0-9][0-9.,]*(%|ms|s|m|h|d)?");
    private static final Pattern SLOT = Pattern.compile("\\{(\\d{1,2})}");
    private static final String BRACKETS = "()[]\uff08\uff09\u3010\u3011\u300c\u300d\u300e\u300f\u300a\u300b";

    private final String prefix;
    private final String original;
    private final String suffix;
    private final String request;
    private final String slots;
    private final List<String> values;
    private final List<String> standIns;

    private SentenceFrame(String prefix, String original, String suffix, String request, String slots,
            List<String> values, List<String> standIns) {
        this.prefix = prefix;
        this.original = original;
        this.suffix = suffix;
        this.request = request;
        this.slots = slots;
        this.values = values;
        this.standIns = standIns;
    }

    /** The frame of {@code text}, or {@code null} when its parts are as good on their own. */
    static SentenceFrame of(ProtectedText text, boolean chineseTarget, boolean traditionalTarget) {
        List<ProtectedText.Segment> segments = text.getSegments();
        int from = 0;
        int to = segments.size();
        while (from < to && isOutside(segments.get(from))) {
            from++;
        }
        while (to > from && isOutside(segments.get(to - 1))) {
            to--;
        }
        if (to - from < 2) {
            return null;
        }
        StringBuilder original = new StringBuilder();
        StringBuilder request = new StringBuilder();
        StringBuilder slots = new StringBuilder();
        List<String> values = new ArrayList<String>();
        List<String> standIns = new ArrayList<String>();
        int translatable = 0;
        boolean loosePart = false;
        for (int index = from; index < to; index++) {
            ProtectedText.Segment segment = segments.get(index);
            String part = segment.text();
            if (part.indexOf('\n') >= 0 || part.indexOf('\u00a7') >= 0) {
                return null;
            }
            original.append(part);
            if (segment.isProtectedValue()) {
                // Protected Han text is wording of its own, which no stand-in can replace.
                if (containsHan(part) || values.size() >= MAXIMUM_VALUES) {
                    return null;
                }
                String standIn = standIn(part, FIRST_STAND_IN + values.size());
                slots.append('{').append(values.size()).append('}');
                values.add(part);
                standIns.add(standIn);
                request.append(standIn);
                continue;
            }
            request.append(part);
            slots.append(part);
            if (LanguageHeuristics.needsProvider(part, chineseTarget)
                    && LanguageHeuristics.shouldTranslateToTarget(part, chineseTarget, traditionalTarget)) {
                translatable++;
            } else {
                loosePart |= belongsToSentence(part);
            }
        }
        if (translatable == 0 || (translatable == 1 && !loosePart) || values.isEmpty()
                || original.length() > MAXIMUM_LENGTH) {
            return null;
        }
        // The provider's answer comes back trimmed, so the spaces around the line are kept here.
        String line = original.toString();
        int start = 0;
        int end = line.length();
        while (start < end && Character.isWhitespace(line.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(line.charAt(end - 1))) {
            end--;
        }
        return new SentenceFrame(join(segments, 0, from) + line.substring(0, start),
                line.substring(start, end), line.substring(end) + join(segments, to, segments.size()),
                request.toString().trim(), slots.toString().trim(), values, standIns);
    }

    /** What stands before the sentence and is not sent: the sender, a bullet, formatting codes. */
    String prefix() {
        return prefix;
    }

    /** The sentence as it is on screen. */
    String original() {
        return original;
    }

    String suffix() {
        return suffix;
    }

    /** What the provider is asked to translate, with none of the values in it. */
    String request() {
        return request;
    }

    /** The sentence with <code>{0}</code> for each value, like the stored translation. */
    String slots() {
        return slots;
    }

    /**
     * The answer to {@link #request()} with <code>{0}</code> for each value, ready to be stored.
     *
     * @return {@code null} when a stand-in was changed, dropped or repeated
     */
    String templateOf(String answer) {
        if (SLOT.matcher(answer).find()) {
            return null;
        }
        int[] places = new int[standIns.size()];
        for (int index = 0; index < places.length; index++) {
            String standIn = standIns.get(index);
            places[index] = find(answer, standIn, 0);
            if (places[index] < 0 || find(answer, standIn, places[index] + standIn.length()) >= 0) {
                return null;
            }
        }
        StringBuilder template = new StringBuilder(answer.length());
        int cursor = 0;
        for (int done = 0; done < places.length; done++) {
            int next = -1;
            for (int index = 0; index < places.length; index++) {
                if (places[index] >= cursor && (next < 0 || places[index] < places[next])) {
                    next = index;
                }
            }
            if (next < 0) {
                return null;
            }
            template.append(answer, cursor, places[next]).append('{').append(next).append('}');
            cursor = places[next] + standIns.get(next).length();
        }
        return template.append(answer, cursor, answer.length()).toString();
    }

    /** An unfinished answer with the values it has so far, for a preview while it is written. */
    String preview(String partialAnswer) {
        String output = partialAnswer;
        for (int index = 0; index < standIns.size(); index++) {
            int at = find(output, standIns.get(index), 0);
            if (at >= 0) {
                output = output.substring(0, at) + values.get(index)
                        + output.substring(at + standIns.get(index).length());
            }
        }
        return output;
    }

    /** Puts the values of this line into a stored template, {@code null} when it does not fit. */
    String fill(String template) {
        Matcher matcher = SLOT.matcher(template);
        StringBuilder output = new StringBuilder(template.length() + 16);
        boolean[] used = new boolean[values.size()];
        int cursor = 0;
        int filled = 0;
        while (matcher.find()) {
            int slot = Integer.parseInt(matcher.group(1));
            if (slot >= used.length || used[slot]) {
                return null;
            }
            used[slot] = true;
            filled++;
            output.append(template, cursor, matcher.start()).append(values.get(slot));
            cursor = matcher.end();
        }
        return filled == used.length
                ? output.append(template, cursor, template.length()).toString() : null;
    }

    /** A value of the same sort, so that the sentence still reads as one. */
    private static String standIn(String value, int number) {
        Matcher asNumber = NUMBER.matcher(value);
        if (asNumber.matches()) {
            return number + (asNumber.group(1) == null ? "" : asNumber.group(1));
        }
        if (value.startsWith("http") || value.startsWith("www.")) {
            return "https://n" + number + ".example";
        }
        if (value.charAt(0) == '/') {
            return "/n" + number;
        }
        return value.indexOf('.') >= 0 || value.indexOf(':') >= 0 ? "n" + number + ".example" : "N" + number;
    }

    /** Blank or decoration: the sender, a bullet, formatting codes. A number at the edge is not. */
    private static boolean isOutside(ProtectedText.Segment segment) {
        String part = segment.text().trim();
        if (part.isEmpty()) {
            return true;
        }
        if (!segment.isProtectedValue()) {
            return false;
        }
        if (part.indexOf('\u00a7') >= 0 || part.charAt(0) == '<') {
            return true;
        }
        for (int index = 0; index < part.length(); index++) {
            if (Character.isLetterOrDigit(part.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    /** Whether a part that needs no translation of its own still says something. */
    private static boolean belongsToSentence(String part) {
        for (int index = 0; index < part.length(); index++) {
            char current = part.charAt(index);
            if (Character.isLetter(current) || BRACKETS.indexOf(current) >= 0) {
                return true;
            }
        }
        return false;
    }

    private static String join(List<ProtectedText.Segment> segments, int from, int to) {
        StringBuilder output = new StringBuilder();
        for (int index = from; index < to; index++) {
            output.append(segments.get(index).text());
        }
        return output.toString();
    }

    /** Like {@code indexOf}, but the 71 in "171", "71.5" and "71st" is not the value "71". */
    private static int find(String text, String value, int from) {
        for (int at = text.indexOf(value, from); at >= 0; at = text.indexOf(value, at + 1)) {
            int end = at + value.length();
            if (!(at > 0 && joined(text, at - 1, at)) && !(end < text.length() && joined(text, end - 1, end))) {
                return at;
            }
        }
        return -1;
    }

    /** Whether the neighbours at {@code left} and {@code right} are parts of one word or number. */
    private static boolean joined(String text, int left, int right) {
        char before = text.charAt(left);
        char after = text.charAt(right);
        if (isWord(before) && isWord(after)) {
            return true;
        }
        if (before == '.' || before == ',') {
            return left > 0 && isDigit(text.charAt(left - 1)) && isDigit(after);
        }
        return (after == '.' || after == ',') && isDigit(before)
                && right + 1 < text.length() && isDigit(text.charAt(right + 1));
    }

    private static boolean isWord(char value) {
        return isDigit(value) || value == '_' || (value >= 'a' && value <= 'z') || (value >= 'A' && value <= 'Z');
    }

    private static boolean isDigit(char value) {
        return value >= '0' && value <= '9';
    }

    private static boolean containsHan(String text) {
        for (int index = 0; index < text.length(); index++) {
            if (Character.UnicodeScript.of(text.charAt(index)) == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }
}
