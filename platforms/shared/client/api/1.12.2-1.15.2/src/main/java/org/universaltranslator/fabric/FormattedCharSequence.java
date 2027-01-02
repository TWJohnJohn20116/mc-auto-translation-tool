package org.universaltranslator.fabric;

/** Styled characters in the order they are drawn in; stands in for the type of the same name from Minecraft 1.16.2 on. */
public interface FormattedCharSequence {
    /** @return false when {@code sink} stopped before the end */
    boolean accept(FormattedCharSink sink);
}
