package org.universaltranslator.fabric;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The events of Fabric API the client listens to.
 *
 * <p>From Minecraft 1.20 on all of them exist.
 */
final class LoaderEvents {
    private LoaderEvents() {
    }

    static void onTick(Runnable listener) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> listener.run());
    }

    /** Returns false when this Fabric API has no event for it. */
    static boolean onStop(Runnable listener) {
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> listener.run());
        return true;
    }

    /**
     * @param allowed whether the game may send a message itself
     * @param sent    learns what it sends
     */
    static void onSend(Predicate<String> allowed, Consumer<String> sent) {
        ClientSendMessageEvents.ALLOW_CHAT.register(allowed::test);
        ClientSendMessageEvents.CHAT.register(sent::accept);
    }
}
