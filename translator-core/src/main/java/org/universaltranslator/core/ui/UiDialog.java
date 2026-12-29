package org.universaltranslator.core.ui;

import java.util.function.Supplier;

/** A question above the page that has to be answered before anything else, asked before a deletion. */
final class UiDialog {
    static final int NOTHING = 0;
    static final int CANCEL = 1;
    static final int CONFIRM = 2;
    static final int OPTION = 3;

    /** Of what is deleted, as for {@link UiCanvas#logo}, or null. */
    final String logo;
    final String title;
    final String text;
    final String cancelLabel;
    /** Changes with the {@link #option}. */
    final Supplier<String> confirmLabel;
    final Runnable confirm;
    /** A switch between the text and the buttons, or null. */
    UiRow option;
    /** The button that has the keyboard. */
    int focus = NOTHING;

    UiDialog(String logo, String title, String text, String cancelLabel, final String confirmLabel,
            Runnable confirm) {
        this(logo, title, text, cancelLabel, () -> confirmLabel, confirm);
    }

    UiDialog(String logo, String title, String text, String cancelLabel, Supplier<String> confirmLabel,
            Runnable confirm) {
        this.logo = logo;
        this.title = title;
        this.text = text;
        this.cancelLabel = cancelLabel;
        this.confirmLabel = confirmLabel;
        this.confirm = confirm;
    }
}
