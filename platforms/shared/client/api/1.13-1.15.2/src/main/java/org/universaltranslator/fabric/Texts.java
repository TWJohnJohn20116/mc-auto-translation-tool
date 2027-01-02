package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/**
 * Makes texts of the game and reads them in the order they are drawn in.
 *
 * <p>Before Minecraft 1.16 the game draws nothing but strings; see {@link ColoredText}.
 */
final class Texts {
    private Texts() {
    }

    static Component literal(String text) {
        return new TextComponent(text);
    }

    static Component styled(String text, Style style) {
        // A text gives its style to the ones it is appended to, so it needs one that is used nowhere else.
        return literal(text).setStyle(style.flatCopy());
    }

    static Component translatable(String key, Object... arguments) {
        return new TranslatableComponent(key, arguments);
    }

    static Component empty() {
        return new TextComponent("");
    }

    static FormattedCharSequence ordered(Component text) {
        return ColoredText.of(text);
    }

    /** What the formatter of a text box has to answer for unformatted text. */
    static String plain(String text) {
        return text;
    }
}
