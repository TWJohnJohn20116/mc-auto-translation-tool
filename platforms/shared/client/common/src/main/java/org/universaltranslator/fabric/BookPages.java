package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationDisplayMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Translates a written book page by page instead of line by line.
 *
 * <p>Like the chat, a book keeps the lines a page was wrapped to, and each of those on its own is a piece of a
 * sentence. Here the whole page is translated and the book wraps the translation; {@link #changed()} tells it to do so
 * again when one arrives.
 *
 * <p>Render thread only. There is one book on the screen, so the page it shows is all there is to remember.
 */
public final class BookPages {
    private static Page current;

    private BookPages() {
    }

    /** What the book has to wrap for {@code page}: its translation once there is one. */
    public static Component shown(FormattedText page) {
        Component original = page instanceof Component ? (Component) page : Texts.literal(PlainText.of(page));
        if (current == null || !current.isOf(original)) {
            current = new Page(original);
        }
        current.look();
        return current.shown();
    }

    /** Whether the page has to be wrapped again, because what to show for it has changed. */
    public static boolean changed() {
        return current != null && current.look();
    }

    /** Marks the lines a page was wrapped to, so that they are not translated again. */
    public static List<FormattedCharSequence> lines(List<FormattedCharSequence> wrapped) {
        if (wrapped.isEmpty() || wrapped.get(0) instanceof Line) {
            return wrapped;
        }
        List<FormattedCharSequence> lines = new ArrayList<FormattedCharSequence>(wrapped.size());
        for (FormattedCharSequence line : wrapped) {
            lines.add(new Line(line));
        }
        return lines;
    }

    private static final class Page extends WholeText {
        private Page(Component original) {
            super(original, TextKind.BOOK);
        }

        /** A page has no room for both languages, and what does not fit on it is not drawn. */
        @Override
        String answer(String words) {
            return TranslationDisplayMode.withoutOriginal(words, super.answer(words));
        }
    }

    private static final class Line implements FormattedCharSequence, WrappedLine {
        private final FormattedCharSequence characters;

        private Line(FormattedCharSequence characters) {
            this.characters = characters;
        }

        @Override
        public boolean accept(FormattedCharSink sink) {
            return characters.accept(sink);
        }
    }
}
