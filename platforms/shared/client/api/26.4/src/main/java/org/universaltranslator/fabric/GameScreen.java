package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/**
 * A screen whose drawing does not depend on the version of the game.
 *
 * <p>Minecraft 26.4 dropped the pointer and the partial tick from every drawing method.
 */
abstract class GameScreen extends InputScreen {
    GameScreen(Component title) {
        super(title);
    }

    /** Draws everything on the screen; called once for every frame. */
    protected abstract void drawFrame(GamePainter painter, int mouseX, int mouseY);

    /** Draws the widgets added to the screen; only valid during {@link #drawFrame}. */
    protected final void drawWidgets(GamePainter painter) {
        super.extractRenderState(painter.graphics);
    }

    /** Draws one widget the screen does not draw by itself; only valid during {@link #drawFrame}. */
    protected final void drawWidget(GamePainter painter, AbstractWidget widget) {
        widget.extractRenderState(painter.graphics);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics) {
        drawFrame(new GamePainter(graphics), graphics.mouseX(), graphics.mouseY());
    }
}
