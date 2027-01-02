package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** The key the player chose for an entry of the controls. */
final class ChosenKey {
    private ChosenKey() {
    }

    static boolean isSet(KeyMapping mapping) {
        return !mapping.isUnbound();
    }

    static boolean isDown(KeyMapping mapping) {
        return mapping.isDown();
    }

    static void set(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKey(key);
    }
}
