package org.universaltranslator.fabric;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.input.Keyboard;

/** Keys pressed together. Up to Minecraft 1.7.10 the game goes by the characters they make instead. */
final class KeyCombos {
    private KeyCombos() {
    }

    static boolean altDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU);
    }

    static boolean isSelectAll(int key) {
        return key == Keyboard.KEY_A && onlyControl();
    }

    static boolean isCopy(int key) {
        return key == Keyboard.KEY_C && onlyControl();
    }

    static boolean isPaste(int key) {
        return key == Keyboard.KEY_V && onlyControl();
    }

    static boolean isCut(int key) {
        return key == Keyboard.KEY_X && onlyControl();
    }

    /** With the other two held as well it is another combination, or a character on some keyboards. */
    private static boolean onlyControl() {
        return Screen.hasControlDown() && !Screen.hasShiftDown() && !altDown();
    }
}
