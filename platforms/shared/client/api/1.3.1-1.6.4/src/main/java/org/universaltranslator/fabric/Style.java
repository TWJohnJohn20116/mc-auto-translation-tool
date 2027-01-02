package org.universaltranslator.fabric;

import java.util.Arrays;
import java.util.Objects;

/**
 * Stands in for the type of the same name from Minecraft 1.7.2 on. What is not set comes from the text around it.
 */
public final class Style {
    /** In the order the game of later versions writes their codes. */
    private static final ChatFormatting[] FORMATS = {ChatFormatting.BOLD, ChatFormatting.ITALIC,
            ChatFormatting.UNDERLINE, ChatFormatting.OBFUSCATED, ChatFormatting.STRIKETHROUGH};

    private ChatFormatting color;
    /** For each of {@link #FORMATS}, or null. */
    private final Boolean[] formats = new Boolean[FORMATS.length];

    public Style flatCopy() {
        return over(new Style());
    }

    /** A style of its own that has everything of this one, and for the rest what {@code around} has. */
    Style over(Style around) {
        Style result = new Style();
        result.color = color == null ? around.color : color;
        for (int index = 0; index < formats.length; index++) {
            result.formats[index] = formats[index] == null ? around.formats[index] : formats[index];
        }
        return result;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public Style setColor(ChatFormatting color) {
        this.color = color;
        return this;
    }

    public Style setBold(Boolean wanted) {
        return set(ChatFormatting.BOLD, wanted);
    }

    public Style setItalic(Boolean wanted) {
        return set(ChatFormatting.ITALIC, wanted);
    }

    public Style setUnderlined(Boolean wanted) {
        return set(ChatFormatting.UNDERLINE, wanted);
    }

    public Style setStrikethrough(Boolean wanted) {
        return set(ChatFormatting.STRIKETHROUGH, wanted);
    }

    public Style setObfuscated(Boolean wanted) {
        return set(ChatFormatting.OBFUSCATED, wanted);
    }

    private Style set(ChatFormatting format, Boolean wanted) {
        formats[Arrays.asList(FORMATS).indexOf(format)] = wanted;
        return this;
    }

    /** Always null: nothing happens on a click here. */
    public Object getClickEvent() {
        return null;
    }

    public String getLegacyFormatCodes() {
        StringBuilder codes = new StringBuilder();
        if (color != null) {
            codes.append(color);
        }
        for (int index = 0; index < formats.length; index++) {
            if (Boolean.TRUE.equals(formats[index])) {
                codes.append(FORMATS[index]);
            }
        }
        return codes.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Style && color == ((Style) other).color
                && Arrays.equals(formats, ((Style) other).formats);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(color) * 31 + Arrays.hashCode(formats);
    }
}
