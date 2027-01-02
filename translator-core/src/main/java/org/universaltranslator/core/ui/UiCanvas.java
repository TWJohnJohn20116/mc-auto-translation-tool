package org.universaltranslator.core.ui;

/**
 * The few drawing calls that every supported Minecraft generation offers.
 *
 * <p>The self-drawn screens are built from nothing else, so one implementation can serve every
 * platform: an adapter maps these to {@code drawRect}/{@code drawString} on the oldest clients and to
 * {@code GuiGraphicsExtractor} on the newest.
 */
public interface UiCanvas {
    /** Fills {@code left..right} x {@code top..bottom}, both ends exclusive, with an ARGB colour. */
    void fill(int left, int top, int right, int bottom, int argb);

    /**
     * Fills a rectangle with rounded corners in an opaque colour. An adapter may override this to round at the resolution
     * of the display instead of whole interface pixels.
     */
    default void roundFill(int left, int top, int right, int bottom, int radius, int argb) {
        UiShapes.roundFill(this, left, top, right, bottom, radius, argb);
    }

    /** Like {@link #roundFill}, for a colour that lets the background through. */
    default void softFill(int left, int top, int right, int bottom, int radius, int argb) {
        UiShapes.softFill(this, left, top, right, bottom, radius, argb);
    }

    /** Paints over what a rectangle with rounded corners leaves of its bounds, to round off a picture. */
    default void corners(int left, int top, int right, int bottom, int radius, int argb) {
        UiShapes.corners(this, left, top, right, bottom, radius, argb);
    }

    /**
     * Keeps everything drawn from here on above what is there already. Only needed for shapes smaller
     * than an interface pixel, which not every client draws in the order of the calls.
     */
    default void layer() {
    }

    /**
     * Shows a part of a larger drawing.
     *
     * @param window  where it appears; nothing outside is touched
     * @param originX what of the drawing is at the left edge of the window
     * @param originY what of the drawing is at its top edge
     * @param scale   size of an interface pixel of the drawing
     * @param drawing draws in its own coordinates, on this canvas
     */
    void view(UiRect window, int originX, int originY, float scale, Runnable drawing);

    /** A landscape with the hotbar, the hearts and the food as the game shows them on a screen of that size. */
    void gameScene(int width, int height);

    /** Draws the logo {@code textures/gui/services/<name>.png} as a square of {@code size}. */
    void logo(String name, int left, int top, int size);

    /** Draws one line of plain text without a shadow; {@code y} is the top of the glyphs. */
    void text(String value, int x, int y, int argb);
}
