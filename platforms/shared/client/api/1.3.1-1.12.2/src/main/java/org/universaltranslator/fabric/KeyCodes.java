package org.universaltranslator.fabric;

import org.lwjgl.input.Keyboard;

/**
 * The numbers the game gives its keys before Minecraft 1.13, under the names the later versions have for theirs.
 *
 * <p>LWJGL 2 numbers the keys in another way than GLFW, and the game stores these numbers.
 */
final class KeyCodes {
    static final int GLFW_MOUSE_BUTTON_LEFT = 0;
    static final int GLFW_KEY_BACKSPACE = Keyboard.KEY_BACK;
    static final int GLFW_KEY_DELETE = Keyboard.KEY_DELETE;
    static final int GLFW_KEY_DOWN = Keyboard.KEY_DOWN;
    static final int GLFW_KEY_END = Keyboard.KEY_END;
    static final int GLFW_KEY_ENTER = Keyboard.KEY_RETURN;
    static final int GLFW_KEY_ESCAPE = Keyboard.KEY_ESCAPE;
    static final int GLFW_KEY_F8 = Keyboard.KEY_F8;
    static final int GLFW_KEY_HOME = Keyboard.KEY_HOME;
    static final int GLFW_KEY_KP_ENTER = Keyboard.KEY_NUMPADENTER;
    static final int GLFW_KEY_LEFT = Keyboard.KEY_LEFT;
    static final int GLFW_KEY_LEFT_ALT = Keyboard.KEY_LMENU;
    static final int GLFW_KEY_PAGE_DOWN = Keyboard.KEY_NEXT;
    static final int GLFW_KEY_PAGE_UP = Keyboard.KEY_PRIOR;
    static final int GLFW_KEY_RIGHT = Keyboard.KEY_RIGHT;
    static final int GLFW_KEY_SPACE = Keyboard.KEY_SPACE;
    static final int GLFW_KEY_TAB = Keyboard.KEY_TAB;
    static final int GLFW_KEY_U = Keyboard.KEY_U;
    static final int GLFW_KEY_UP = Keyboard.KEY_UP;

    private KeyCodes() {
    }
}
