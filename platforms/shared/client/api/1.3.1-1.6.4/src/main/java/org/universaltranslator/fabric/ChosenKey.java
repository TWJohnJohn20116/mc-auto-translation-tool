package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** The key the player chose for an entry of the controls, a bare field up to Minecraft 1.6.4. */
final class ChosenKey {
    private ChosenKey() {
    }

    static boolean isSet(KeyMapping mapping) {
        return mapping.keyCode != 0;
    }

    static boolean isDown(KeyMapping mapping) {
        return mapping.pressed;
    }

    static void set(KeyMapping mapping, InputConstants.Key key) {
        mapping.keyCode = key.code;
    }
}
