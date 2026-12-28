package org.universaltranslator.core.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * One setting: a label on the left and the control that changes it on the right.
 *
 * <p>A row owns no value. It reads and writes through the closures it was built with, so the draft
 * stays the only copy of the state and a change made elsewhere shows up on the next frame.
 */
public final class UiRow {
    enum Kind { TOGGLE, CHOICE, STEPPER, ACTION, TEXT, INFO, CUSTOM }

    /** A small button that belongs to a row and does something other than the row itself. */
    static final class Button {
        final Supplier<String> caption;
        final BooleanSupplier shown;
        final Runnable action;

        private Button(Supplier<String> caption, BooleanSupplier shown, Runnable action) {
            this.caption = caption;
            this.shown = shown;
            this.action = action;
        }
    }

    final Kind kind;
    final String id;
    final String label;
    String hint = "";
    BooleanSupplier visible = () -> true;
    BooleanSupplier enabled = () -> true;
    BooleanSupplier checked;
    Runnable action;
    String[] options;
    IntSupplier number;
    IntConsumer change;
    int minimum;
    int maximum;
    Supplier<String> value = () -> "";
    UiCustomControl custom;
    /** Null for a row with the usual label and control. */
    UiBlock block;
    /** How many rows with the same number share one line. */
    int columns = 1;
    boolean pinned;
    /** A text row whose content is covered while it is typed. */
    boolean secret;
    boolean multiline;
    /** What the enter key does in a text row; null when it does nothing. */
    Runnable submit;
    BooleanSupplier missing = () -> false;
    private Supplier<String> placeholder;
    /** From left to right; which of them are shown may change from one frame to the next. */
    final List<Button> buttons = new ArrayList<Button>(2);

    private UiRow(Kind kind, String id, String label) {
        this.kind = kind;
        this.id = id;
        this.label = label == null ? "" : label;
    }

    public static UiRow toggle(String id, String label, BooleanSupplier checked, Runnable flip) {
        UiRow row = new UiRow(Kind.TOGGLE, id, label);
        row.checked = checked;
        row.action = flip;
        return row;
    }

    /**
     * @param selected index into {@code options}, or -1 when the stored value is none of them; the
     *                 text from {@link #value(Supplier)} is shown in that case
     */
    public static UiRow choice(String id, String label, String[] options, IntSupplier selected,
            IntConsumer select) {
        UiRow row = new UiRow(Kind.CHOICE, id, label);
        row.options = options.clone();
        row.number = selected;
        row.change = select;
        return row;
    }

    public static UiRow stepper(String id, String label, int minimum, int maximum, IntSupplier current,
            IntConsumer change) {
        UiRow row = new UiRow(Kind.STEPPER, id, label);
        row.minimum = minimum;
        row.maximum = maximum;
        row.number = current;
        row.change = change;
        return row;
    }

    public static UiRow action(String id, String label, Runnable action) {
        UiRow row = new UiRow(Kind.ACTION, id, label);
        row.action = action;
        return row;
    }

    /** A framed area for the platform's own text box, which keeps IME input and the clipboard. */
    public static UiRow text(String id, String label, Supplier<String> current) {
        UiRow row = new UiRow(Kind.TEXT, id, label);
        row.value = current;
        return row;
    }

    /** Read-only text across the whole row. */
    public static UiRow info(String id, Supplier<String> text) {
        UiRow row = new UiRow(Kind.INFO, id, "");
        row.value = text;
        return row;
    }

    static UiRow custom(String id, String label, UiCustomControl control) {
        UiRow row = new UiRow(Kind.CUSTOM, id, label);
        row.custom = control;
        return row;
    }

    /** Longer explanation; it is also the placeholder of an empty text row. */
    public UiRow hint(String text) {
        hint = text == null ? "" : text;
        return this;
    }

    public UiRow visibleWhen(BooleanSupplier condition) {
        visible = condition;
        return this;
    }

    public UiRow enabledWhen(BooleanSupplier condition) {
        enabled = condition;
        return this;
    }

    /** Current value as text: beside an action, for an unlisted choice, and for narration. */
    public UiRow value(Supplier<String> text) {
        value = text;
        return this;
    }

    UiRow block(UiBlock drawing) {
        block = drawing;
        return this;
    }

    UiRow columns(int count) {
        columns = count;
        return this;
    }

    /** Leaves the drawing to the header of the page for as long as there is room for one. */
    UiRow pinned() {
        pinned = true;
        return this;
    }

    /** Covers what is typed and keeps it from the narrator. */
    UiRow secret() {
        secret = true;
        return this;
    }

    UiRow multiline() {
        multiline = true;
        return this;
    }

    UiRow submit(Runnable finish) {
        submit = finish;
        return this;
    }

    /** Marks the field while a value the service cannot do without is absent. */
    UiRow missingWhen(BooleanSupplier condition) {
        missing = condition;
        return this;
    }

    /** What an empty field shows; the hint unless something else is given. */
    UiRow placeholder(Supplier<String> text) {
        placeholder = text;
        return this;
    }

    String placeholderText() {
        return placeholder == null ? hint : placeholder.get();
    }

    UiRow button(final String caption, BooleanSupplier shown, Runnable action) {
        return button(() -> caption, shown, action);
    }

    /** Adds a button to the right of those the row has already. */
    UiRow button(Supplier<String> caption, BooleanSupplier shown, Runnable action) {
        buttons.add(new Button(caption, shown, action));
        return this;
    }

    boolean focusable() {
        return kind != Kind.INFO && kind != Kind.CUSTOM && enabled.getAsBoolean();
    }

    /** The current value as the narrator should say it. */
    String spokenValue() {
        if (kind == Kind.STEPPER) {
            return Integer.toString(number.getAsInt());
        }
        if (kind == Kind.CHOICE) {
            int selected = number.getAsInt();
            if (selected >= 0 && selected < options.length) {
                return options[selected];
            }
        }
        String text = value.get();
        if (kind == Kind.TEXT) {
            if (text == null || text.isEmpty()) {
                return placeholderText();
            }
            return secret ? "****" : text;
        }
        return text == null ? "" : text;
    }
}
