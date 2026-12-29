package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box for several lines without the frame, the scroll bar and the counter of the game.
 *
 * <p>From Minecraft 1.21.6 on the box can be built without them.
 */
final class TextArea {
    private TextArea() {
    }

    static MultiLineEditBox create(Font font, int width, int height, int argb, Component label) {
        return MultiLineEditBox.builder().setShowBackground(false).setShowDecorations(false)
                .setTextShadow(false).setTextColor(argb).setCursorColor(argb)
                .build(font, width, height, label);
    }

    /** How much of the text is scrolled out of view at most. */
    static int hidden(MultiLineEditBox area) {
        return area.maxScrollAmount();
    }

    static double scrolled(MultiLineEditBox area) {
        return area.scrollAmount();
    }
}
