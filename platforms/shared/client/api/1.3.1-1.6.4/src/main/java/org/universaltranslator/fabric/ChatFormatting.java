package org.universaltranslator.fabric;

/** Stands in for the type of the same name from Minecraft 1.7.2 on, in the same order. */
public enum ChatFormatting {
    BLACK, DARK_BLUE, DARK_GREEN, DARK_AQUA, DARK_RED, DARK_PURPLE, GOLD, GRAY, DARK_GRAY, BLUE, GREEN, AQUA, RED,
    LIGHT_PURPLE, YELLOW, WHITE, OBFUSCATED, BOLD, STRIKETHROUGH, UNDERLINE, ITALIC, RESET;

    /** The code that has the font draw like this from there on. */
    @Override
    public String toString() {
        return "\u00a7" + "0123456789abcdefklmnor".charAt(ordinal());
    }
}
