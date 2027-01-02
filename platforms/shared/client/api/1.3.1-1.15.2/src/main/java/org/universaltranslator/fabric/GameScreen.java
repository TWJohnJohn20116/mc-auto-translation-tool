package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/**
 * A screen whose drawing does not depend on the version of the game.
 *
 * <p>Up to Minecraft 1.19.4 every screen draws its background itself.
 */
abstract class GameScreen extends InputScreen {
    /** What the game passed for this frame, needed again to draw its widgets. */
    private int mouseX;
    private int mouseY;
    private float delta;

    GameScreen(Component title) {
        super(title);
    }

    /** Draws everything on the screen; called once for every frame. */
    protected abstract void drawFrame(GamePainter painter, int mouseX, int mouseY);

    /** Draws the widgets added to the screen; only valid during {@link #drawFrame}. */
    protected final void drawWidgets(GamePainter painter) {
        painter.game(() -> super.render(mouseX, mouseY, delta));
    }

    /** Draws one widget the screen does not draw by itself; only valid during {@link #drawFrame}. */
    protected final void drawWidget(GamePainter painter, AbstractWidget widget) {
        painter.game(() -> widget.render(mouseX, mouseY, delta));
    }

    @Override
    public final void render(int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.delta = delta;
        renderBackground();
        GamePainter painter = new GamePainter();
        painter.at(0.0F, () -> drawFrame(painter, mouseX, mouseY));
    }
}
