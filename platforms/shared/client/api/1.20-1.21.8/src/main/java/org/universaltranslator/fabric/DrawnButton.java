package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.network.chat.Component;

/**
 * A button that draws itself, without depending on the version of the game.
 *
 * <p>Up to Minecraft 1.21.8 a button is not told what pressed it.
 */
abstract class DrawnButton extends AbstractButton {
    DrawnButton(int width, int height, Component label) {
        super(0, 0, width, height, label);
    }

    protected abstract void draw(GamePainter painter);

    protected abstract void pressed();

    @Override
    public final void onPress() {
        pressed();
    }

    // Public because Minecraft 1.20 has it so.
    @Override
    public final void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        draw(new GamePainter(graphics));
    }
}
