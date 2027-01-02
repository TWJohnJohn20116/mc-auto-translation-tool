package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Reads a text out, which does nothing while the narrator is off. Up to Minecraft 1.21.5 the call has another name. */
final class Narration {
    private Narration() {
    }

    static void say(String text) {
        Minecraft.getInstance().getNarrator().saySystemNow(text);
    }
}
