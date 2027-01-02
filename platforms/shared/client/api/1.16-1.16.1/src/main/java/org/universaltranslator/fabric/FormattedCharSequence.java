package org.universaltranslator.fabric;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/**
 * Styled characters in the order they are drawn in.
 *
 * <p>Stands in for the type of the same name from Minecraft 1.16.2 on. Before that the game wraps and draws
 * {@link FormattedText}, which this therefore is as well.
 */
public interface FormattedCharSequence extends FormattedText {
    /** @return false when {@code sink} stopped before the end */
    boolean accept(FormattedCharSink sink);

    @Override
    default <T> Optional<T> visit(ContentConsumer<T> consumer) {
        return visit((style, text) -> consumer.accept(text), Style.EMPTY);
    }

    /** Hands over one part for every change of the style. */
    @Override
    default <T> Optional<T> visit(StyledContentConsumer<T> consumer, Style base) {
        StringBuilder part = new StringBuilder();
        Style[] styleOfPart = {Style.EMPTY};
        Object[] answer = {Optional.empty()};
        boolean finished = accept((index, style, codePoint) -> {
            if (part.length() > 0 && !style.equals(styleOfPart[0])) {
                Optional<T> found = consumer.accept(styleOfPart[0].applyTo(base), part.toString());
                part.setLength(0);
                if (found.isPresent()) {
                    answer[0] = found;
                    return false;
                }
            }
            styleOfPart[0] = style;
            part.appendCodePoint(codePoint);
            return true;
        });
        if (finished && part.length() > 0) {
            return consumer.accept(styleOfPart[0].applyTo(base), part.toString());
        }
        @SuppressWarnings("unchecked")
        Optional<T> found = (Optional<T>) answer[0];
        return found;
    }
}
