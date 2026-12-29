package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;

/** Where a widget is. */
final class WidgetPlace {
    private WidgetPlace() {
    }

    static int left(AbstractWidget widget) {
        return widget.getX();
    }

    static int top(AbstractWidget widget) {
        return widget.getY();
    }

    static void move(AbstractWidget widget, int left, int top) {
        widget.setX(left);
        widget.setY(top);
    }
}
