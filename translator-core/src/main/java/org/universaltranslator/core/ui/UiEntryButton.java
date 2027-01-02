package org.universaltranslator.core.ui;

/** The icon button that opens the settings, drawn in the style of the settings themselves. */
public final class UiEntryButton {
    private static final int RADIUS = 5;

    private UiEntryButton() {
    }

    public static void draw(UiCanvas canvas, UiTheme theme, UiRect area, boolean highlighted) {
        canvas.roundFill(area.left, area.top, area.right, area.bottom, RADIUS,
                highlighted ? theme.accent : theme.border);
        canvas.roundFill(area.left + 1, area.top + 1, area.right - 1, area.bottom - 1, RADIUS - 1,
                highlighted ? theme.controlHover : theme.chrome);
        UiShapes.icon(canvas, UiShapes.SPEECH,
                area.left + (area.width() - UiShapes.SPEECH[0].length() + 1) / 2,
                area.top + (area.height() - UiShapes.SPEECH.length + 1) / 2, theme.accent);
    }
}
