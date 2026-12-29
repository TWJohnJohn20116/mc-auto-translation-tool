package org.universaltranslator.forge;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;

/** The end of a client tick, which these versions report as a phase of one event. */
final class ClientTicks {
    private ClientTicks() {
    }

    static void onEnd(Runnable action) {
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END) {
                action.run();
            }
        });
    }
}
