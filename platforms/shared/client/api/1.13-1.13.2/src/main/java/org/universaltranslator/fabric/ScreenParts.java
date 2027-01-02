package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A screen with the methods for its widgets under the names they have from Minecraft 1.17 on.
 *
 * <p>In 1.13 a screen has no title, draws no other widgets than the buttons of the game, and does not tell where the
 * pointer is when the wheel turns.
 */
abstract class ScreenParts extends Screen {
    protected final Component title;
    private final List<AbstractWidget> drawn = new ArrayList<>();

    ScreenParts(Component title) {
        this.title = title;
    }

    protected final <T extends AbstractWidget> T addRenderableWidget(T widget) {
        drawn.add(widget);
        return addWidget(widget);
    }

    /** Adds a widget that gets the input but is not drawn. */
    protected final <T extends GuiEventListener> T addWidget(T widget) {
        children.add(widget);
        return widget;
    }

    protected final void removeWidget(GuiEventListener widget) {
        drawn.remove(widget);
        children.remove(widget);
    }

    @Override
    public final void init(Minecraft client, int width, int height) {
        drawn.clear();
        super.init(client, width, height);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        super.render(mouseX, mouseY, delta);
        for (AbstractWidget widget : drawn) {
            widget.render(mouseX, mouseY, delta);
        }
    }

    @Override
    public final boolean mouseScrolled(double amount) {
        MouseHandler pointer = this.minecraft.mouseHandler;
        return mouseScrolled(pointer.xpos() * this.width / this.minecraft.window.getScreenWidth(),
                pointer.ypos() * this.height / this.minecraft.window.getScreenHeight(), amount);
    }

    public boolean mouseScrolled(double x, double y, double amount) {
        return false;
    }
}
