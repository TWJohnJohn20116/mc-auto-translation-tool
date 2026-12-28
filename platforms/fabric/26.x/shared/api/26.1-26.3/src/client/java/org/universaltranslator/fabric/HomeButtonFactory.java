package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Title-screen entry of Minecraft 26.1-26.3; api/26.4 has a self-drawn one on the language screen. */
public final class HomeButtonFactory {
    private HomeButtonFactory() {
    }

    public static AbstractWidget create(Screen screen, int screenWidth) {
        return Button.builder(
                Component.translatable("screen.universal_translator.home.open"),
                button -> UniversalTranslatorFabricClient.openSettingsScreen(screen))
                .bounds(HomeButtonPlacement.x(screenWidth), HomeButtonPlacement.MARGIN_Y,
                        HomeButtonPlacement.WIDTH, HomeButtonPlacement.HEIGHT).build();
    }
}
