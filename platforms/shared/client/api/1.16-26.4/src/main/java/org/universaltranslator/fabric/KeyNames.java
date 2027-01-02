package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;

/** What the key that belongs to an entry of the controls is called. */
final class KeyNames {
    private KeyNames() {
    }

    static String of(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage().getString();
    }
}
