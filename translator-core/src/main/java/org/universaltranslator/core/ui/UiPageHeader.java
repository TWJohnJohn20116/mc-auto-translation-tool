package org.universaltranslator.core.ui;

/** The part of a page that stays in place while the rows below it scroll. */
interface UiPageHeader {
    /**
     * @return 0 when there is no room for it; the rows it would have drawn are then listed like any
     *         other row, so nothing becomes unreachable
     */
    int height(int width, int height);

    /** Draws the {@linkplain UiRow#pinned() pinned} rows of the page. */
    void draw(UiPanel.Stage stage, UiRect area);
}
