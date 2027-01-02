package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

import java.util.ArrayList;
import java.util.List;

/** A wrapped line of a chat message, which the chat keeps as a component before Minecraft 1.16. */
public final class ChatRow extends TextComponent implements ChatLine {
    /**
     * The number of the message in which Minecraft 1.12.2 lists the names and commands the tab key can complete.
     * They only work as they are. Nothing uses the number in later versions.
     */
    public static final int COMPLETIONS = 1;

    private final ChatLine line;

    private ChatRow(ChatLine line, Component characters) {
        super("");
        this.line = line;
        append(characters);
    }

    /** What the chat has to wrap for {@code message}: its translation once there is one. */
    public static Component shown(Component message) {
        return ChatMessages.shown(message);
    }

    /** Marks the wrapped lines of {@code message}; see {@link ChatMessages#lines}. */
    public static List<Component> rows(Component message, List<Component> wrapped) {
        List<FormattedCharSequence> characters = new ArrayList<FormattedCharSequence>(wrapped.size());
        for (Component line : wrapped) {
            characters.add(ColoredText.of(line));
        }
        List<FormattedCharSequence> lines = ChatMessages.lines(message, characters);
        List<Component> rows = new ArrayList<Component>(wrapped.size());
        for (int index = 0; index < wrapped.size(); index++) {
            rows.add(new ChatRow((ChatLine) lines.get(index), wrapped.get(index)));
        }
        return rows;
    }

    /** Looks for news about the message {@code row} belongs to. */
    public static void look(Component row) {
        ChatMessages.isLine(row);
    }

    @Override
    public void look() {
        line.look();
    }

    @Override
    public boolean endsMessage() {
        return line.endsMessage();
    }
}
