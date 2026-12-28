package org.universaltranslator.core.ui;

import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.UiLimits;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * The words that keep a text from being translated, one row for each.
 *
 * <p>What is being typed counts as well: the draft always holds the words and the typed text, so
 * saving without pressing "add" first loses nothing.
 */
final class BlockedWords {
    private static final String ROW = "blocked-word-";
    /** The separators of {@link org.universaltranslator.core.TranslationBlocklist}. */
    private static final String SEPARATORS = "[,;\\r\\n\uff0c\uff1b]+";

    private final SettingsDraft draft;
    private final Supplier<String> removeCaption;
    private final Runnable showTyped;
    private final List<String> words;
    private List<UiRow> rows;
    private String typed = "";

    /** @param showTyped puts {@link #typed()} into the text box after something other than typing changed it */
    BlockedWords(SettingsDraft draft, String removeCaption, Runnable showTyped) {
        this.draft = draft;
        this.removeCaption = SettingsPages.constant(removeCaption);
        this.showTyped = showTyped;
        this.words = split(draft.blockedKeywords());
        listRows();
    }

    static List<String> split(String configured) {
        List<String> found = new ArrayList<String>();
        for (String candidate : (configured == null ? "" : configured).split(SEPARATORS)) {
            String word = candidate.trim();
            if (!word.isEmpty()) {
                found.add(word);
            }
        }
        return found;
    }

    /** One row per word; activating it removes the word. */
    List<UiRow> rows() {
        return rows;
    }

    String typed() {
        return typed;
    }

    void type(String text) {
        typed = text == null ? "" : text;
        store();
    }

    /** Turns what was typed into words; whatever cannot take effect stays in the text box. */
    void add() {
        List<String> refused = new ArrayList<String>();
        for (String word : split(typed)) {
            if (contains(word)) {
                continue;
            }
            if (words.size() < UiLimits.KEYWORDS_MAX_ENTRIES && word.length() <= UiLimits.KEYWORD_MAX_CHARS
                    && String.join(",", words).length() + 1 + word.length() <= UiLimits.KEYWORDS_MAX_CHARS) {
                words.add(word);
            } else {
                refused.add(word);
            }
        }
        typed = String.join(",", refused);
        listRows();
        store();
        showTyped.run();
    }

    private void remove(String word) {
        words.remove(word);
        listRows();
        store();
    }

    private boolean contains(String word) {
        for (String known : words) {
            if (known.equalsIgnoreCase(word)) {
                return true;
            }
        }
        return false;
    }

    private void store() {
        List<String> all = new ArrayList<String>(words);
        all.addAll(split(typed));
        draft.setBlockedKeywords(String.join(",", all));
    }

    private void listRows() {
        List<UiRow> listed = new ArrayList<UiRow>(words.size());
        for (int index = 0; index < words.size(); index++) {
            final String word = words.get(index);
            listed.add(UiRow.action(ROW + index, word, () -> remove(word)).value(removeCaption));
        }
        rows = Collections.unmodifiableList(listed);
    }
}
