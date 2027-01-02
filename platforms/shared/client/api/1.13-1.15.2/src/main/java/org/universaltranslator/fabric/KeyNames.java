package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;

/** What the key that belongs to an entry of the controls is called, which is no component before Minecraft 1.16. */
final class KeyNames {
    private KeyNames() {
    }

    static String of(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage();
    }
}
