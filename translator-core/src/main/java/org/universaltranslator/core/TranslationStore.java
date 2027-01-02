package org.universaltranslator.core;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cache abstraction shared by memory-only and privacy-conscious disk stores.
 *
 * <p>Eviction is <em>not</em> part of this contract. The bound and the order in which entries are
 * dropped are properties of each implementation, and callers must not depend on either: the in-memory
 * store evicts the least recently used entry, while the disk-backed store evicts the one written
 * earliest, because an access-ordered map relinks the entry on every read and that turns a hit into a
 * structural modification under the instance monitor every worker shares. A caller that needs an entry
 * to survive keeps it, or writes it again; {@link #get(String)} returning {@code null} is the only
 * thing it may conclude.
 */
public interface TranslationStore {
    String get(String key);

    /**
     * Reads a mapping without waiting for the disk, for callers on the render thread.
     *
     * <p>{@code null} also means "not known yet": a store that still has to read its file answers
     * that instead of reading it here.
     */
    default String peek(String key) {
        return get(key);
    }

    void put(String key, String value);

    /**
     * Forgets one stored mapping.
     *
     * <p>Used to revoke a write that was already committed but was afterwards found to be unusable,
     * so the bad value cannot be served again from memory or, for a disk-backed store, from the file.
     * Removing a key that is not stored is a no-op.
     *
     * @param key the source key that was passed to {@link #put(String, String)}
     */
    void remove(String key);

    void clear();

    /**
     * Writes anything {@link #put(String, String)} deliberately deferred.
     *
     * <p>A store may coalesce writes, so the owner calls this once before dropping the store to make
     * the last changes durable. Memory-only stores have nothing to write and keep the default.
     */
    default void flush() {
    }

    /** Whether the entries are kept when the game closes. */
    default boolean isPersistent() {
        return false;
    }

    /** Whether everything stored can be read without waiting for the disk. */
    default boolean isLoaded() {
        return true;
    }

    /** Size of the file, or -1 without one. */
    default long bytes() {
        return -1L;
    }

    /** A copy of the entries by the SHA-256 digest of their key, the newest last. */
    default Map<String, String> stored() {
        return new LinkedHashMap<String, String>();
    }

    /** Removes entries by the digest of their key. A file follows with the next {@link #flush()}. */
    default void forget(Collection<String> digests) {
    }

    /** Puts back entries that {@link #stored()} had returned. */
    default void restore(Map<String, String> entries) {
    }

    /**
     * What the owner keeps beside the entries: under a readable name that starts with a control
     * character, exempt from the bound of the store and untouched by {@link #clear()}.
     */
    default Map<String, String> records() {
        return Collections.emptyMap();
    }

    /**
     * Changes such records; {@code null} removes one. A file follows with the next {@link #flush()}.
     * A store without a file has nowhere to keep them and does nothing.
     */
    default void keep(Map<String, String> records) {
    }
}
