package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** A text box for keys: it shows a star for every character and never reads its content out. */
final class SecretBox extends EditBox {
    SecretBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label);
        addFormatter((text, offset) -> FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        // The box decides how much fits by the width of the real characters, which may be narrower.
        graphics.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        try {
            super.extractWidgetRenderState(graphics);
        } finally {
            graphics.disableScissor();
        }
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return getMessage().copy();
    }
}
