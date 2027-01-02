package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * A text box for several lines without the frame, the scroll bar and the counter of the game.
 *
 * <p>From Minecraft 1.21.6 on the box can be built without them.
 */
final class TextArea {
    private TextArea() {
    }

    static AbstractWidget create(Font font, int width, int height, int argb, Component label, int maxLength,
            Consumer<String> changed) {
        MultiLineEditBox area = MultiLineEditBox.builder().setShowBackground(false).setShowDecorations(false)
                .setTextShadow(false).setTextColor(argb).setCursorColor(argb)
                .build(font, width, height, label);
        area.setCharacterLimit(maxLength);
        area.setValueListener(changed);
        return area;
    }

    /** Replaces the text. */
    static void show(AbstractWidget area, String value) {
        ((MultiLineEditBox) area).setValue(value);
    }

    /** How much of the text is scrolled out of view at most. */
    static int hidden(AbstractWidget area) {
        return ((MultiLineEditBox) area).maxScrollAmount();
    }

    static double scrolled(AbstractWidget area) {
        return ((MultiLineEditBox) area).scrollAmount();
    }
}
