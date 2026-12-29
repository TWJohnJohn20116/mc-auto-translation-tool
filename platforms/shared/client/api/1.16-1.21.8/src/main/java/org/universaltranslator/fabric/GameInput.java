package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;

/** Keys and typed text. Up to Minecraft 1.21.8 a key names its group by a text and a character is a {@code char}. */
final class GameInput {
    // The game has names of its own for these only from Minecraft 1.17.1 on.
    static final int KEY_U = GLFW.GLFW_KEY_U;
    static final int KEY_F8 = GLFW.GLFW_KEY_F8;
    static final int KEY_LEFT_ALT = GLFW.GLFW_KEY_LEFT_ALT;

    private GameInput() {
    }

    /** A key the player can change in the controls, among the other keys without a group. */
    static KeyMapping key(String name, int code) {
        // Minecraft 1.16.1 has no constant for this group yet.
        return new KeyMapping(name, code, "key.categories.misc");
    }

    /** Types one character into a widget, which only takes it while it has the keyboard. */
    static void type(AbstractWidget box, int character) {
        for (char part : Character.toChars(character)) {
            box.charTyped(part, 0);
        }
    }

    /** Has a text box show a star in place of every character. */
    static void mask(EditBox box) {
        box.setFormatter((text, offset) -> Texts.plain(String.join("", Collections.nCopies(text.length(), "*"))));
    }
}
