package org.universaltranslator.core.ui;

import org.universaltranslator.core.HudIndicatorCorner;
import org.universaltranslator.core.HudStatus;

/**
 * The translation status in the game: an icon, and one phrase while there is something to say.
 *
 * <p>Drawn by the game and by the preview of the settings screen, so the preview cannot promise
 * anything the game does not show.
 */
public final class HudCapsule {
    private static final int PADDING = 3;
    private static final int GAP = 4;
    private static final int GLYPH_HEIGHT = UiControls.GLYPH_HEIGHT;
    private static final int BACKGROUND = 0xC810161D;
    private static final int TEXT = 0xFFE6EDF3;
    private static final int WORKING = 0xFF7CC4FF;
    private static final int WAITING = 0xFFFFC46B;
    private static final int DONE = 0xFF6BE38A;
    private static final int FAILED = 0xFFFF7B7B;
    private static final int OFF = 0xFFB8C4CF;
    /** How long one of the three dots is the bright one. */
    private static final long STEP_MILLIS = 300L;

    private HudCapsule() {
    }

    /** {@code text} as far as it fits on the screen beside the icon. */
    public static String fit(UiMetrics metrics, String text, int size, int screenWidth) {
        return UiText.ellipsize(metrics, text, Math.max(0, screenWidth - size - GAP - PADDING * 2 - 2));
    }

    /**
     * Where the capsule is.
     *
     * <p>It grows away from the corner it belongs to, so the icon stays where the player put it
     * whatever is written beside it.
     *
     * @param left left edge of the {@code size} x {@code size} square the settings describe
     * @param top  top edge of that square
     * @param text already shortened by {@link #fit}
     */
    public static UiRect place(UiMetrics metrics, HudIndicatorCorner corner, int left, int top, int size,
            String text, int screenWidth, int screenHeight) {
        int width = size + PADDING * 2 + (text.isEmpty() ? 0 : GAP + metrics.width(text) + 1);
        int height = (text.isEmpty() ? size : Math.max(size, GLYPH_HEIGHT)) + PADDING * 2;
        int x = corner.isRight() ? left + size - width : left;
        int y = corner.isBottom() ? top + size - height : top;
        x = Math.max(0, Math.min(screenWidth - width, x));
        y = Math.max(0, Math.min(screenHeight - height, y));
        return new UiRect(x, y, x + width, y + height);
    }

    /**
     * @param idleColor the colour the player chose, used while there is nothing to report
     * @param mirrored  puts the icon on the right, where a capsule in a right corner keeps it
     * @param clock     milliseconds for the moving dots, or a negative number to keep them still
     */
    public static void draw(UiCanvas canvas, UiRect area, HudStatus.State state, int idleColor, int size,
            boolean mirrored, String text, long clock) {
        canvas.softFill(area.left, area.top, area.right, area.bottom, area.height() / 2, BACKGROUND);
        canvas.layer();
        int iconLeft = mirrored ? area.right - PADDING - size : area.left + PADDING;
        icon(canvas, state, iconLeft, area.top + (area.height() - size) / 2, size,
                state == HudStatus.State.IDLE ? idleColor : color(state), clock);
        if (!text.isEmpty()) {
            canvas.text(text, mirrored ? area.left + PADDING + 1 : iconLeft + size + GAP,
                    area.top + (area.height() - GLYPH_HEIGHT + 1) / 2, TEXT);
        }
    }

    static int color(HudStatus.State state) {
        switch (state) {
            case WORKING:
                return WORKING;
            case WAITING:
                return WAITING;
            case FAILED:
                return FAILED;
            case OFF:
                return OFF;
            default:
                return DONE;
        }
    }

    static void icon(UiCanvas canvas, HudStatus.State state, int left, int top, int size, int argb,
            long clock) {
        if (state == HudStatus.State.WORKING) {
            dots(canvas, left, top, size, argb, clock);
            return;
        }
        if (size < 5) {
            // Too small for a shape; the colour alone has to do.
            canvas.fill(left, top, left + size, top + size, argb);
            return;
        }
        boolean large = size >= 7 && size < 10 || size >= 14;
        String[] rows = rows(state, large);
        int scale = size >= 10 ? 2 : 1;
        UiShapes.icon(canvas, rows, left + (size - rows[0].length() * scale) / 2,
                top + (size - rows.length * scale) / 2, scale, argb);
    }

    private static String[] rows(HudStatus.State state, boolean large) {
        switch (state) {
            case WAITING:
                return large ? UiShapes.ARROW : UiShapes.ARROW_SMALL;
            case FAILED:
                return large ? UiShapes.ALERT : UiShapes.ALERT_SMALL;
            case OFF:
                return large ? UiShapes.POWER : UiShapes.POWER_SMALL;
            default:
                return large ? UiShapes.CHECK : UiShapes.CHECK_SMALL;
        }
    }

    private static void dots(UiCanvas canvas, int left, int top, int size, int argb, long clock) {
        int dot = size >= 14 ? 4 : size >= 5 ? 2 : 1;
        int gap = Math.max(1, dot / 2);
        int x = left + (size - dot * 3 - gap * 2) / 2;
        int y = top + (size - dot) / 2;
        for (int index = 0; index < 3; index++) {
            boolean bright = clock < 0L || clock / STEP_MILLIS % 3 == index;
            canvas.fill(x, y, x + dot, y + dot, bright ? argb : argb & 0x00FFFFFF | 0x70000000);
            x += dot + gap;
        }
    }
}
