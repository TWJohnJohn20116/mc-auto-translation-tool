package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;

/** What the key that belongs to an entry of the controls is called; see {@link ChosenKey}. */
final class KeyNames {
    private KeyNames() {
    }

    static String of(KeyMapping mapping) {
        return Options.keyName(mapping.keyCode);
    }
}
