package org.universaltranslator.core;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The texts of Minecraft itself in the language it is played in.
 *
 * <p>They need no translation when that is the target language as well, and the ones that keep words
 * of another language look as if they did: "TNT", or the title of a music disc. Chinese versions of
 * the game are full of them, so hovering items showed names nobody had ever seen.
 */
public final class GameTexts {
    private static volatile GameTexts current =
            new GameTexts("", Collections.<String>emptySet());

    private final String language;
    private final Set<String> texts;

    private GameTexts(String language, Set<String> texts) {
        this.language = language;
        this.texts = texts;
    }

    /**
     * Replaces the known texts, whenever the game has loaded a language.
     *
     * @param language code the game uses, such as {@code zh_tw}
     * @param english the texts of the game in English, by key
     * @param own its texts in {@code language}, by key; nothing a server or a mod has added
     */
    public static void publish(String language, Map<String, String> english, Map<String, String> own) {
        String canonical = TargetLanguage.canonicalize(language);
        boolean inEnglish = TargetLanguage.ENGLISH.equals(canonical);
        Set<String> texts = new HashSet<String>();
        for (Map.Entry<String, String> entry : own.entrySet()) {
            String text = entry.getValue();
            // A painting is called "Skeleton" in every language, and a server has arenas and mobs
            // called that as well, which do need a translation.
            boolean ambiguous = !inEnglish && isSingleWord(text) && text.equals(english.get(entry.getKey()));
            if (!ambiguous && LanguageHeuristics.shouldTranslate(text, canonical)) {
                texts.add(text);
            }
        }
        current = new GameTexts(canonical, texts);
    }

    /** Whether {@code text} is one of the game's own and {@code language} is what it is played in. */
    static boolean contains(String text, String language) {
        GameTexts known = current;
        return text != null && known.language.equals(language) && known.texts.contains(text);
    }

    /** An ordinary word such as "Earth", but not an abbreviation such as "TNT". */
    private static boolean isSingleWord(String text) {
        boolean lowerCase = false;
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (!Character.isLetter(character)) {
                return false;
            }
            lowerCase |= Character.isLowerCase(character);
        }
        return lowerCase;
    }
}
