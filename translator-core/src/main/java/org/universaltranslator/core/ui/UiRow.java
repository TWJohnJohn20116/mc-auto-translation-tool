package org.universaltranslator.core.ui;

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

    public static UiRow custom(String id, String label, UiCustomControl control) {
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
        return text == null ? "" : text;
    }
}
