package org.universaltranslator.fabric;

/** Makes and changes styles. Up to Minecraft 1.6.4 nothing in a text can be clicked or explains itself. */
final class Styles {
    private Styles() {
    }

    static Style empty() {
        return new Style();
    }

    static Style coloured(Style style, ChatFormatting color) {
        return style.flatCopy().setColor(color);
    }

    static Style clickable(Style style, Style source) {
        return style.flatCopy();
    }

    /** The style of the mark behind a message that is being translated or could not be. */
    static Style mark(boolean failed, Component explanation) {
        return empty().setColor(failed ? ChatFormatting.RED : ChatFormatting.AQUA);
    }
}
