package org.universaltranslator.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/**
 * A screen whose drawing does not depend on the version of the game.
 *
 * <p>Up to Minecraft 1.21.5 the call that draws the widgets draws the background as well.
 */
abstract class GameScreen extends InputScreen {
    /** What the game passed for this frame, needed again to draw its widgets. */
    private int mouseX;
    private int mouseY;
    private float delta;
    /** Set once the background of this frame is there and must not cover the panel. */
    private boolean backgroundDrawn;

    GameScreen(Component title) {
        super(title);
    }

    /** Draws everything on the screen; called once for every frame. */
    protected abstract void drawFrame(GamePainter painter, int mouseX, int mouseY);

    /** Draws the widgets added to the screen; only valid during {@link #drawFrame}. */
    protected final void drawWidgets(GamePainter painter) {
        super.render(painter.graphics, mouseX, mouseY, delta);
    }

    /** Draws one widget the screen does not draw by itself; only valid during {@link #drawFrame}. */
    protected final void drawWidget(GamePainter painter, AbstractWidget widget) {
        widget.render(painter.graphics, mouseX, mouseY, delta);
    }

    @Override
    public final void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.delta = delta;
        renderBackground(graphics, mouseX, mouseY, delta);
        backgroundDrawn = true;
        try {
            GamePainter painter = new GamePainter(graphics);
            painter.at(0.0F, () -> drawFrame(painter, mouseX, mouseY));
        } finally {
            backgroundDrawn = false;
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (!backgroundDrawn) {
            super.renderBackground(graphics, mouseX, mouseY, delta);
        }
    }
}
