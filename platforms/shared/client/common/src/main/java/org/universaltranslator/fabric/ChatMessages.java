package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.universaltranslator.core.HudStatus;
import org.universaltranslator.core.StyledTranslation;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TextProgress;
import org.universaltranslator.core.TranslationTextColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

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
    /** Most translations arrive sooner than this, and a mark for those would only flicker. */
    private static final long MARK_DELAY_NANOS = 500_000_000L;

    private static final Map<Key, Message> MESSAGES =
            new LinkedHashMap<Key, Message>(64, 0.75f, true) {
                private static final long serialVersionUID = 1L;

                @Override
                protected boolean removeEldestEntry(Map.Entry<Key, Message> eldest) {
                    return size() > REMEMBERED_MESSAGES;
                }
            };
    private static BooleanSupplier marked = () -> false;
    private static boolean layoutNeeded;
    private static long laidOutAt = System.nanoTime() - LAYOUT_INTERVAL_NANOS;

    private ChatMessages() {
    }

    /**
     * Has messages that are still being translated, or could not be, end in a small mark.
     *
     * <p>Off until the client has started and can read the switch in the settings.
     */
    static void markWhen(BooleanSupplier condition) {
        marked = condition;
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
            lines.add(new Line(message, line, lines.size() == wrapped.size() - 1));
        }
        return lines;
    }

    /** True for a line of the chat, which is drawn as it is. Looks for news about its message. */
    static boolean isLine(Object text) {
        if (!(text instanceof ChatLine)) {
            return false;
        }
        ((ChatLine) text).look();
        return true;
    }

    /** Whether {@code text} is a line of the chat with which its message ends. */
    static boolean isLastLine(Object text) {
        return text instanceof ChatLine && ((ChatLine) text).endsMessage();
    }

    /** Whether a row the chat keeps is the last one of its message. */
    public static boolean endsMessage(Object row) {
        return GameGui.endsMessage(row);
    }

    /** How many messages the rows from the newest up to {@code row} belong to, and 0 where the chat is not scrolled. */
    public static int messagesUpTo(List<?> rows, int row) {
        int messages = 0;
        if (row > 0 && row < rows.size()) {
            for (Object kept : rows.subList(0, row + 1)) {
                // The newest row comes first, so a message begins with its last line.
                if (endsMessage(kept)) {
                    messages++;
                }
            }
        }
        return messages;
    }

    /** The row the chat has to be scrolled to, so that it stands where {@link #messagesUpTo} counted {@code messages}. */
    public static int rowAt(List<?> rows, int messages, int visibleRows) {
        int row = 0;
        for (int seen = 0; row < rows.size(); row++) {
            if (endsMessage(rows.get(row)) && ++seen == messages) {
                break;
            }
        }
        return Math.max(0, Math.min(row, rows.size() - visibleRows));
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
        Key key = new Key(content);
        Message message = MESSAGES.get(key);
        if (message == null) {
            message = new Message(content);
            MESSAGES.put(key, message);
            // A new message is on screen right away, and an answer that is known already saves it
            // from showing the original first. The others are looked up when they are drawn.
            boolean waiting = layoutNeeded;
            message.look();
            layoutNeeded = waiting;
        }
        return message;
    }

    /**
     * A message to look up by what it says.
     *
     * <p>Minecraft 1.7.2 to 1.12.2 cannot hash every message: a component has no style until somebody asks for it,
     * and a style no click event or colour of its own, and {@code hashCode()} fails on either. Comparing is safe.
     */
    private static final class Key {
        private final Component content;
        private final int hash;

        private Key(Component content) {
            this.content = content;
            this.hash = content.getString().hashCode();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key && content.equals(((Key) other).content);
        }

        @Override
        public int hashCode() {
            return hash;
        }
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
        private TextProgress mark = TextProgress.NONE;
        private boolean waiting;
        private long waitingSince;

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
            TextProgress progress = unchanged ? progress(now) : TextProgress.NONE;
            if (translated.equals(shownText) && color == shownColor && progress == mark && !phraseArrived()) {
                return;
            }
            shownText = translated;
            shownColor = color;
            mark = progress;
            missing = Collections.emptyList();
            shown = unchanged ? withMark() : style(translated);
            layoutNeeded = true;
        }

        /** What to mark; a wait counts only once it is long enough to be noticed. */
        private TextProgress progress(long now) {
            if (!marked.getAsBoolean()) {
                return TextProgress.NONE;
            }
            TextProgress current = FabricTranslationRuntimeBase.renderProgress(text, TextKind.CHAT);
            if (current != TextProgress.TRANSLATING) {
                waiting = false;
                return current;
            }
            if (!waiting) {
                waiting = true;
                waitingSince = now;
            }
            return now - waitingSince >= MARK_DELAY_NANOS ? current : mark;
        }

        /** Part of what the chat wraps, so a mark never sticks out of a full line. */
        private Component withMark() {
            if (mark == TextProgress.NONE) {
                return original;
            }
            boolean failed = mark == TextProgress.FAILED;
            return Texts.empty().append(original)
                    .append(Texts.styled(failed ? " !" : " \u2026", Styles.mark(failed, Texts.translatable(
                            HudStatus.PREFIX + (failed ? "mark_failed" : "mark_working")))));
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
            FormattedCharSequence characters = Texts.ordered(original);
            Component styled = StyledLines.restyle(characters, text, translated, phrases);
            missing = unknown;
            return styled != null ? styled : RenderedTextBridge.singleStyle(characters, translated);
        }
    }

    private static final class Line implements FormattedCharSequence, ChatLine {
        private final Message message;
        private final FormattedCharSequence characters;
        private final boolean last;

        private Line(Message message, FormattedCharSequence characters, boolean last) {
            this.message = message;
            this.characters = characters;
            this.last = last;
        }

        @Override
        public boolean accept(FormattedCharSink sink) {
            return characters.accept(sink);
        }

        @Override
        public void look() {
            message.look();
        }

        @Override
        public boolean endsMessage() {
            return last;
        }
    }
}
