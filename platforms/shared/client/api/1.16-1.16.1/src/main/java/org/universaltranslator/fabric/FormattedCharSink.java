package org.universaltranslator.fabric;

import net.minecraft.network.chat.Style;

/** Receives the characters of a text; stands in for the type of the same name from Minecraft 1.16.2 on. */
@FunctionalInterface
public interface FormattedCharSink {
    /** @return whether to go on */
    boolean accept(int index, Style style, int codePoint);
}
