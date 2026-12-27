package org.universaltranslator.core.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** A text box the platform has to provide for the text row of the same id. */
public final class UiField {
    public enum Kind {
        LINE,
        /** Typed characters are covered and never read out. */
        SECRET,
        /** Several lines; the enter key and the up and down arrows belong to the text. */
        AREA
    }

    public final String id;
    public final String label;
    public final Kind kind;
    public final int maxLength;
    public final Supplier<String> read;
    public final Consumer<String> write;

    public UiField(String id, String label, Kind kind, int maxLength, Supplier<String> read,
            Consumer<String> write) {
        this.id = id;
        this.label = label;
        this.kind = kind;
        this.maxLength = maxLength;
        this.read = read;
        this.write = write;
    }
}
