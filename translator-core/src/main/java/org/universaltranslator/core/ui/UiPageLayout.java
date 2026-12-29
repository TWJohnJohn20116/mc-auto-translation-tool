package org.universaltranslator.core.ui;

/**
 * Draws the rows of a page its own way instead of one below the other.
 *
 * <p>The rows stay the model: keyboard focus, narration and the unsaved-change count work on them
 * whichever way they are drawn, so a layout only decides where things go and what they look like.
 */
interface UiPageLayout {
    /** @return false when the area is too small; the page then falls back to its plain, scrolling rows */
    boolean fits(int width, int height);

    /**
     * Whether the note under the page is still wanted; a layout that says it itself, or has no height
     * to spare, gets the room.
     *
     * @param height height of the page without the note
     */
    default boolean needsNote(int height) {
        return true;
    }

    void draw(UiPanel.Stage stage, UiRect area);

    /** Moves a list of its own by some lines, for a layout that has one. */
    default void scroll(int lines) {
    }
}
