package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;

/** An entry for the controls of the game, which has no groups of them up to Minecraft 1.6.4. */
final class NewKey {
    private NewKey() {
    }

    static KeyMapping of(String name, int code) {
        return new KeyMapping(name, code);
    }
}
