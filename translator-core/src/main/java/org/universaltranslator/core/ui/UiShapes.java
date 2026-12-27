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
    static final String[] SPEECH = {
            ".#######.",
            "#########",
            "##.#.#.##",
            "#########",
            ".#######.",
            "..##.....",
            "..#......"};

    private UiShapes() {
    }

    /**
     * Fills a rectangle with quarter-circle corners. Rows of equal width are merged, and no pixel is
     * covered twice, so translucent colours stay even.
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
            canvas.fill(left + inset, top + row, right - inset, top + end, argb);
            canvas.fill(left + inset, bottom - end, right - inset, bottom - row, argb);
            row = end;
        }
        if (top + corner < bottom - corner) {
            canvas.fill(left, top + corner, right, bottom - corner, argb);
        }
    }

    /** Pixels cut from each end of the given row, measured at the middle of that row. */
    private static int inset(int radius, int row) {
        double distance = radius - row - 0.5D;
        return radius - (int) Math.round(Math.sqrt(radius * (double) radius - distance * distance));
    }

    static void icon(UiCanvas canvas, String[] rows, int left, int top, int argb) {
        for (int y = 0; y < rows.length; y++) {
            String row = rows[y];
            int x = 0;
            while (x < row.length()) {
                int end = x;
                while (end < row.length() && row.charAt(end) != '.') {
                    end++;
                }
                if (end > x) {
                    canvas.fill(left + x, top + y, left + end, top + y + 1, argb);
                }
                x = end + 1;
            }
        }
    }
}
