package org.universaltranslator.core.ui;

import java.util.List;
import java.util.function.Supplier;

/** One sidebar entry: its rows plus the note pinned under them. */
public final class UiPage {
    final String id;
    final String title;
    final Supplier<List<UiRow>> rows;
    private Supplier<String> note = () -> "";
    boolean pinnedNote;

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

    String noteText() {
        String value = note.get();
        return value == null ? "" : value;
    }
}
