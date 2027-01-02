package org.universaltranslator.fabric;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;

/** The sound every button of the game makes. Up to Minecraft 1.8.9 a sound is named by its file. */
final class ButtonSound {
    private ButtonSound() {
    }

    static SoundInstance press() {
        return SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F);
    }
}
