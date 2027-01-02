package org.universaltranslator.fabric;

import net.minecraft.client.StringDecomposer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

import java.util.ArrayList;
import java.util.List;

/** Turns the lines of Minecraft 1.16 and 1.16.1 into {@link FormattedCharSequence}s and has them translated. */
public final class WrappedText implements FormattedCharSequence {
    private final FormattedText text;

    private WrappedText(FormattedText text) {
        this.text = text;
    }

    static FormattedCharSequence of(FormattedText text) {
        return text instanceof FormattedCharSequence ? (FormattedCharSequence) text : new WrappedText(text);
    }

    /** Translates what the game is about to draw or measure; the answer is {@code text} when nothing changed. */
    public static FormattedText translate(FormattedText text) {
        if (text == null) {
            return null;
        }
        if (text instanceof Component) {
            return RenderedTextBridge.translate((Component) text);
        }
        FormattedCharSequence characters = of(text);
        FormattedCharSequence translated = RenderedTextBridge.translate(characters);
        return translated == characters ? text : translated;
    }

    /** Marks the wrapped lines of a chat message; see {@link ChatMessages#lines}. */
    public static List<FormattedText> chatLines(Component message, List<FormattedText> wrapped) {
        return new ArrayList<FormattedText>(ChatMessages.lines(message, characters(wrapped)));
    }

    /** Marks the wrapped lines of a page; see {@link BookPages#lines}. */
    public static List<FormattedText> bookLines(List<FormattedText> wrapped) {
        return new ArrayList<FormattedText>(BookPages.lines(characters(wrapped)));
    }

    private static List<FormattedCharSequence> characters(List<FormattedText> wrapped) {
        List<FormattedCharSequence> lines = new ArrayList<FormattedCharSequence>(wrapped.size());
        for (FormattedText line : wrapped) {
            lines.add(of(line));
        }
        return lines;
    }

    @Override
    public boolean accept(FormattedCharSink sink) {
        return StringDecomposer.iterateFormatted(text, Style.EMPTY, sink::accept);
    }
}
