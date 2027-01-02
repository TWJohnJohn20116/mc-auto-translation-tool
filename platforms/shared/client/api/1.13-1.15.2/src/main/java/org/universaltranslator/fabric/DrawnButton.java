package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.Component;

/**
 * A button that draws itself, without depending on the version of the game.
 *
 * <p>Before Minecraft 1.16 its label is a string, and it does not tell its height.
 */
abstract class DrawnButton extends AbstractButton {
    DrawnButton(int width, int height, Component label) {
        super(0, 0, width, height, label.getString());
    }

    protected abstract void draw(GamePainter painter);

    protected abstract void pressed();

    public int getHeight() {
        return height;
    }

    @Override
    public final void onPress() {
        pressed();
    }

    @Override
    public void renderButton(int mouseX, int mouseY, float delta) {
        GamePainter painter = new GamePainter();
        painter.at(0.0F, () -> draw(painter));
    }
}
