package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * A text box for keys: it shows a star for every character and never reads its content out.
 *
 * <p>Clipped because the box decides how much fits by the width of the real characters, which may be
 * narrower than the stars.
 */
final class SecretBox extends ClippedTextBox {
    SecretBox(Font font, Component label) {
        super(font, label);
        addFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return getMessage().copy();
    }
}
