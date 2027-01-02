package org.universaltranslator.fabric;

import net.minecraft.client.resources.language.I18n;

/** Makes texts of the game and reads them in the order they are drawn in; see {@link Component}. */
final class Texts {
    private Texts() {
    }

    static Component literal(String text) {
        return new Component(text);
    }

    static Component styled(String text, Style style) {
        return literal(text).setStyle(style.flatCopy());
    }

    static Component translatable(String key, Object... arguments) {
        // Without arguments the game takes the text as it is, so a percent sign is still there twice.
        return literal(arguments.length == 0 ? I18n.get(key).replace("%%", "%") : I18n.get(key, arguments));
    }

    static Component empty() {
        return literal("");
    }

    static FormattedCharSequence ordered(Component text) {
        return ColoredText.of(text);
    }

    /** What the formatter of a text box has to answer for unformatted text. */
    static String plain(String text) {
        return text;
    }
}
