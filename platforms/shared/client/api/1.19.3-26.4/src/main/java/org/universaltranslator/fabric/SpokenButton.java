package org.universaltranslator.fabric;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A button without a visible label: the label is its tooltip and what the narrator reads. */
abstract class SpokenButton extends DrawnButton {
    SpokenButton(int width, int height, Component label) {
        super(width, height, label);
        setTooltip(Tooltip.create(label));
    }

    /** Whether the button is under the pointer or has the keyboard. */
    protected final boolean lit() {
        return isHovered() || isFocused();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
