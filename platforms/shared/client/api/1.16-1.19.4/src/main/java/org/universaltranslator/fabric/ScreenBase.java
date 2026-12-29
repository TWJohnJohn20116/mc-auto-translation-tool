package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

/**
 * A screen with the methods the game has had since Minecraft 1.20.2.
 *
 * <p>Before that the wheel had one direction and only a widget itself could change its height. Up to 1.19.3 a screen
 * remembers which widget has the keyboard without telling that widget.
 */
abstract class ScreenBase extends ScreenParts {
    ScreenBase(Component title) {
        super(title);
    }

    /** Turns the wheel over one widget. */
    static boolean scroll(AbstractWidget widget, double x, double y, double scrollX, double scrollY) {
        return widget.mouseScrolled(x, y, scrollY);
    }

    /** Changes the height of one of the text boxes of the mod. */
    static void resize(AbstractWidget box, int height) {
        ((TextBox) box).resize(height);
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        GuiEventListener before = getFocused();
        if (before != listener && before instanceof TextBox) {
            ((TextBox) before).setFocus(false);
        }
        super.setFocused(listener);
        if (listener instanceof TextBox) {
            ((TextBox) listener).setFocus(true);
        }
    }

    @Override
    public final boolean mouseScrolled(double x, double y, double amount) {
        return mouseScrolled(x, y, 0.0D, amount);
    }

    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return super.mouseScrolled(x, y, scrollY);
    }
}
