package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * A text box that reads out nothing but {@code createNarrationMessage}.
 *
 * <p>From Minecraft 1.17 to 1.19.2 the game reads out the content instead, also that of a box for keys.
 */
abstract class SpokenBox extends EditBox {
    SpokenBox(Font font, Component label) {
        super(font, 0, 0, 10, 10, label);
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, createNarrationMessage());
    }
}
