package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen with the methods for its widgets under the names they have from Minecraft 1.17 on. */
abstract class ScreenParts extends Screen {
    ScreenParts(Component title) {
        super(title);
    }

    protected final <T extends AbstractWidget> T addRenderableWidget(T widget) {
        return addButton(widget);
    }

    protected final void removeWidget(GuiEventListener widget) {
        buttons.remove(widget);
        children.remove(widget);
    }
}
