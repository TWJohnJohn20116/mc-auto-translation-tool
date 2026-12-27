package org.universaltranslator.core.ui;

/** The title-screen button that opens the settings, drawn in the style of the settings themselves. */
public final class UiEntryButton {
    private static final int RADIUS = 5;
    private static final int ICON_WIDTH = 9;
    private static final int SIDE = 8;
    private static final int GAP = 6;

    private UiEntryButton() {
    }

    /** Width that fits the label, but never more than {@code maximum}. */
    public static int width(UiMetrics metrics, String label, int maximum) {
        return Math.min(maximum, SIDE + ICON_WIDTH + GAP + metrics.width(label) + SIDE);
    }

    public static void draw(UiCanvas canvas, UiMetrics metrics, UiTheme theme, UiRect area, String label,
            boolean highlighted) {
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                highlighted ? theme.accent : theme.border);
        canvas.roundFill(area.left + 1, area.top + 1, area.right - 1, area.bottom - 1, RADIUS - 1,
                highlighted ? theme.controlHover : theme.chrome);
        int middle = area.top + area.height() / 2;
        UiShapes.icon(canvas, UiShapes.SPEECH, area.left + SIDE, middle - 3, theme.accent);
        int textLeft = area.left + SIDE + ICON_WIDTH + GAP;
        canvas.text(UiText.ellipsize(metrics, label, area.right - SIDE - textLeft), textLeft, middle - 4,
                theme.text);
    }
}
