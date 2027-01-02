package org.universaltranslator.fabric;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;

/** What the language files of the game look like: up to Minecraft 1.12.2 one line with an equals sign for each text. */
final class LanguageFormat {
    private LanguageFormat() {
    }

    static String path(String code) {
        return "lang/" + LanguageCode.inFiles(code) + ".lang";
    }

    static void read(InputStream input, BiConsumer<String, String> texts) throws IOException {
        BufferedReader lines = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        for (String line = lines.readLine(); line != null; line = lines.readLine()) {
            int end = line.indexOf('=');
            if (end > 0 && line.charAt(0) != '#') {
                texts.accept(line.substring(0, end), line.substring(end + 1));
            }
        }
    }
}
