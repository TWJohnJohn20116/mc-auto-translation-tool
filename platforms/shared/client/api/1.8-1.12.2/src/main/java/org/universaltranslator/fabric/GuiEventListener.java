package org.universaltranslator.fabric;

/** A part of a screen that gets its input; the game has a type of the same name from Minecraft 1.13 on. */
interface GuiEventListener {
    default boolean mouseClicked(double x, double y, int button) {
        return false;
    }

    default boolean mouseReleased(double x, double y, int button) {
        return false;
    }

    default boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        return false;
    }

    default boolean keyPressed(int key, int scancode, int modifiers) {
        return false;
    }

    default boolean charTyped(char character, int modifiers) {
        return false;
    }
}
