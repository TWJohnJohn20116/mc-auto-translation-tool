package org.universaltranslator.fabric;

import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.GameTexts;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * Reads the language files of the game itself and adds the texts of this mod to them.
 *
 * <p>Up to Minecraft 1.5.2 there is one file for each language, and no resource pack or mod has a part in it.
 */
public final class GameTextsReader {
    private static final String ENGLISH = "en_US";
    /** Placeholders for numbers, which the game of later versions turns into ones for any value. */
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
    private static Map<String, String> english = Collections.emptyMap();

    private GameTextsReader() {
    }

    /**
     * @param texts what the game has loaded so far
     * @param code  the language it has just added to them; English comes first and the selected one last
     */
    public static void loaded(Properties texts, String code) {
        try {
            texts.putAll(read("/assets/universal_translator/lang/" + code + ".lang"));
            Map<String, String> ofTheGame = read("/lang/" + code + ".lang");
            if (ENGLISH.equals(code)) {
                english = ofTheGame;
            }
            GameTexts.publish(code, english, ofTheGame);
        } catch (IOException | RuntimeException failure) {
            // Some texts are missing or translated then, which is no reason to lose the others.
            DebugLog.global().logFailure("game-texts", failure);
        }
    }

    private static Map<String, String> read(String file) throws IOException {
        Map<String, String> texts = new HashMap<String, String>();
        try (InputStream input = GameTextsReader.class.getResourceAsStream(file)) {
            if (input != null) {
                LanguageFormat.read(input,
                        (key, text) -> texts.put(key, NUMBER_FORMAT.matcher(text).replaceAll("%$1s")));
            }
        }
        return texts;
    }
}
