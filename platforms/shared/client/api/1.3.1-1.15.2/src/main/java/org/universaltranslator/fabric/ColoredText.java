package org.universaltranslator.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;

/**
 * Text with its styles for every character.
 *
 * <p>Before Minecraft 1.16 a component becomes a string with formatting codes before it is drawn, and only such strings
 * reach the font. This reads the styles back out of one, so that its translation gets them as in later versions.
 */
public final class ColoredText implements FormattedCharSequence {
    private static final char CODE = '\u00a7';
    /** What follows it, in the order of {@link ChatFormatting}. */
    private static final String CODES = "0123456789abcdefklmnor";

    private final StringBuilder text = new StringBuilder();
    /** For every character of {@link #text}. */
    private final List<Style> styles = new ArrayList<Style>();

    private ColoredText() {
    }

    static FormattedCharSequence of(Component component) {
        ColoredText result = new ColoredText();
        // Visits the component and everything in it, each with the style of those around it.
        // Up to Minecraft 1.8.1 the game does not say that these are components.
        for (Object each : component) {
            Component part = (Component) each;
            result.append(part.getContents(), part.getStyle().flatCopy());
        }
        return result;
    }

    /** The string with formatting codes that draws {@code component}. */
    static String codes(Component component) {
        return formatted(of(component));
    }

    private static ColoredText of(String formatted) {
        ColoredText result = new ColoredText();
        result.append(formatted, Styles.empty());
        return result;
    }

    /** A component that is drawn like {@code formatted}. */
    public static Component component(String formatted) {
        ColoredText characters = of(formatted);
        Component line = Texts.empty();
        int start = 0;
        while (start < characters.text.length()) {
            int end = characters.runFrom(start);
            line.append(Texts.styled(characters.text.substring(start, end), characters.styles.get(start)));
            start = end;
        }
        return line;
    }

    /** Translates what the game is about to draw or measure; the answer is {@code text} when nothing changed. */
    public static String translate(String text) {
        if (text == null || text.indexOf(CODE) < 0) {
            return RenderedTextBridge.translate(text);
        }
        // Drawing and measuring ask for the same line, and most lines are there again in the next frame.
        if (!FabricTranslationRuntime.renderTranslationActive() || TranslationRenderContext.isTextInput()
                || TranslationRenderContext.isTranslatedResult(text)
                || TranslationRenderContext.isUnchangedResult(text)) {
            return text;
        }
        ColoredText characters = of(text);
        FormattedCharSequence translated = RenderedTextBridge.translate(characters);
        if (translated == characters) {
            TranslationRenderContext.rememberUnchanged(text);
            return text;
        }
        String result = formatted(translated);
        TranslationRenderContext.rememberTranslation(result);
        return result;
    }

    /** Translates the lines of an item's tooltip together; the answer is {@code lines} when nothing changed. */
    public static List<String> translateItemTooltip(List<String> lines) {
        if (lines == null || lines.isEmpty() || !FabricTranslationRuntime.renderTranslationActive()) {
            return lines;
        }
        List<Component> components = new ArrayList<Component>(lines.size());
        for (String line : lines) {
            components.add(component(line));
        }
        List<Component> translated = RenderedTextBridge.translateItemTooltip(components);
        if (translated == components) {
            return lines;
        }
        List<String> result = new ArrayList<String>(lines);
        for (int index = 0; index < result.size(); index++) {
            if (translated.get(index) != components.get(index)) {
                String line = formatted(of(translated.get(index)));
                // The font would take it for a line that still has to be translated. Up to Minecraft 1.11.2 the game
                // puts a colour in front of it, and only the characters are still the same then.
                TranslationRenderContext.rememberTranslation(line);
                TranslationRenderContext.rememberTranslation(translated.get(index).getString());
                result.set(index, line);
            }
        }
        return result;
    }

    /** The string the game draws for {@code characters}. */
    private static String formatted(FormattedCharSequence characters) {
        StringBuilder result = new StringBuilder();
        Style[] current = {null};
        characters.accept((index, style, codePoint) -> {
            if (current[0] == null || !style.equals(current[0])) {
                String codes = style.getLegacyFormatCodes();
                if (current[0] != null && !current[0].getLegacyFormatCodes().isEmpty()) {
                    result.append(ChatFormatting.RESET);
                }
                result.append(codes);
                current[0] = style;
            }
            result.appendCodePoint(codePoint);
            return true;
        });
        return result.toString();
    }

    /** Appends {@code part}, whose own formatting codes change {@code base} like they do when the font draws it. */
    private void append(String part, Style base) {
        Style style = base;
        for (int index = 0; index < part.length(); index++) {
            char character = part.charAt(index);
            if (character == CODE && index + 1 < part.length()) {
                style = after(byCode(part.charAt(++index)), style, base);
                continue;
            }
            text.append(character);
            styles.add(style);
        }
    }

    /** The game has a method of its own for this only since Minecraft 1.13. */
    private static ChatFormatting byCode(char code) {
        int index = CODES.indexOf(Character.toLowerCase(code));
        return index < 0 ? null : ChatFormatting.values()[index];
    }

    private static Style after(ChatFormatting code, Style style, Style base) {
        if (code == null) {
            return style;
        }
        switch (code) {
            case RESET:
                return base;
            case BOLD:
                return style.flatCopy().setBold(true);
            case ITALIC:
                return style.flatCopy().setItalic(true);
            case UNDERLINE:
                return style.flatCopy().setUnderlined(true);
            case STRIKETHROUGH:
                return style.flatCopy().setStrikethrough(true);
            case OBFUSCATED:
                return style.flatCopy().setObfuscated(true);
            default:
                // A colour ends every other formatting, but not what happens on a click.
                return Styles.clickable(Styles.empty(), base).setColor(code);
        }
    }

    private int runFrom(int start) {
        int end = start + 1;
        while (end < text.length() && styles.get(end).equals(styles.get(start))) {
            end++;
        }
        return end;
    }

    @Override
    public boolean accept(FormattedCharSink sink) {
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            if (!sink.accept(index, styles.get(index), codePoint)) {
                return false;
            }
            index += Character.charCount(codePoint);
        }
        return true;
    }
}
