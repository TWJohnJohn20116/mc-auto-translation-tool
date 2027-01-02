package org.universaltranslator.fabric;

/** One wrapped line of a chat message; see {@link ChatMessages}. */
interface ChatLine extends WrappedLine {
    /** Looks for news about the message the line belongs to. */
    void look();

    /** Whether the message ends with this line. */
    boolean endsMessage();
}
