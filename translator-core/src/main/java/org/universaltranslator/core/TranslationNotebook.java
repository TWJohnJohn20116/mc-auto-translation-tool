package org.universaltranslator.core;

import org.universaltranslator.core.net.CryptoSupport;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * What a store cannot tell about its entries: which sentence each belongs to, and which translation
 * the player wrote.
 *
 * <p>The store only has the digest of a sentence, because the documentation promises that no original
 * reaches the file. The originals of this session are therefore kept here, in memory only, and are
 * gone when the game closes.
 *
 * <p>A translation of the player's own does go to the file, as a {@linkplain TranslationStore#records
 * record} under a digest of the target language and the sentence. Unlike an entry it belongs to no
 * service and no surface, does not count against the size of the cache and survives emptying it.
 */
public final class TranslationNotebook {
    /** Older ones are forgotten first; the translation itself stays in the store. */
    private static final int MAXIMUM_SEEN = 4_096;
    /** Records whose digest is that of a sentence. */
    private static final String EDIT = "\u0001edit-";
    /** Records whose digest is that of a stored entry, made while its sentence was not known. */
    private static final String STORED_EDIT = "\u0001stored-";
    private static final TranslationNotebook GLOBAL = new TranslationNotebook();

    /** One sentence the way a provider is asked for it. */
    static final class Sentence {
        final String cacheKey;
        final String target;
        final TextKind kind;
        /** What is on screen, with <code>{0}</code> for each value that is not sent. */
        final String original;
        /** A line this came from; translating it leads to this sentence again. */
        final String sample;
        /** Null for a text without values in it. */
        final SentenceFrame frame;
        private String digest;

        /** Everything of the key before the surface, and everything behind it. */
        private final String keyStart;
        private final String keyEnd;

        /** @param keyPrefix what the cache key begins with; it ends with the surface */
        Sentence(String keyPrefix, String keyEnd, String target, TextKind kind, String original, String sample,
                SentenceFrame frame) {
            this.cacheKey = keyPrefix + keyEnd;
            this.keyStart = keyPrefix.substring(0, keyPrefix.length() - kind.name().length() - 1);
            this.keyEnd = keyEnd;
            this.target = target;
            this.kind = kind;
            this.original = original;
            this.sample = sample;
            this.frame = frame;
        }

        /** The same for every service and every surface. */
        private String key() {
            return target + (frame == null ? "\ntext\n" : "\nsentence\n") + original;
        }

        private synchronized String digest() {
            if (digest == null) {
                digest = CryptoSupport.sha256Hex(key());
            }
            return digest;
        }
    }

    /** A sentence with the translation it was last shown with. */
    private static final class Seen {
        private final Sentence sentence;
        private final String translation;
        /** Of the entries it is stored under, one for each surface it appeared on. */
        private final Map<String, String> digests;

        private Seen(Sentence sentence, String translation, Map<String, String> digests) {
            this.sentence = sentence;
            this.translation = translation;
            this.digests = digests;
        }
    }

    /** One line of the cache page. */
    public static final class Note {
        /** Names the line for as long as nothing changes what it is about. */
        public final String id;
        /** Null when it is only known by its digest. */
        public final String original;
        public final String translation;
        /** Null when it is only known by its digest. */
        public final TextKind kind;
        public final boolean edited;
        /** Whether it was shown in this session. */
        public final boolean recent;
        final Sentence sentence;
        private final String record;
        private final Collection<String> digests;

        private Note(String id, Sentence sentence, String translation, boolean edited, String record,
                Collection<String> digests) {
            this.id = id;
            this.sentence = sentence;
            this.original = sentence == null ? null : sentence.original;
            this.kind = sentence == null ? null : sentence.kind;
            this.recent = sentence != null;
            this.translation = translation;
            this.edited = edited;
            this.record = record;
            this.digests = digests;
        }
    }

    /** What {@link #take} removed, to be put back when nothing replaces it. */
    static final class Taken {
        private final Note note;
        private final Map<String, String> entries;

        private Taken(Note note, Map<String, String> entries) {
            this.note = note;
            this.entries = entries;
        }
    }

    /** Guarded by {@code this}, like everything below; the newest is the last. */
    private final Map<String, Seen> seen = new LinkedHashMap<String, Seen>();
    /** The records of the player's translations under the names they have in the store. */
    private final Map<String, String> edits = new LinkedHashMap<String, String>();
    private int storedEdits;
    private final Set<TranslationStore> attached =
            Collections.newSetFromMap(new WeakHashMap<TranslationStore, Boolean>());
    /** Lets the render path skip the digests while there is nothing they could find. */
    private volatile boolean anyEdits;
    private volatile long revision;

    /** The one of the running game; it outlives the sessions, which a change of settings replaces. */
    public static TranslationNotebook global() {
        return GLOBAL;
    }

    /** Changes whenever the lines may have. */
    long revision() {
        return revision;
    }

    // ------------------------------------------------------------------ the translation path

    /**
     * Reads the edits of a store, and hands it those made while another one was in use.
     *
     * <p>Reads the file when the store has not done so yet, so it belongs to a worker.
     */
    void attach(TranslationStore store) {
        Map<String, String> stored = store.records();
        if (!store.isLoaded()) {
            // Too slow a disk; attached now, the edits in the file would be missing for good.
            return;
        }
        synchronized (this) {
            Map<String, String> missing = new LinkedHashMap<String, String>(edits);
            for (Map.Entry<String, String> record : stored.entrySet()) {
                String name = record.getKey();
                if (!name.startsWith(EDIT) && !name.startsWith(STORED_EDIT)) {
                    continue;
                }
                String known = edits.get(name);
                if (known == null) {
                    edits.put(name, record.getValue());
                } else if (known.equals(record.getValue())) {
                    missing.remove(name);
                }
            }
            if (attached.add(store)) {
                revision++;
            }
            countEdits();
            if (!missing.isEmpty()) {
                store.keep(missing);
            }
        }
    }

    synchronized boolean isAttached(TranslationStore store) {
        return attached.contains(store);
    }

    /** The translation the player wrote for it, or {@code null}. */
    String edited(Sentence sentence, TranslationStore store) {
        if (!anyEdits) {
            return null;
        }
        String name = EDIT + sentence.digest();
        synchronized (this) {
            String edit = edits.get(name);
            if (edit != null || storedEdits == 0) {
                return edit;
            }
        }
        String storedName = STORED_EDIT + CryptoSupport.sha256Hex(sentence.cacheKey);
        synchronized (this) {
            String edit = edits.remove(storedName);
            if (edit == null) {
                return null;
            }
            // Its sentence is known now, so the edit no longer has to depend on the service.
            edits.put(name, edit);
            countEdits();
            Map<String, String> changes = new LinkedHashMap<String, String>();
            changes.put(storedName, null);
            changes.put(name, edit);
            store.keep(changes);
            return edit;
        }
    }

    /** Remembers a sentence that is about to be shown, with what is stored for it. */
    synchronized void saw(Sentence sentence, String translation) {
        String key = sentence.key();
        Seen before = seen.remove(key);
        Map<String, String> digests = before == null ? new LinkedHashMap<String, String>(2) : before.digests;
        if (!digests.containsKey(sentence.cacheKey)) {
            digests.put(sentence.cacheKey, "");
        }
        seen.put(key, new Seen(sentence, translation, digests));
        if (seen.size() > MAXIMUM_SEEN) {
            seen.remove(seen.keySet().iterator().next());
        }
        revision++;
    }

    // ------------------------------------------------------------------ the cache page

    /**
     * Everything there is to show for {@code store}, the sentence seen last first.
     *
     * @param traditional whether entries of earlier sessions get the characters they are shown with
     */
    List<Note> notes(TranslationStore store, boolean traditional) {
        Map<String, String> entries = store.stored();
        List<Note> notes = new ArrayList<Note>(entries.size() + 16);
        synchronized (this) {
            Set<String> records = new HashSet<String>();
            for (Seen line : seen.values()) {
                for (Map.Entry<String, String> digest : line.digests.entrySet()) {
                    if (digest.getValue().isEmpty()) {
                        digest.setValue(CryptoSupport.sha256Hex(digest.getKey()));
                    }
                    entries.remove(digest.getValue());
                }
                String record = anyEdits ? EDIT + line.sentence.digest() : "";
                String edit = edits.get(record);
                if (edit != null) {
                    records.add(record);
                }
                notes.add(new Note(line.sentence.key(), line.sentence, edit == null ? line.translation : edit,
                        edit != null, record, new ArrayList<String>(line.digests.values())));
            }
            Collections.reverse(notes);
            List<Note> unknown = new ArrayList<Note>(entries.size() + edits.size());
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                unknown.add(new Note(entry.getKey(), null,
                        traditional ? TraditionalChinese.convert(entry.getValue()) : entry.getValue(), false,
                        STORED_EDIT + entry.getKey(), Collections.singleton(entry.getKey())));
            }
            for (Map.Entry<String, String> edit : edits.entrySet()) {
                if (!records.contains(edit.getKey())) {
                    String name = edit.getKey();
                    unknown.add(new Note(name.startsWith(STORED_EDIT) ? name.substring(STORED_EDIT.length()) : name,
                            null, edit.getValue(), true, name, Collections.<String>emptyList()));
                }
            }
            Collections.reverse(unknown);
            notes.addAll(unknown);
        }
        return notes;
    }

    /** Puts a translation of the player's own in the place of what is stored. */
    void edit(TranslationStore store, Note note, String translation) {
        synchronized (this) {
            store.forget(digests(note));
            String name = note.sentence == null ? note.record : EDIT + note.sentence.digest();
            // Written again rather than changed, so that the newest edit is the last.
            edits.remove(name);
            edits.put(name, translation);
            countEdits();
            store.keep(Collections.singletonMap(name, translation));
            revision++;
        }
    }

    /** Forgets a sentence, so that it is translated again once it appears. */
    Taken take(TranslationStore store, Note note) {
        synchronized (this) {
            Collection<String> digests = digests(note);
            Map<String, String> removed = store.stored();
            removed.keySet().retainAll(digests);
            store.forget(digests);
            if (note.edited) {
                edits.remove(note.record);
                countEdits();
                store.keep(Collections.<String, String>singletonMap(note.record, null));
            }
            if (note.sentence != null) {
                seen.remove(note.sentence.key());
            }
            revision++;
            return new Taken(note, removed);
        }
    }

    /** Undoes a {@link #take}. */
    void giveBack(TranslationStore store, Taken taken) {
        synchronized (this) {
            Note note = taken.note;
            store.restore(taken.entries);
            if (note.edited) {
                edits.put(note.record, note.translation);
                countEdits();
                store.keep(Collections.singletonMap(note.record, note.translation));
            }
            if (note.sentence != null && !seen.containsKey(note.sentence.key())) {
                saw(note.sentence, note.translation);
            }
            revision++;
        }
    }

    void clear(TranslationStore store, boolean keepEdits) {
        synchronized (this) {
            if (!keepEdits) {
                Map<String, String> gone = new LinkedHashMap<String, String>();
                for (String name : edits.keySet()) {
                    gone.put(name, null);
                }
                store.keep(gone);
                edits.clear();
                seen.clear();
            } else {
                seen.values().removeIf(line -> !edits.containsKey(EDIT + line.sentence.digest()));
            }
            countEdits();
            revision++;
        }
        store.clear();
    }

    /**
     * The digests an entry for this sentence can have.
     *
     * <p>Not only those that were seen: the same words may be stored for another surface since an
     * earlier session, and there they would stay as a line nobody can tell anything about.
     */
    private static Collection<String> digests(Note note) {
        if (note.sentence == null) {
            return note.digests;
        }
        Set<String> all = new LinkedHashSet<String>(note.digests);
        for (TextKind kind : TextKind.values()) {
            all.add(CryptoSupport.sha256Hex(
                    note.sentence.keyStart + kind.name() + '\n' + note.sentence.keyEnd));
        }
        return all;
    }

    private void countEdits() {
        int count = 0;
        for (String name : edits.keySet()) {
            count += name.startsWith(STORED_EDIT) ? 1 : 0;
        }
        storedEdits = count;
        anyEdits = !edits.isEmpty();
    }
}
