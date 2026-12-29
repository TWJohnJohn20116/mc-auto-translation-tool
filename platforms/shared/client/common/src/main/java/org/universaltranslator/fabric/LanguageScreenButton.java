package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiEntryButton;
import org.universaltranslator.core.ui.UiRect;

/**
 * Icon at the top of the language screen. Opens the translation settings.
 *
 * <p>Keeps the vanilla click, focus and narration behaviour and replaces only the drawing.
 */
public final class LanguageScreenButton extends DrawnButton {
    private static final int WIDTH = 20;
    private static final int GAP = 4;
    /** Half the width of the search box, which older versions do not have. */
    private static final int HALF_SEARCH = 100;
    /** Height of the title above the list in those versions. */
    private static final int TITLE_HEIGHT = 33;

    private final Screen screen;

    public LanguageScreenButton(Screen screen) {
        super(WIDTH, WIDTH, Component.translatable("screen.universal_translator.home.open"));
        this.screen = screen;
        // The icon alone does not say what it opens.
        setTooltip(Tooltip.create(getMessage()));
    }

    /** Lines the button up with the search box, which moves when the window is resized. */
    public void placeBeside(AbstractWidget search) {
        setX(search.getX() + search.getWidth() + GAP);
        setY(search.getY());
        // Minecraft 1.20.1 has no method for this.
        this.height = search.getHeight();
    }

    /** Puts the button where it is beside a search box, in a version whose language screen has none. */
    public void placeInTitle(int screenWidth) {
        setX(screenWidth / 2 + HALF_SEARCH + GAP);
        setY((TITLE_HEIGHT - getHeight()) / 2);
    }

    @Override
    protected void pressed() {
        GameClient.openSettingsScreen(screen);
    }

    @Override
    protected void draw(GamePainter painter) {
        UiEntryButton.draw(new SelfDrawnCanvas(painter, Minecraft.getInstance().font),
                SelfDrawnAppearance.current().theme(),
                new UiRect(getX(), getY(), getX() + getWidth(), getY() + getHeight()),
                isHovered() || isFocused());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
