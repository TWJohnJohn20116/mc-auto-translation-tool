package org.universaltranslator.fabric;

/** Makes the sound of a button that was pressed. */
final class WidgetSound {
    private WidgetSound() {
    }

    static void play(AbstractWidget widget) {
        widget.playDownSound();
    }
}
