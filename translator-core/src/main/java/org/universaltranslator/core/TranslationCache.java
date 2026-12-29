package org.universaltranslator.core;

import org.universaltranslator.core.net.CryptoSupport;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Thread-safe bounded in-memory cache that evicts the entry written earliest.
 *
 * <p>Insertion order, not access order, for the reason {@link TranslationStore} spells out: an
 * access-ordered map relinks the entry on every read, so a hit becomes a structural modification
 * inside the instance monitor that every worker shares, and the disk-backed store was already built
 * the other way round. The two implementations of one interface must not disagree on whether a read
 * writes.
 */
public final class TranslationCache implements TranslationStore {
    private final Map<String, String> entries;
    /** Digests of the keys that {@link #stored()} has been asked about, removed ones included. */
    private final Map<String, String> digests = new LinkedHashMap<String, String>();

    public TranslationCache(final int maximumEntries) {
        if (maximumEntries < 1) {
            throw new IllegalArgumentException("maximumEntries must be positive");
        }
        this.entries = new LinkedHashMap<String, String>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > maximumEntries;
            }
        };
    }

    @Override
    public synchronized String get(String key) {
        return entries.get(key);
    }

    @Override
    public synchronized void put(String key, String value) {
        entries.put(key, value);
    }

    @Override
    public synchronized void remove(String key) {
        entries.remove(key);
    }

    public synchronized int size() {
        return entries.size();
    }

    @Override
    public synchronized void clear() {
        entries.clear();
        digests.clear();
    }

    @Override
    public synchronized Map<String, String> stored() {
        if (digests.size() > entries.size() + 1_000) {
            digests.keySet().retainAll(entries.keySet());
        }
        Map<String, String> stored = new LinkedHashMap<String, String>(entries.size() * 2);
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            stored.put(digests.computeIfAbsent(entry.getKey(), CryptoSupport::sha256Hex), entry.getValue());
        }
        return stored;
    }

    @Override
    public synchronized void forget(Collection<String> forgotten) {
        final Set<String> wanted = new HashSet<String>(forgotten);
        entries.keySet().removeIf(key -> wanted.contains(
                digests.computeIfAbsent(key, CryptoSupport::sha256Hex)));
    }

    @Override
    public synchronized void restore(Map<String, String> restored) {
        for (Map.Entry<String, String> digest : digests.entrySet()) {
            String value = restored.get(digest.getValue());
            if (value != null) {
                entries.putIfAbsent(digest.getKey(), value);
            }
        }
    }
}
