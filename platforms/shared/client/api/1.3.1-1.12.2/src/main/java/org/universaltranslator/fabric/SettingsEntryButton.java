package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

/**
 * The {@link LanguageScreenButton} as one of the buttons of the game, the only things a screen
 * draws and lets the player click before Minecraft 1.13.
 */
public final class SettingsEntryButton extends Button {
    /** No button of the language screen has this number. */
    private static final int ID = 31700;

    private final LanguageScreenButton button;

    public SettingsEntryButton(Screen screen, int screenWidth) {
        super(ID, 0, 0, "");
        button = new LanguageScreenButton(screen);
        button.placeInTitle(screenWidth);
    }

    /** What the screen calls from Minecraft 1.12 on. */
    public void render(Minecraft client, int mouseX, int mouseY, float delta) {
        button.render(mouseX, mouseY, delta);
    }

    /** What it calls before. */
    public void render(Minecraft client, int mouseX, int mouseY) {
        button.render(mouseX, mouseY, 0.0F);
    }

    /** The language screen takes every button it does not know for one of its list, so it never learns of this one. */
    @Override
    public boolean isPressed(Minecraft client, int mouseX, int mouseY) {
        button.mouseClicked(mouseX, mouseY, KeyCodes.GLFW_MOUSE_BUTTON_LEFT);
        return false;
    }
}
