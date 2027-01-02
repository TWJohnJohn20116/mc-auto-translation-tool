package org.universaltranslator.core.ui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** One sidebar entry: its rows plus the note pinned under them. */
public final class UiPage {
    final String id;
    final String title;
    final Supplier<List<UiRow>> rows;
    private Supplier<String> note = () -> "";
    boolean pinnedNote;
    /** Null for a page that is only a list of rows. */
    UiPageLayout layout;
    /** Null for a page whose rows all scroll. */
    UiPageHeader header;
    /** Which of its sub-pages the page shows; each keeps a scroll position of its own. */
    Supplier<String> view = () -> "";
    BooleanSupplier back = () -> false;
    /** The question on show, or null; {@link #back} takes it away without an answer. */
    Supplier<UiDialog> dialog = () -> null;

    public UiPage(String id, String title, Supplier<List<UiRow>> rows) {
        this.id = id;
        this.title = title;
        this.rows = rows;
    }

    /** Explanatory text; a hovered row's own hint takes its place. */
    public UiPage note(Supplier<String> value) {
        note = value;
        return this;
    }

    /** A note that must stay readable, so no row hint replaces it (the API privacy notice). */
    public UiPage warning(Supplier<String> value) {
        note = value;
        pinnedNote = true;
        return this;
    }

    /** Draws the rows with {@code arrangement} whenever the window is large enough for it. */
    UiPage arrangedBy(UiPageLayout arrangement) {
        layout = arrangement;
        return this;
    }

    UiPage headedBy(UiPageHeader fixed) {
        header = fixed;
        return this;
    }

    /**
     * @param current name of the sub-page on show
     * @param leave   returns to the main one; false when that is already on show
     */
    UiPage views(Supplier<String> current, BooleanSupplier leave) {
        view = current;
        back = leave;
        return this;
    }

    UiPage asking(Supplier<UiDialog> question) {
        dialog = question;
        return this;
    }

    String noteText() {
        String value = note.get();
        return value == null ? "" : value;
    }
}
