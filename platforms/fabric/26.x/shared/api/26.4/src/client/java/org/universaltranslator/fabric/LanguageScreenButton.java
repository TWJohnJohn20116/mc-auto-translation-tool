package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiEntryButton;
import org.universaltranslator.core.ui.UiRect;

/**
 * Icon next to the search box of the language screen of Minecraft 26.4. Opens the translation settings.
 *
 * <p>Keeps the vanilla click, focus and narration behaviour and replaces only the drawing.
 */
public final class LanguageScreenButton extends AbstractButton {
    private static final int WIDTH = 20;
    private static final int GAP = 4;

    private final Screen screen;

    public LanguageScreenButton(Screen screen) {
        super(0, 0, WIDTH, WIDTH, Component.translatable("screen.universal_translator.home.open"));
        this.screen = screen;
        // The icon alone does not say what it opens.
        setTooltip(Tooltip.create(getMessage()));
    }

    /** Lines the button up with the search box, which moves when the window is resized. */
    public void placeBeside(AbstractWidget search) {
        setX(search.getX() + search.getWidth() + GAP);
        setY(search.getY());
        setHeight(search.getHeight());
    }

    @Override
    public void onPress(InputWithModifiers input) {
        UniversalTranslatorFabricClient.openSettingsScreen(screen);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        UiEntryButton.draw(new SelfDrawnCanvas(graphics, Minecraft.getInstance().font),
                SelfDrawnAppearance.current().theme(),
                new UiRect(getX(), getY(), getX() + getWidth(), getY() + getHeight()),
                isHovered() || isFocused());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
