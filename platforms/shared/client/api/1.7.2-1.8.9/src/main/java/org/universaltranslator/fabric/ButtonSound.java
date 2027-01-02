package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;

/** The sound every button of the game makes. Up to Minecraft 1.8.9 a sound is named by its file. */
final class ButtonSound {
    private ButtonSound() {
    }

    static void play() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(new ResourceLocation("gui.button.press"), 1.0F));
    }
}
