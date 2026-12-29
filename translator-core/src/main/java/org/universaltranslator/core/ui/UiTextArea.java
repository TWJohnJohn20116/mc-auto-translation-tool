package org.universaltranslator.core.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Text with several lines while it is being edited: wrapping, cursor, selection and scrolling.
 *
 * <p>For the versions whose game has no text box of this kind, which came with Minecraft 1.19.1. Knows
 * nothing of the game; the platform hands over keys, clicks and what is in the clipboard.
 */
public final class UiTextArea {
    public enum Key { LEFT, RIGHT, UP, DOWN, HOME, END, PAGE_UP, PAGE_DOWN, BACKSPACE, DELETE, ENTER }

    /** Between the edge and the text, as in the box of the game. */
    public static final int PADDING = 4;
    public static final int LINE_HEIGHT = 9;
    private static final long BLINK_MILLIS = 300L;

    /** A row: the characters from {@code begin} to {@code end}, without the line feed that ends it. */
    private static final class Line {
        private final int begin;
        private final int end;

        private Line(int begin, int end) {
            this.begin = begin;
            this.end = end;
        }
    }

    private final UiMetrics metrics;
    private final int maxLength;
    private final Consumer<String> changed;
    private final int width;
    private int height;
    private String value = "";
    private List<Line> lines = new ArrayList<Line>();
    private int cursor;
    /** The other end of the selection; equal to the cursor when nothing is selected. */
    private int anchor;
    private double scroll;

    /** @param changed told about every change of the text, whoever made it */
    public UiTextArea(UiMetrics metrics, int width, int height, int maxLength, Consumer<String> changed) {
        this.metrics = metrics;
        this.width = width;
        this.height = height;
        this.maxLength = maxLength;
        this.changed = changed;
        wrap();
    }

    public String value() {
        return value;
    }

    /** Replaces the whole text and puts the cursor behind it. */
    public void setValue(String text) {
        value = "";
        cursor = 0;
        anchor = 0;
        insert(text);
    }

    public void resize(int height) {
        this.height = height;
        scrollTo(scroll);
    }

    // ------------------------------------------------------------------ editing

    /** Puts {@code text} in place of the selection, as far as there is room for it. */
    public void insert(String text) {
        String clean = clean(text);
        int from = Math.min(cursor, anchor);
        int to = Math.max(cursor, anchor);
        int room = maxLength - (value.length() - (to - from));
        if (clean.length() > room) {
            int end = Math.max(0, room);
            if (end > 0 && Character.isHighSurrogate(clean.charAt(end - 1))) {
                end--;
            }
            clean = clean.substring(0, end);
        }
        replace(from, to, clean);
    }

    public String selected() {
        return value.substring(Math.min(cursor, anchor), Math.max(cursor, anchor));
    }

    public void selectAll() {
        anchor = 0;
        cursor = value.length();
        showCursor();
    }

    /**
     * @param select whether the selection grows instead of the cursor just moving
     * @param words  whether a whole word is meant instead of one character
     */
    public void key(Key key, boolean select, boolean words) {
        switch (key) {
            case ENTER:
                insert("\n");
                return;
            case BACKSPACE:
                erase(words ? wordBefore(cursor) : before(cursor));
                return;
            case DELETE:
                erase(words ? wordAfter(cursor) : after(cursor));
                return;
            case LEFT:
                if (cursor != anchor && !select) {
                    move(Math.min(cursor, anchor), false);
                } else {
                    move(words ? wordBefore(cursor) : before(cursor), select);
                }
                return;
            case RIGHT:
                if (cursor != anchor && !select) {
                    move(Math.max(cursor, anchor), false);
                } else {
                    move(words ? wordAfter(cursor) : after(cursor), select);
                }
                return;
            case HOME:
                move(words ? 0 : lines.get(cursorLine()).begin, select);
                return;
            case END:
                move(words ? value.length() : lastPlace(cursorLine()), select);
                return;
            case UP:
                moveLines(-1, select);
                return;
            case DOWN:
                moveLines(1, select);
                return;
            case PAGE_UP:
                moveLines(-visibleLines(), select);
                return;
            default:
                moveLines(visibleLines(), select);
        }
    }

    /** Puts the cursor where the pointer is; both are relative to the corner of the box. */
    public void press(double x, double y, boolean select) {
        int line = (int) Math.floor((y - PADDING + scroll) / LINE_HEIGHT);
        move(placeAt(Math.max(0, Math.min(line, lines.size() - 1)), x - PADDING), select);
    }

    private void erase(int other) {
        if (cursor != anchor) {
            replace(Math.min(cursor, anchor), Math.max(cursor, anchor), "");
        } else {
            replace(Math.min(cursor, other), Math.max(cursor, other), "");
        }
    }

    private void replace(int from, int to, String text) {
        value = value.substring(0, from) + text + value.substring(to);
        cursor = from + text.length();
        anchor = cursor;
        wrap();
        showCursor();
        changed.accept(value);
    }

    private void move(int place, boolean select) {
        cursor = place;
        if (!select) {
            anchor = place;
        }
        showCursor();
    }

    private void moveLines(int by, boolean select) {
        int line = cursorLine();
        int wanted = line + by;
        if (wanted < 0) {
            move(0, select);
        } else if (wanted >= lines.size()) {
            move(value.length(), select);
        } else {
            move(placeAt(wanted, metrics.width(value.substring(lines.get(line).begin, cursor))), select);
        }
    }

    private int before(int place) {
        return place == 0 ? 0 : value.offsetByCodePoints(place, -1);
    }

    private int after(int place) {
        return place == value.length() ? place : value.offsetByCodePoints(place, 1);
    }

    private int wordBefore(int place) {
        int at = place;
        while (at > 0 && Character.isWhitespace(value.charAt(at - 1))) {
            at--;
        }
        while (at > 0 && !Character.isWhitespace(value.charAt(at - 1))) {
            at--;
        }
        return at;
    }

    private int wordAfter(int place) {
        int at = place;
        while (at < value.length() && !Character.isWhitespace(value.charAt(at))) {
            at++;
        }
        while (at < value.length() && Character.isWhitespace(value.charAt(at))) {
            at++;
        }
        return at;
    }

    /** Leaves out what the font of the game cannot show or takes for a formatting code. */
    private static String clean(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '\t') {
                kept.append(' ');
            } else if (character == '\n' || character >= ' ' && character != 127 && character != '\u00a7') {
                kept.append(character);
            }
        }
        return kept.toString();
    }

    // ------------------------------------------------------------------ lines

    private void wrap() {
        List<Line> wrapped = new ArrayList<Line>();
        int begin = 0;
        while (true) {
            int feed = value.indexOf('\n', begin);
            int paragraph = feed < 0 ? value.length() : feed;
            do {
                int end = fitting(begin, paragraph);
                wrapped.add(new Line(begin, end));
                begin = end;
            } while (begin < paragraph);
            if (feed < 0) {
                break;
            }
            begin = feed + 1;
        }
        lines = wrapped;
        scrollTo(scroll);
    }

    /** Where the row that starts at {@code begin} ends; the space it breaks at still belongs to it. */
    private int fitting(int begin, int end) {
        int room = Math.max(1, width - 2 * PADDING);
        if (metrics.width(value.substring(begin, end)) <= room) {
            return end;
        }
        int fits = begin;
        int tooLong = end;
        while (tooLong - fits > 1) {
            int middle = (fits + tooLong) >>> 1;
            if (metrics.width(value.substring(begin, middle)) <= room) {
                fits = middle;
            } else {
                tooLong = middle;
            }
        }
        if (value.charAt(fits) == ' ') {
            return fits + 1;
        }
        int space = value.lastIndexOf(' ', fits);
        if (space >= begin) {
            return space + 1;
        }
        if (fits > begin && Character.isLowSurrogate(value.charAt(fits))) {
            fits--;
        }
        // Always at least one character, or a very narrow box would never come to an end.
        return fits > begin ? fits : after(begin);
    }

    /** The row the cursor is in; at a soft break that is the lower one. */
    private int cursorLine() {
        int line = lines.size() - 1;
        while (line > 0 && lines.get(line).begin > cursor) {
            line--;
        }
        return line;
    }

    /** The last place that is still in this row; the end of a wrapped one is the start of the next. */
    private int lastPlace(int line) {
        Line row = lines.get(line);
        boolean wrapped = line + 1 < lines.size() && lines.get(line + 1).begin == row.end;
        return wrapped && row.end > row.begin ? before(row.end) : row.end;
    }

    /** The place between two characters that is closest to {@code x}. */
    private int placeAt(int line, double x) {
        Line row = lines.get(line);
        int last = lastPlace(line);
        int place = row.begin;
        int left = 0;
        while (place < last) {
            int next = after(place);
            int right = metrics.width(value.substring(row.begin, next));
            if (x < (left + right) / 2.0D) {
                break;
            }
            place = next;
            left = right;
        }
        return place;
    }

    // ------------------------------------------------------------------ scrolling

    /** How much of the text is scrolled out of view at most. */
    public int hidden() {
        return Math.max(0, lines.size() * LINE_HEIGHT + 2 * PADDING - height);
    }

    public double scrolled() {
        return scroll;
    }

    public void scrollTo(double wanted) {
        scroll = Math.max(0.0D, Math.min(wanted, hidden()));
    }

    private int visibleLines() {
        return Math.max(1, (height - 2 * PADDING) / LINE_HEIGHT);
    }

    private void showCursor() {
        int top = cursorLine() * LINE_HEIGHT;
        int room = visibleLines() * LINE_HEIGHT;
        if (top < scroll) {
            scrollTo(top);
        } else if (top + LINE_HEIGHT > scroll + room) {
            scrollTo(top + LINE_HEIGHT - room);
        }
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Draws the rows that are at least partly in view; the caller cuts off what sticks out.
     *
     * @param marked behind the selection
     * @param millis any clock, to have the cursor blink
     */
    public void draw(UiCanvas canvas, int left, int top, int ink, int marked, boolean focused, long millis) {
        int from = Math.min(cursor, anchor);
        int to = Math.max(cursor, anchor);
        int cursorLine = cursorLine();
        int x = left + PADDING;
        for (int index = 0; index < lines.size(); index++) {
            int y = top + PADDING + index * LINE_HEIGHT - (int) Math.round(scroll);
            if (y + LINE_HEIGHT <= top || y >= top + height) {
                continue;
            }
            Line line = lines.get(index);
            int begin = Math.max(from, line.begin);
            int end = Math.min(to, line.end);
            if (begin < end) {
                canvas.fill(x + width(line.begin, begin), y - 1, x + width(line.begin, end), y + LINE_HEIGHT - 1,
                        marked);
            }
            if (line.end > line.begin) {
                canvas.text(value.substring(line.begin, line.end), x, y, ink);
            }
            if (focused && index == cursorLine && millis / BLINK_MILLIS % 2 == 0) {
                int at = x + width(line.begin, cursor);
                canvas.fill(at, y - 1, at + 1, y + LINE_HEIGHT - 1, ink);
            }
        }
    }

    private int width(int begin, int end) {
        return begin == end ? 0 : metrics.width(value.substring(begin, end));
    }
}
