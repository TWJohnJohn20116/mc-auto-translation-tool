package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiEntryButton;
import org.universaltranslator.core.ui.UiRect;

/** Title-screen entry of Minecraft 26.4, drawn like the settings screen it opens. */
public final class HomeButtonFactory {
    private HomeButtonFactory() {
    }

    public static AbstractWidget create(Screen screen, int screenWidth) {
        Component label = Component.translatable("screen.universal_translator.home.open");
        int width = UiEntryButton.width(SelfDrawnCanvas.metrics(Minecraft.getInstance().font),
                label.getString(), HomeButtonPlacement.WIDTH);
        int x = Math.max(HomeButtonPlacement.MARGIN_X,
                screenWidth - width - HomeButtonPlacement.MARGIN_X);
        return new EntryButton(screen, x, width, label);
    }

    /** Keeps the vanilla click, focus and narration behaviour and replaces only the drawing. */
    private static final class EntryButton extends AbstractButton {
        private final Screen screen;

        private EntryButton(Screen screen, int x, int width, Component label) {
            super(x, HomeButtonPlacement.MARGIN_Y, width, HomeButtonPlacement.HEIGHT, label);
            this.screen = screen;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            UniversalTranslatorFabricClient.openSettingsScreen(screen);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            Font font = Minecraft.getInstance().font;
            UiEntryButton.draw(new SelfDrawnCanvas(graphics, font), SelfDrawnCanvas.metrics(font),
                    SelfDrawnAppearance.current().theme(),
                    new UiRect(getX(), getY(), getX() + getWidth(), getY() + getHeight()),
                    getMessage().getString(), isHovered() || isFocused());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
