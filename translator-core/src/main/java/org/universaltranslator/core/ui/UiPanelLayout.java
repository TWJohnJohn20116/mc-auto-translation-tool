package org.universaltranslator.core.ui;

/**
 * Geometry of the panel: header, sidebar, scrolling rows, pinned note and footer.
 *
 * <p>The header and the footer are fixed bands and only the rows between them give way, so Save and
 * Cancel stay on screen at every window size and GUI scale instead of being pushed out by the form.
 */
public final class UiPanelLayout {
    static final int HEADER_HEIGHT = 20;
    static final int FOOTER_HEIGHT = 26;
    static final int NOTE_HEIGHT = 25;
    static final int ROW_HEIGHT = 20;
    static final int MAX_WIDTH = 470;
    static final int MAX_HEIGHT = 310;
    /** Below this height the note gives its room to the rows. */
    private static final int NOTE_MINIMUM_PANEL = 130;

    public final UiRect panel;
    public final UiRect sidebar;
    public final UiRect content;
    public final UiRect note;
    public final int headerBottom;
    public final int footerTop;

    private UiPanelLayout(UiRect panel, UiRect sidebar, UiRect content, UiRect note,
            int headerBottom, int footerTop) {
        this.panel = panel;
        this.sidebar = sidebar;
        this.content = content;
        this.note = note;
        this.headerBottom = headerBottom;
        this.footerTop = footerTop;
    }

    /**
     * @param wantedSidebar width the longest page title needs; 0 for a screen with a single page
     * @param hasNote       whether the current page has anything to pin under its rows
     */
    public static UiPanelLayout calculate(int screenWidth, int screenHeight, int wantedSidebar,
            boolean hasNote) {
        // Some of the game stays visible around the panel, unless the window has no room to spare.
        int marginX = screenWidth >= 300 ? screenWidth / 24 : 2;
        int marginY = screenHeight >= 220 ? screenHeight / 20 : 2;
        int width = Math.max(40, Math.min(MAX_WIDTH, screenWidth - marginX * 2));
        int height = Math.max(HEADER_HEIGHT + FOOTER_HEIGHT + ROW_HEIGHT,
                Math.min(MAX_HEIGHT, screenHeight - marginY * 2));
        int left = Math.max(0, (screenWidth - width) / 2);
        int top = Math.max(0, (screenHeight - height) / 2);
        int right = left + width;
        int bottom = top + height;
        int headerBottom = top + HEADER_HEIGHT;
        int footerTop = bottom - FOOTER_HEIGHT;
        int sidebarWidth = wantedSidebar <= 0 ? 0 : Math.min(wantedSidebar, width * 3 / 10);
        int contentLeft = left + sidebarWidth;
        int noteTop = hasNote && height >= NOTE_MINIMUM_PANEL ? footerTop - NOTE_HEIGHT : footerTop;
        return new UiPanelLayout(new UiRect(left, top, right, bottom),
                new UiRect(left, headerBottom, contentLeft, footerTop),
                new UiRect(contentLeft, headerBottom, right, noteTop),
                new UiRect(contentLeft, noteTop, right, footerTop), headerBottom, footerTop);
    }
}
