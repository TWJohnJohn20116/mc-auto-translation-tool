package org.universaltranslator.core;

/** Why a text is drawn in its original wording, as far as that is worth telling the player. */
public enum TextProgress {
    /** Translated, not meant to be translated, or not handed over yet. */
    NONE,
    TRANSLATING,
    /** The last attempt failed; the next one follows by itself. */
    FAILED
}
