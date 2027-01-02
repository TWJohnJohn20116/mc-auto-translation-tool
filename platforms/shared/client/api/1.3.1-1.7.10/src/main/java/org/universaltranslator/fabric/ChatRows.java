package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tells the lines of the chat which message they belong to.
 *
 * <p>Up to Minecraft 1.7.10 the game wraps a message as it goes and keeps strings, so the lines are looked up after that.
 */
public final class ChatRows {
    /**
     * The number of the message that lists the names and commands the tab key can complete. They only work as they are.
     */
    public static final int COMPLETIONS = 1;
    private static final ChatLine OF_NO_MESSAGE = new ChatLine() {
        @Override
        public void look() {
            // Nothing is translated.
        }

        @Override
        public boolean endsMessage() {
            return false;
        }
    };

    private ChatRows() {
    }

    /**
     * Marks the lines that have just been added.
     *
     * @param message what they were wrapped from, or null when it is not translated
     * @param rows    everything the chat keeps, the newest first, which is the last line of its message
     */
    public static void mark(Component message, List<?> rows) {
        List<KeptRow> added = new ArrayList<KeptRow>();
        for (Object row : rows) {
            KeptRow kept = (KeptRow) row;
            if (kept.universalTranslator$line() != null) {
                break;
            }
            added.add(kept);
        }
        List<FormattedCharSequence> lines = message == null ? null : ChatMessages.lines(message,
                Collections.nCopies(added.size(), ColoredText.of(Texts.empty())));
        for (int index = 0; index < added.size(); index++) {
            added.get(index).universalTranslator$belongTo(
                    lines == null ? OF_NO_MESSAGE : lines.get(added.size() - 1 - index));
        }
    }

    /** What the chat has to wrap for {@code message}: its translation once there is one. */
    public static Component shown(Component message) {
        return ChatMessages.shown(message);
    }

    /** The same for a message that is a string with formatting codes. */
    public static String shown(String message) {
        Component original = ColoredText.component(message);
        Component shown = shown(original);
        return shown.equals(original) ? message : ColoredText.codes(shown);
    }

    /** Looks for news about the message {@code line} belongs to. */
    public static void look(Object line) {
        ChatMessages.isLine(line);
    }
}
