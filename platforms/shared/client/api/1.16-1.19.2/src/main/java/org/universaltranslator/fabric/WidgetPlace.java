package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;

/** Where a widget is. Up to Minecraft 1.19.2 the place is two bare fields. */
final class WidgetPlace {
    private WidgetPlace() {
    }

    static int left(AbstractWidget widget) {
        return widget.x;
    }

    static int top(AbstractWidget widget) {
        return widget.y;
    }

    static void move(AbstractWidget widget, int left, int top) {
        widget.x = left;
        widget.y = top;
    }
}
