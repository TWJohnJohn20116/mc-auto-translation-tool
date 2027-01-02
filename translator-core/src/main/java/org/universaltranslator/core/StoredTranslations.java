package org.universaltranslator.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The stored translations as the settings screen shows and changes them.
 *
 * <p>Every change is on screen with the next frame: the session forgets what it has drawn and reads
 * it again. The file follows on a thread of its own, because writing it can take longer than a frame.
 * The methods belong to the render thread.
 */
public final class StoredTranslations {
    /** What keeps a text from being used as a translation. */
    public enum Flaw {
        NONE,
        EMPTY,
        /** A <code>{0}</code>, which stands for a number or a name, is missing or too many. */
        VALUES,
        /** A tooltip would lose a line. */
        LINES
    }

    private static final Pattern VALUE = Pattern.compile("\\{\\d{1,2}}");

    private final TranslationStore store;
    /** Null while translation is switched off. */
    private final RenderTranslationSession session;
    private final TranslationNotebook notebook;
    private boolean opening;

    public StoredTranslations(TranslationStore store, RenderTranslationSession session) {
        this(store, session, TranslationNotebook.global());
    }

    public StoredTranslations(TranslationStore store, RenderTranslationSession session,
            TranslationNotebook notebook) {
        this.store = store;
        this.session = session;
        this.notebook = notebook;
    }

    /** False while the file is still being read, which the first call starts. */
    public boolean isReady() {
        if (!notebook.isAttached(store) && store.isLoaded()) {
            notebook.attach(store);
        }
        if (notebook.isAttached(store)) {
            return true;
        }
        if (!opening) {
            opening = true;
            inBackground(() -> notebook.attach(store));
        }
        return false;
    }

    /** Changes whenever {@link #notes()} may have. */
    public long revision() {
        return notebook.revision();
    }

    /** What was shown in this session first, the newest before the others. */
    public List<TranslationNotebook.Note> notes() {
        return isReady() ? notebook.notes(store, session != null && session.writesTraditional())
                : Collections.<TranslationNotebook.Note>emptyList();
    }

    /** Size of the file, or -1 while nothing is written to one. */
    public long bytes() {
        return store.bytes();
    }

    /** How many of a hundred texts needed no request, or -1 before the first one. */
    public int savedPercent() {
        TranslationStats.Snapshot stats = TranslationStats.global().snapshot();
        return stats.cacheHits() + stats.cacheMisses() <= 0L ? -1 : (int) stats.cacheHitRate();
    }

    public static Flaw flaw(TranslationNotebook.Note note, String translation) {
        String text = translation == null ? "" : translation.trim();
        if (text.isEmpty()) {
            return Flaw.EMPTY;
        }
        List<String> kept = valuesIn(text);
        Collections.sort(kept);
        List<String> wanted = values(note);
        Collections.sort(wanted);
        if (!wanted.isEmpty() && !kept.equals(wanted)) {
            return Flaw.VALUES;
        }
        return lines(text) == lines(note) ? Flaw.NONE : Flaw.LINES;
    }

    /** The <code>{0}</code> a translation has to have, in their order. */
    public static List<String> values(TranslationNotebook.Note note) {
        if (note.sentence != null && note.sentence.frame == null) {
            return new ArrayList<String>();
        }
        return valuesIn(note.original == null ? note.translation : note.original);
    }

    /** Number of lines a translation has to have. */
    public static int lines(TranslationNotebook.Note note) {
        return lines(note.original == null ? note.translation : note.original);
    }

    private static List<String> valuesIn(String text) {
        List<String> values = new ArrayList<String>();
        Matcher matcher = VALUE.matcher(text);
        while (matcher.find()) {
            values.add(matcher.group());
        }
        return values;
    }

    private static int lines(String text) {
        String trimmed = text.trim();
        int lines = 1;
        for (int index = 0; index < trimmed.length(); index++) {
            lines += trimmed.charAt(index) == '\n' ? 1 : 0;
        }
        return lines;
    }

    /** Uses {@code translation} for this sentence from now on, whichever service is chosen. */
    public void edit(TranslationNotebook.Note note, String translation) {
        if (flaw(note, translation) != Flaw.NONE) {
            throw new IllegalArgumentException("Not a usable translation");
        }
        notebook.edit(store, note, translation.trim());
        changed();
    }

    public void delete(TranslationNotebook.Note note) {
        notebook.take(store, note);
        changed();
    }

    public void clear(boolean keepEdited) {
        notebook.clear(store, keepEdited);
        changed();
    }

    /** Whether a service is running and the sentence is known. */
    public boolean canTranslateAgain(TranslationNotebook.Note note) {
        return session != null && note.sentence != null;
    }

    /**
     * Asks the current service for a new translation, which takes the place of the old one.
     *
     * @return whether it did; without a usable answer the old one stays
     */
    public CompletableFuture<Boolean> translateAgain(TranslationNotebook.Note note) {
        final TranslationNotebook.Taken taken = notebook.take(store, note);
        CompletableFuture<TranslationResult> request;
        try {
            request = session.translateAgain(note.sentence);
        } catch (RuntimeException failure) {
            notebook.giveBack(store, taken);
            return CompletableFuture.completedFuture(Boolean.FALSE);
        }
        return request.handle((result, failure) -> {
            boolean replaced = failure == null && result.isTranslated();
            if (!replaced) {
                notebook.giveBack(store, taken);
            }
            changed();
            return replaced;
        });
    }

    private void changed() {
        if (session != null) {
            session.clearRenderedTranslations();
        }
        if (store.isPersistent()) {
            inBackground(store::flush);
        }
    }

    private static void inBackground(Runnable task) {
        Thread thread = new Thread(task, "universal-translator-cache");
        thread.setDaemon(true);
        thread.start();
    }
}
