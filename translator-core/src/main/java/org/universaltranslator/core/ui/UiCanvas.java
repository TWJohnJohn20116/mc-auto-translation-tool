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

    /** Draws the logo {@code textures/gui/services/<name>.png} as a square of {@code size}. */
    void logo(String name, int left, int top, int size);

    /** Draws one line of plain text without a shadow; {@code y} is the top of the glyphs. */
    void text(String value, int x, int y, int argb);
}
