package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A screen whose drawing does not depend on the version of the game.
 *
 * <p>Minecraft 26.4 dropped the pointer and the partial tick from every drawing method.
 */
abstract class GameScreen extends Screen {
    GameScreen(Component title) {
        super(title);
    }

    /** Draws everything on the screen; called once for every frame. */
    protected abstract void drawFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    /** Draws the widgets added to the screen; only valid during {@link #drawFrame}. */
    protected final void drawWidgets(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
    }

    /** Draws one widget the screen does not draw by itself; only valid during {@link #drawFrame}. */
    protected final void drawWidget(GuiGraphicsExtractor graphics, AbstractWidget widget) {
        widget.extractRenderState(graphics);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics) {
        drawFrame(graphics, graphics.mouseX(), graphics.mouseY());
    }
}
