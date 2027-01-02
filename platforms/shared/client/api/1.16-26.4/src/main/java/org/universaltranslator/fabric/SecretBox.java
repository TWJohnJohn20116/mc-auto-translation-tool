package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * A text box for keys: it shows a star for every character and never reads its content out.
 *
 * <p>Clipped because the box decides how much fits by the width of the real characters, which may be
 * narrower than the stars.
 */
final class SecretBox extends TextBox {
    SecretBox(Font font, Component label) {
        super(font, label, true);
        GameInput.mask(this);
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return getMessage().copy();
    }
}
