package org.universaltranslator.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

/**
 * Makes and changes styles.
 *
 * <p>Before Minecraft 1.16 a style changes in place and takes over what it lacks from the text around it, so every
 * answer here is a style of its own. There are only the sixteen colours with a name.
 */
final class Styles {
    private Styles() {
    }

    static Style empty() {
        return new Style();
    }

    static Style coloured(Style style, ChatFormatting color) {
        return style.flatCopy().setColor(color);
    }

    /** {@code style} that does on a click and under the pointer what {@code source} does. */
    static Style clickable(Style style, Style source) {
        return style.flatCopy().setClickEvent(source.getClickEvent()).setHoverEvent(source.getHoverEvent());
    }

    /** The style of the mark behind a message that is being translated or could not be. */
    static Style mark(boolean failed, Component explanation) {
        return empty().setColor(failed ? ChatFormatting.RED : ChatFormatting.AQUA)
                .setHoverEvent(HoverText.of(explanation));
    }
}
