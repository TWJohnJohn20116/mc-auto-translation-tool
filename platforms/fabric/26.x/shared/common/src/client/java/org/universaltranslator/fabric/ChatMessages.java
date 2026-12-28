package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.universaltranslator.core.StyledTranslation;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationTextColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Translates chat message by message instead of line by line.
 *
 * <p>The chat keeps the lines a message was wrapped to. Translating each of those on its own cut a
 * sentence wherever the chat box happened to end, so {@code "to get a free"} and {@code "key."} were
 * two requests and two unrelated translations. Here the whole message is translated, and the chat
 * wraps the translation: when one arrives, {@link #takeLayoutRequest()} has it lay the messages out
 * again. That also gives the line the number of rows it needs, and clicks land on the right words.
 *
 * <p>Render thread only, like the chat itself.
 */
public final class ChatMessages {
    /** The chat keeps 100 messages; the rest is for the ones a filter hides. */
    private static final int REMEMBERED_MESSAGES = 256;
    /** A line is drawn and measured several times per frame, and one look per frame is enough. */
    private static final long LOOK_INTERVAL_NANOS = 15_000_000L;
    /** Translations arrive in bursts, and laying out wraps every message of the chat. */
    private static final long LAYOUT_INTERVAL_NANOS = 50_000_000L;

    private static final Map<Component, Message> MESSAGES =
            new LinkedHashMap<Component, Message>(64, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<Component, Message> eldest) {
                    return size() > REMEMBERED_MESSAGES;
                }
            };
    private static boolean layoutNeeded;
    private static long laidOutAt = System.nanoTime() - LAYOUT_INTERVAL_NANOS;

    private ChatMessages() {
    }

    /** What the chat has to wrap for {@code content}: its translation once there is one. */
    public static FormattedText shown(Component content) {
        return message(content).shown;
    }

    /** Marks the wrapped lines of {@code content}, so that they are not translated again. */
    public static List<FormattedCharSequence> lines(
            Component content, List<FormattedCharSequence> wrapped) {
        Message message = message(content);
        List<FormattedCharSequence> lines = new ArrayList<FormattedCharSequence>(wrapped.size());
        for (FormattedCharSequence line : wrapped) {
            lines.add(new Line(message, line));
        }
        return lines;
    }

    /** True for a line of the chat, which is drawn as it is. Looks for news about its message. */
    static boolean isLine(FormattedCharSequence text) {
        if (!(text instanceof Line)) {
            return false;
        }
        ((Line) text).message.look();
        return true;
    }

    /** Whether a message on screen changed since the chat was laid out; answers true once. */
    public static boolean takeLayoutRequest() {
        long now = System.nanoTime();
        if (!layoutNeeded || now - laidOutAt < LAYOUT_INTERVAL_NANOS) {
            return false;
        }
        layoutNeeded = false;
        laidOutAt = now;
        return true;
    }

    private static Message message(Component content) {
        Message message = MESSAGES.get(content);
        if (message == null) {
            message = new Message(content);
            MESSAGES.put(content, message);
            // A new message is on screen right away, and an answer that is known already saves it
            // from showing the original first. The others are looked up when they are drawn.
            boolean waiting = layoutNeeded;
            message.look();
            layoutNeeded = waiting;
        }
        return message;
    }

    private static final class Message {
        private final Component original;
        private final String text;
        private Component shown;
        private String shownText;
        private TranslationTextColor shownColor;
        /** Highlighted phrases of the original that have no translation yet. */
        private List<String> missing = Collections.emptyList();
        private long lookedAt;
        private boolean looked;

        private Message(Component original) {
            this.original = original;
            this.text = original.getString();
            this.shown = original;
            this.shownText = text;
        }

        private void look() {
            long now = System.nanoTime();
            if (looked && now - lookedAt < LOOK_INTERVAL_NANOS) {
                return;
            }
            looked = true;
            lookedAt = now;
            String translated = FabricTranslationRuntime.translateForRender(text, TextKind.CHAT);
            boolean unchanged = translated.equals(text);
            TranslationTextColor color = unchanged ? null : FabricTranslationRuntime.translatedTextColor();
            if (translated.equals(shownText) && color == shownColor && !phraseArrived()) {
                return;
            }
            shownText = translated;
            shownColor = color;
            missing = Collections.emptyList();
            shown = unchanged ? original : style(translated);
            layoutNeeded = true;
        }

        private boolean phraseArrived() {
            for (String phrase : missing) {
                if (!phrase.equals(FabricTranslationRuntime.translateForRender(phrase, TextKind.CHAT))) {
                    return true;
                }
            }
            return false;
        }

        private Component style(String translated) {
            final List<String> unknown = new ArrayList<String>();
            // With both languages in one line the highlighted words are there in the original.
            StyledTranslation.Phrases phrases = translated.startsWith(text) ? null : phrase -> {
                String known = FabricTranslationRuntime.translateForRender(phrase, TextKind.CHAT);
                if (known.equals(phrase)) {
                    unknown.add(phrase);
                } else if (known.startsWith(phrase)) {
                    return phrase;
                }
                return known;
            };
            FormattedCharSequence characters = original.getVisualOrderText();
            Component styled = StyledLines.restyle(characters, text, translated, phrases);
            missing = unknown;
            return styled != null ? styled : RenderedTextBridge.singleStyle(characters, translated);
        }
    }

    private static final class Line implements FormattedCharSequence {
        private final Message message;
        private final FormattedCharSequence characters;

        private Line(Message message, FormattedCharSequence characters) {
            this.message = message;
            this.characters = characters;
        }

        @Override
        public boolean accept(FormattedCharSink sink) {
            return characters.accept(sink);
        }
    }
}
