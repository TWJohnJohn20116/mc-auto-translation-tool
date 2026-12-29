package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen whose drawing does not depend on the version of the game.
 *
 * <p>Up to Minecraft 26.3 every drawing method receives the pointer and the partial tick.
 */
abstract class GameScreen extends Screen {
    /** What the game passed for this frame, needed again to draw its widgets. */
    private int mouseX;
    private int mouseY;
    private float delta;

    GameScreen(Component title) {
        super(title);
    }

    /** Draws everything on the screen; called once for every frame. */
    protected abstract void drawFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    /** Draws the widgets added to the screen; only valid during {@link #drawFrame}. */
    protected final void drawWidgets(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Draws one widget the screen does not draw by itself; only valid during {@link #drawFrame}. */
    protected final void drawWidget(GuiGraphicsExtractor graphics, AbstractWidget widget) {
        widget.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.delta = delta;
        drawFrame(graphics, mouseX, mouseY);
    }
}
