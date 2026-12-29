package org.universaltranslator.fabric;

/** Tells written-out text from text the game looks up. Up to Minecraft 1.18.2 only the former has contents. */
final class LiteralText {
    private LiteralText() {
    }

    /** @return the text */
    static String of(String contents) {
        return contents;
    }
}
