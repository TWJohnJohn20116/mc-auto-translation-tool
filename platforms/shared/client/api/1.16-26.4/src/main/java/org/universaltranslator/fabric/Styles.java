package org.universaltranslator.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** Makes and changes styles, which are values since Minecraft 1.16 and may have any colour. */
final class Styles {
    private static final int TRANSLATING_COLOR = 0x7CC4FF;
    private static final int FAILED_COLOR = 0xFF7B7B;

    private Styles() {
    }

    static Style empty() {
        return Style.EMPTY;
    }

    static Style coloured(Style style, ChatFormatting color) {
        return style.withColor(color);
    }

    /** {@code style} that does on a click and under the pointer what {@code source} does. */
    static Style clickable(Style style, Style source) {
        return style.withClickEvent(source.getClickEvent()).withHoverEvent(source.getHoverEvent());
    }

    /** The style of the mark behind a message that is being translated or could not be. */
    static Style mark(boolean failed, Component explanation) {
        return Style.EMPTY.withColor(TextColor.fromRgb(failed ? FAILED_COLOR : TRANSLATING_COLOR))
                .withHoverEvent(HoverText.of(explanation));
    }
}
