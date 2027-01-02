package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The screen of the game, which Minecraft 1.16 has to be given some methods of first. */
abstract class ScreenParts extends Screen {
    ScreenParts(Component title) {
        super(title);
    }
}
