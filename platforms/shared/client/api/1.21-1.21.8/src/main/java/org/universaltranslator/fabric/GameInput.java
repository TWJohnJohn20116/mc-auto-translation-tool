package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** Keys and typed text. Up to Minecraft 1.21.8 a key names its group by a text and a character is a {@code char}. */
final class GameInput {
    private GameInput() {
    }

    /** A key the player can change in the controls, among the other keys without a group. */
    static KeyMapping key(String name, int code) {
        return new KeyMapping(name, code, KeyMapping.CATEGORY_MISC);
    }

    /** Types one character into a widget, which only takes it while it has the keyboard. */
    static void type(AbstractWidget box, int character) {
        for (char part : Character.toChars(character)) {
            box.charTyped(part, 0);
        }
    }

    /** Has a text box show a star in place of every character. */
    static void mask(EditBox box) {
        box.setFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
    }
}
