package org.universaltranslator.core.ui;

/** Shapes composed of plain rectangles, the only thing every Minecraft generation can fill. */
public final class UiShapes {
    /** One character per pixel; anything but a dot is drawn. */
    static final String[] MOON = {
            "..##...",
            ".##....",
            "##.....",
            "##.....",
            "###...#",
            ".#####.",
            "..###.."};
    static final String[] SUN = {
            "#..#..#",
            ".......",
            "..###..",
            "#.###.#",
            "..###..",
            ".......",
            "#..#..#"};
    static final String[] POWER = {
            "...#...",
            ".#.#.#.",
            "#..#..#",
            "#..#..#",
            "#.....#",
            ".#...#.",
            "..###.."};
    static final String[] SPEECH = {
            ".#######.",
            "#########",
            "##.#.#.##",
            "#########",
            ".#######.",
            "..##.....",
            "..#......"};

    static final String[] SCOREBOARD = {
            "#########",
            "#########",
            "#.......#",
            "#.##..#.#",
            "#.......#",
            "#.##..#.#",
            "#.......#",
            "#########"};
    static final String[] PLAYERS = {
            ".##...##.",
            ".##...##.",
            ".........",
            "####.####",
            "####.####",
            "####.####",
            ".##...##.",
            ".##...##."};
    static final String[] LETTER = {
            "#########",
            "#########",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "...###..."};
    static final String[] CHEST = {
            ".#######.",
            "#########",
            "#########",
            "....#....",
            "####.####",
            "#########",
            "#########",
            "#########"};
    static final String[] SIGN = {
            "#########",
            "#......##",
            "#########",
            "#....####",
            "#########",
            "....#....",
            "....#....",
            "....#...."};
    static final String[] PUZZLE = {
            "...##....",
            "...##....",
            "########.",
            "#########",
            "#########",
            "########.",
            "###..###.",
            "###..###."};
    static final String[] MENU = {
            "#########",
            "#.......#",
            "#.#####.#",
            "#.......#",
            "#.#####.#",
            "#.......#",
            "#.#####.#",
            "#########"};
    /** The HUD shows its icons in two sizes, because an icon of seven pixels cannot be made smaller. */
    static final String[] CHECK = {
            "......#",
            ".....##",
            "#...##.",
            "##.##..",
            ".###...",
            "..#...."};
    static final String[] CHECK_SMALL = {
            "....#",
            "...##",
            "#.##.",
            "###..",
            ".#..."};
    static final String[] ARROW = {
            "...#...",
            "...#...",
            "...#...",
            "#..#..#",
            ".#.#.#.",
            "..###..",
            "...#..."};
    static final String[] ARROW_SMALL = {
            "..#..",
            "..#..",
            "#.#.#",
            ".###.",
            "..#.."};
    static final String[] ALERT = {
            "##",
            "##",
            "##",
            "##",
            "..",
            "##",
            "##"};
    static final String[] ALERT_SMALL = {
            "#",
            "#",
            "#",
            ".",
            "#"};
    static final String[] POWER_SMALL = {
            "..#..",
            "#.#.#",
            "#.#.#",
            "#...#",
            ".###."};
    /** A held key. */
    static final String[] KEY = {
            ".#######.",
            "#.......#",
            "#...#...#",
            "#..#.#..#",
            "#...#...#",
            "#.......#",
            "#########",
            ".#######."};
    static final String[] CROSS = {
            "#...#",
            ".#.#.",
            "..#..",
            ".#.#.",
            "#...#"};
    static final String[] STROKE = {
            ".....#",
            "....#.",
            "...#..",
            "..#...",
            ".#....",
            "#....."};

    private UiShapes() {
    }

    /**
     * Fills a rectangle with quarter-circle corners, for opaque colours only: the parts overlap.
     *
     * <p>Every part spans the full height between its two corner rows instead of being a thin strip.
     * Minecraft 26.x orders drawing by bounds rounded to whole interface pixels, and a strip thinner
     * than one of those could be sorted underneath the shape it belongs on top of, which showed as
     * hairlines along rounded edges.
     */
    public static void roundFill(UiCanvas canvas, int left, int top, int right, int bottom, int radius,
            int argb) {
        int width = right - left;
        int height = bottom - top;
        if (width <= 0 || height <= 0) {
            return;
        }
        int corner = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        int row = 0;
        while (row < corner) {
            int inset = inset(corner, row);
            int end = row + 1;
            while (end < corner && inset(corner, end) == inset) {
                end++;
            }
            canvas.fill(left + inset, top + row, right - inset, bottom - row, argb);
            row = end;
        }
        if (top + corner < bottom - corner) {
            canvas.fill(left, top + corner, right, bottom - corner, argb);
        }
    }

    /** Like {@link #roundFill}, but no pixel is covered twice, which would show in a translucent colour. */
    public static void softFill(UiCanvas canvas, int left, int top, int right, int bottom, int radius,
            int argb) {
        int width = right - left;
        int height = bottom - top;
        if (width <= 0 || height <= 0) {
            return;
        }
        int corner = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        int row = 0;
        while (row < corner) {
            int inset = inset(corner, row);
            int end = row + 1;
            while (end < corner && inset(corner, end) == inset) {
                end++;
            }
            canvas.fill(left + inset, top + row, right - inset, top + end, argb);
            canvas.fill(left + inset, bottom - end, right - inset, bottom - row, argb);
            row = end;
        }
        if (top + corner < bottom - corner) {
            canvas.fill(left, top + corner, right, bottom - corner, argb);
        }
    }

    /** Fills what {@link #roundFill} leaves of the four corners. */
    public static void corners(UiCanvas canvas, int left, int top, int right, int bottom, int radius, int argb) {
        int corner = Math.max(0, Math.min(radius, Math.min(right - left, bottom - top) / 2));
        for (int row = 0; row < corner; row++) {
            int inset = inset(corner, row);
            if (inset > 0) {
                canvas.fill(left, top + row, left + inset, top + row + 1, argb);
                canvas.fill(right - inset, top + row, right, top + row + 1, argb);
                canvas.fill(left, bottom - row - 1, left + inset, bottom - row, argb);
                canvas.fill(right - inset, bottom - row - 1, right, bottom - row, argb);
            }
        }
    }

    /** Pixels cut from each end of the given row, measured at the middle of that row. */
    private static int inset(int radius, int row) {
        double distance = radius - row - 0.5D;
        return radius - (int) Math.round(Math.sqrt(radius * (double) radius - distance * distance));
    }

    static void frame(UiCanvas canvas, UiRect area, int argb) {
        canvas.fill(area.left, area.top, area.right, area.top + 1, argb);
        canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, argb);
        canvas.fill(area.left, area.top + 1, area.left + 1, area.bottom - 1, argb);
        canvas.fill(area.right - 1, area.top + 1, area.right, area.bottom - 1, argb);
    }

    static void dashedFrame(UiCanvas canvas, UiRect area, int argb) {
        for (int x = area.left; x < area.right; x += 4) {
            int end = Math.min(x + 2, area.right);
            canvas.fill(x, area.top, end, area.top + 1, argb);
            canvas.fill(x, area.bottom - 1, end, area.bottom, argb);
        }
        for (int y = area.top; y < area.bottom; y += 4) {
            int end = Math.min(y + 2, area.bottom);
            canvas.fill(area.left, y, area.left + 1, end, argb);
            canvas.fill(area.right - 1, y, area.right, end, argb);
        }
    }

    static void icon(UiCanvas canvas, String[] rows, int left, int top, int argb) {
        icon(canvas, rows, left, top, 1, argb);
    }

    /** @param scale how many interface pixels one character stands for */
    static void icon(UiCanvas canvas, String[] rows, int left, int top, int scale, int argb) {
        for (int y = 0; y < rows.length; y++) {
            String row = rows[y];
            int x = 0;
            while (x < row.length()) {
                int end = x;
                while (end < row.length() && row.charAt(end) != '.') {
                    end++;
                }
                if (end > x) {
                    canvas.fill(left + x * scale, top + y * scale, left + end * scale, top + (y + 1) * scale,
                            argb);
                }
                x = end + 1;
            }
        }
    }
}
