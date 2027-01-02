package org.universaltranslator.forge;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The end of a client tick, which has an event of its own here. */
final class ClientTicks {
    private ClientTicks() {
    }

    static void onEnd(Runnable action) {
        NeoForge.EVENT_BUS.addListener(
                EventPriority.NORMAL, false, ClientTickEvent.Post.class, event -> action.run());
    }
}
