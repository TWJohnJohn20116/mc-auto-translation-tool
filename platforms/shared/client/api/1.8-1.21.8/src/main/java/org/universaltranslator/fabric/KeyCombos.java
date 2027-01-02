package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;

/** Keys pressed together, which the game knows itself from Minecraft 1.8 on. */
final class KeyCombos {
    private KeyCombos() {
    }

    static boolean altDown() {
        return Screen.hasAltDown();
    }

    static boolean isSelectAll(int key) {
        return Screen.isSelectAll(key);
    }

    static boolean isCopy(int key) {
        return Screen.isCopy(key);
    }

    static boolean isPaste(int key) {
        return Screen.isPaste(key);
    }

    static boolean isCut(int key) {
        return Screen.isCut(key);
    }
}
