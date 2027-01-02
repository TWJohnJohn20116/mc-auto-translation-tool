package org.universaltranslator.core.ui;

/** Keyboard intents the panel understands; platforms map their own key codes to these. */
public enum UiKey {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    /** Space. */
    ACTIVATE,
    /** Enter: finishes a text field that has something to finish, and is {@link #ACTIVATE} elsewhere. */
    ENTER,
    /** Tab. */
    NEXT,
    /** Shift+Tab. */
    PREVIOUS
}
