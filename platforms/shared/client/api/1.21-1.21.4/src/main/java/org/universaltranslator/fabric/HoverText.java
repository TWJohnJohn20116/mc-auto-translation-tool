package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/** The text shown while the pointer rests on a part of a chat line. Up to Minecraft 1.21.4 every kind of event is one class. */
final class HoverText {
    private HoverText() {
    }

    static HoverEvent of(Component text) {
        return new HoverEvent(HoverEvent.Action.SHOW_TEXT, text);
    }
}
