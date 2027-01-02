package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** The sound every button of the game makes. Up to Minecraft 1.6.4 a sound is a bare name. */
final class ButtonSound {
    private ButtonSound() {
    }

    static void play() {
        Minecraft.getInstance().soundEngine.play("random.click", 1.0F, 1.0F);
    }
}
