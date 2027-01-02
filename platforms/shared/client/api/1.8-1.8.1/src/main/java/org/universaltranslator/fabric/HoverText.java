package org.universaltranslator.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverAction;
import net.minecraft.network.chat.HoverEvent;

/**
 * The text shown while the pointer rests on a part of a chat line. Up to Minecraft 1.8.1 the kinds
 * of events are not inside the class of the event.
 */
final class HoverText {
    private HoverText() {
    }

    static HoverEvent of(Component text) {
        return new HoverEvent(HoverAction.SHOW_TEXT, text);
    }
}
