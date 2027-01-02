package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The screen of the game, whose methods an older version has to be given first. */
abstract class ScreenBase extends Screen {
    ScreenBase(Component title) {
        super(title);
    }

    /** Turns the wheel over one widget. */
    static boolean scroll(AbstractWidget widget, double x, double y, double scrollX, double scrollY) {
        return widget.mouseScrolled(x, y, scrollX, scrollY);
    }

    /** Changes the height of one of the text boxes of the mod. */
    static void resize(AbstractWidget box, int height) {
        box.setHeight(height);
    }
}
