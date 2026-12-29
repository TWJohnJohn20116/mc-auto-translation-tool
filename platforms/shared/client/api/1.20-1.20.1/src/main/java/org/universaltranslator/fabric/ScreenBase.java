package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen with the methods the game has had since Minecraft 1.20.2.
 *
 * <p>Before that the wheel had one direction, the background was not told where the pointer is, and only a
 * widget itself could change its height.
 */
abstract class ScreenBase extends Screen {
    ScreenBase(Component title) {
        super(title);
    }

    /** Turns the wheel over one widget. */
    static boolean scroll(AbstractWidget widget, double x, double y, double scrollX, double scrollY) {
        return widget.mouseScrolled(x, y, scrollY);
    }

    /** Changes the height of one of the text boxes of the mod. */
    static void resize(AbstractWidget box, int height) {
        if (box instanceof TextArea) {
            ((TextArea) box).resize(height);
        } else {
            ((TextBox) box).resize(height);
        }
    }

    @Override
    public final boolean mouseScrolled(double x, double y, double amount) {
        return mouseScrolled(x, y, 0.0D, amount);
    }

    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return super.mouseScrolled(x, y, scrollY);
    }

    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
    }
}
