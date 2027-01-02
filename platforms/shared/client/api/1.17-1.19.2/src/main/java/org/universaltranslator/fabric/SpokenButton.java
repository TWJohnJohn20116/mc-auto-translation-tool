package org.universaltranslator.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A button without a visible label: the label is its tooltip and what the narrator reads.
 *
 * <p>Up to Minecraft 1.19.2 a widget has to show its tooltip itself.
 */
abstract class SpokenButton extends DrawnButton {
    private boolean underPointer;

    SpokenButton(int width, int height, Component label) {
        super(width, height, label);
    }

    /** Whether the button is under the pointer or has the keyboard. */
    protected final boolean lit() {
        return underPointer || isFocused();
    }

    @Override
    public final void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        underPointer = isMouseOver(mouseX, mouseY);
        super.renderButton(pose, mouseX, mouseY, delta);
        Screen screen = GameGui.currentScreen(Minecraft.getInstance());
        if (underPointer && screen != null) {
            screen.renderTooltip(pose, getMessage(), mouseX, mouseY);
        }
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
