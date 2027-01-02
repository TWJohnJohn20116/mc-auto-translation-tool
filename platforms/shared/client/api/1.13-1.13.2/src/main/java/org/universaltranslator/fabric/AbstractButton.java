package org.universaltranslator.fabric;

import org.lwjgl.glfw.GLFW;

/** A button that can be pressed, which the game has as a class of its own since Minecraft 1.14. */
abstract class AbstractButton extends AbstractWidget {
    AbstractButton(int x, int y, int width, int height, String message) {
        super(x, y, width, height, message);
    }

    public abstract void onPress();

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        playDownSound();
        onPress();
        return true;
    }
}
