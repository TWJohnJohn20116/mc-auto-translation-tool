package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** Keys and typed text. Up to Minecraft 1.21.11 a typed character comes with its modifiers. */
final class GameInput {
    static final int KEY_U = InputConstants.KEY_U;
    static final int KEY_F8 = InputConstants.KEY_F8;
    static final int KEY_LEFT_ALT = InputConstants.KEY_LALT;

    private GameInput() {
    }

    /** A key the player can change in the controls, among the other keys without a group. */
    static KeyMapping key(String name, int code) {
        return new KeyMapping(name, code, KeyMapping.Category.MISC);
    }

    /** Types one character into a widget, which only takes it while it has the keyboard. */
    static void type(AbstractWidget box, int character) {
        box.charTyped(new CharacterEvent(character, 0));
    }

    /** Has a text box show a star in place of every character. */
    static void mask(EditBox box) {
        box.addFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
    }
}
