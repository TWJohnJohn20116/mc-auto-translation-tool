package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Reads a text out, which does nothing while the narrator is off. Minecraft 1.21.6 renamed the call. */
final class Narration {
    private Narration() {
    }

    static void say(String text) {
        Minecraft.getInstance().getNarrator().sayNow(text);
    }
}
