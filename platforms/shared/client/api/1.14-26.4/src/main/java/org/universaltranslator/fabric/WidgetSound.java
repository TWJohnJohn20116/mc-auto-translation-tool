package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;

/** Makes the sound of a button that was pressed. Since Minecraft 1.14 the widget of the game knows which. */
final class WidgetSound {
    private WidgetSound() {
    }

    static void play(AbstractWidget widget) {
        widget.playDownSound(Minecraft.getInstance().getSoundManager());
    }
}
