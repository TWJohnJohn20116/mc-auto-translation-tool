package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** A text box that reads out nothing but {@code createNarrationMessage}, as every one does before Minecraft 1.17. */
abstract class SpokenBox extends EditBox {
    SpokenBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label);
    }
}
