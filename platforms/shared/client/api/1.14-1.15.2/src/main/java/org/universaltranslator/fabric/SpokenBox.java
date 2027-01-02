package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** A text box that reads out nothing but {@code getNarrationMessage}, as every one does before Minecraft 1.17. */
abstract class SpokenBox extends EditBox {
    SpokenBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label.getString());
    }

    /** Before Minecraft 1.16 a widget does not tell its height. */
    public int getHeight() {
        return height;
    }
}
