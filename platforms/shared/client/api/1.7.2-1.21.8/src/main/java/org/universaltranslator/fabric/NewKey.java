package org.universaltranslator.fabric;

import net.minecraft.client.KeyMapping;

/** An entry for the controls of the game, among the other ones without a group of their own. */
final class NewKey {
    private NewKey() {
    }

    static KeyMapping of(String name, int code) {
        // Minecraft 1.16.1 has no constant for this group yet.
        return new KeyMapping(name, code, "key.categories.misc");
    }
}
