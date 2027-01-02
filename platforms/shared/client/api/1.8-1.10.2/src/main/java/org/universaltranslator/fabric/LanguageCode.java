package org.universaltranslator.fabric;

import java.util.Locale;

/** How the game writes a language in the name of a file. Up to Minecraft 1.10.2 the country is in capitals. */
final class LanguageCode {
    private LanguageCode() {
    }

    static String inFiles(String code) {
        int country = code.indexOf('_') + 1;
        return country == 0 ? code : code.substring(0, country) + code.substring(country).toUpperCase(Locale.ROOT);
    }
}
