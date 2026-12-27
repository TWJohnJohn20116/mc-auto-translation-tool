package org.universaltranslator.core.ui;

/** A question above the page that has to be answered before anything else, asked before a deletion. */
final class UiDialog {
    static final int NOTHING = 0;
    static final int CANCEL = 1;
    static final int CONFIRM = 2;

    /** Of what is deleted, as for {@link UiCanvas#logo}. */
    final String logo;
    final String title;
    final String text;
    final String cancelLabel;
    final String confirmLabel;
    final Runnable confirm;
    /** The button that has the keyboard. */
    int focus = NOTHING;

    UiDialog(String logo, String title, String text, String cancelLabel, String confirmLabel, Runnable confirm) {
        this.logo = logo;
        this.title = title;
        this.text = text;
        this.cancelLabel = cancelLabel;
        this.confirmLabel = confirmLabel;
        this.confirm = confirm;
    }
}
