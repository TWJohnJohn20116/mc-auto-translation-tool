package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * A text box for several lines without the frame, the scroll bar and the counter of the game.
 *
 * <p>Up to Minecraft 1.21.5 those have to be taken away by overriding them; for the colours see {@link BoxInk}.
 */
final class TextArea extends MultiLineEditBox {
    private final int ink;

    private TextArea(Font font, int width, int height, int argb, Component label) {
        super(font, 0, 0, width, height, Texts.empty(), label);
        this.ink = argb;
    }

    static AbstractWidget create(Font font, int width, int height, int argb, Component label, int maxLength,
            Consumer<String> changed) {
        TextArea area = new TextArea(font, width, height, argb, label);
        area.setCharacterLimit(maxLength);
        area.setValueListener(changed);
        return area;
    }

    /** Replaces the text. */
    static void show(AbstractWidget area, String value) {
        ((TextArea) area).setValue(value);
    }

    /** How much of the text is scrolled out of view at most. */
    static int hidden(AbstractWidget area) {
        TextArea box = (TextArea) area;
        return Math.max(0, box.getInnerHeight() + box.totalInnerPadding() - box.getHeight());
    }

    static double scrolled(AbstractWidget area) {
        return ((TextArea) area).scrollAmount();
    }

    /** For Minecraft 1.20.1, where nothing else can. */
    void resize(int height) {
        this.height = height;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        BoxInk.draw(ink, () -> super.renderWidget(graphics, mouseX, mouseY, delta));
    }

    @Override
    protected void renderBackground(GuiGraphics graphics) {
        // The panel has drawn the frame already.
    }

    @Override
    protected void renderDecorations(GuiGraphics graphics) {
        // The panel draws a scroll bar of its own.
    }
}
