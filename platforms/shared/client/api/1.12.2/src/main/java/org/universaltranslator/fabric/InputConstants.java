package org.universaltranslator.fabric;

/** Stands in for the class of the same name from Minecraft 1.13 on. A key of Minecraft 1.12.2 is a bare number. */
final class InputConstants {
    private InputConstants() {
    }

    static Key getKey(int code, int scancode) {
        return new Key(code);
    }

    static final class Key {
        final int code;

        private Key(int code) {
            this.code = code;
        }
    }
}
