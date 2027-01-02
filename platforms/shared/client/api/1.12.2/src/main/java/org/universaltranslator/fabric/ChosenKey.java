package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** The key the player chose for an entry of the controls, a bare number in Minecraft 1.12.2. */
final class ChosenKey {
    private ChosenKey() {
    }

    static boolean isSet(KeyMapping mapping) {
        return mapping.getKeyCode() != 0;
    }

    static void set(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKeyCode(key.code);
    }
}
