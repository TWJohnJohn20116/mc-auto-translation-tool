package org.universaltranslator.fabric;

/** A line the chat keeps, for which a mixin remembers to which message it belongs; see {@link ChatRows}. */
public interface KeptRow {
    /** Null until {@link ChatRows#mark} has seen it. */
    Object universalTranslator$line();

    void universalTranslator$belongTo(Object line);
}
