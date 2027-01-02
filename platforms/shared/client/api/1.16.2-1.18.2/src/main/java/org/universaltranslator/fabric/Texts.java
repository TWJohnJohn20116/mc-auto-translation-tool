package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.FormattedCharSequence;

/**
 * Makes texts of the game and reads them in the order they are drawn in.
 *
 * <p>Up to Minecraft 1.18.2 every kind of text is a class of its own.
 */
final class Texts {
    private Texts() {
    }

    static MutableComponent literal(String text) {
        return new TextComponent(text);
    }

    static MutableComponent styled(String text, Style style) {
        return literal(text).setStyle(style);
    }

    static MutableComponent translatable(String key, Object... arguments) {
        return new TranslatableComponent(key, arguments);
    }

    static MutableComponent empty() {
        return new TextComponent("");
    }

    static FormattedCharSequence ordered(Component text) {
        return text.getVisualOrderText();
    }

    /** What the formatter of a text box has to answer for unformatted text. */
    static FormattedCharSequence plain(String text) {
        return FormattedCharSequence.forward(text, Style.EMPTY);
    }
}
