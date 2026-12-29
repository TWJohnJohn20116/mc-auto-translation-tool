package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/** The text shown while the pointer rests on a part of a chat line. Minecraft 1.21.5 gave every kind of event a class of its own. */
final class HoverText {
    private HoverText() {
    }

    static HoverEvent of(Component text) {
        return new HoverEvent.ShowText(text);
    }
}
