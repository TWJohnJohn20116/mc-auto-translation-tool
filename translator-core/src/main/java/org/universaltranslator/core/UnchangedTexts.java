package org.universaltranslator.core;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Texts the render hooks already answered with themselves, remembered for one client tick.
 *
 * <p>The drawing hook and the measuring hook are handed the same line, so the second one can be
 * answered from here instead of running the whole guard chain again. The answer belongs to the
 * surface it was given on: the same words may be translated on a sign and still be waiting for a
 * provider in the chat. One set for every surface let the waiting one answer for the finished one,
 * so for the rest of that tick the finished translation fell back to the original and came back on
 * the next tick.
 *
 * <p>{@link TextKind#OTHER} is the exception, because Minecraft 26.x prepares the text of every
 * surface in one later pass that no longer knows the surface. That pass accepts the answer of any
 * surface, otherwise a waiting chat line would be requested a second time as unclassified text.
 *
 * <p>Not thread-safe: each render thread owns one.
 */
public final class UnchangedTexts {
    /** Most texts one surface keeps; one frame cannot legitimately need more. */
    private static final int MAXIMUM_TEXTS = 512;

    private final Map<TextKind, Set<String>> texts =
            new EnumMap<TextKind, Set<String>>(TextKind.class);

    /** Records that {@code text} was drawn as itself on {@code kind}. */
    public void remember(TextKind kind, String text) {
        if (text == null) {
            return;
        }
        TextKind surface = kind == null ? TextKind.OTHER : kind;
        Set<String> known = texts.get(surface);
        if (known == null) {
            known = new HashSet<String>();
            texts.put(surface, known);
        } else if (known.size() >= MAXIMUM_TEXTS) {
            known.clear();
        }
        known.add(text);
    }

    /** Whether {@code text} was already drawn as itself where {@code kind} may rely on it. */
    public boolean contains(TextKind kind, String text) {
        if (text == null || texts.isEmpty()) {
            return false;
        }
        if (kind != null && kind != TextKind.OTHER) {
            Set<String> known = texts.get(kind);
            return known != null && known.contains(text);
        }
        for (Set<String> known : texts.values()) {
            if (known.contains(text)) {
                return true;
            }
        }
        return false;
    }
}
