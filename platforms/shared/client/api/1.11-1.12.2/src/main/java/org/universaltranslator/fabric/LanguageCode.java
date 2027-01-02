package org.universaltranslator.fabric;

/** How the game writes a language in the name of a file. Up to Minecraft 1.10.2 the country is in capitals. */
final class LanguageCode {
    private LanguageCode() {
    }

    static String inFiles(String code) {
        return code;
    }
}
