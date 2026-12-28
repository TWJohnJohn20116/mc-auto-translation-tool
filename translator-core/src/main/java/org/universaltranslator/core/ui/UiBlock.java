package org.universaltranslator.core.ui;

/**
 * Draws one row across its whole width instead of a label on the left and a control on the right.
 *
 * <p>The row stays what it is, a choice or a text field, so the keyboard, the narrator and the
 * unsaved-change count need not know that it looks different.
 */
interface UiBlock {
    /** @param room height of the area the rows scroll in, for a block that uses what is left of it */
    int height(int room);

    /** The least width it can share a line with others at; below that it gets a line to itself. */
    default int minimumWidth() {
        return 0;
    }

    void draw(UiPanel.Stage stage, UiRow row, UiRect area);
}
