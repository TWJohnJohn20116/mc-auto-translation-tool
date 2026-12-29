package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/**
 * A button that draws itself, without depending on the version of the game.
 *
 * <p>Minecraft 26.4 dropped the pointer and the partial tick from every drawing method.
 */
abstract class DrawnButton extends AbstractButton {
    DrawnButton(int width, int height, Component label) {
        super(0, 0, width, height, label);
    }

    protected abstract void draw(GamePainter painter);

    protected abstract void pressed();

    @Override
    public final void onPress(InputWithModifiers input) {
        pressed();
    }

    @Override
    protected final void extractContents(GuiGraphicsExtractor graphics) {
        draw(new GamePainter(graphics));
    }
}
