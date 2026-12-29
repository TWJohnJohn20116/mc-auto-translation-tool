package org.universaltranslator.fabric;

import net.fabricmc.fabric.api.event.client.ClientTickCallback;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The events of Fabric API the client listens to.
 *
 * <p>For Minecraft 1.16 it has only the oldest ones.
 */
final class LoaderEvents {
    private LoaderEvents() {
    }

    static void onTick(Runnable listener) {
        ClientTickCallback.EVENT.register(client -> listener.run());
    }

    /** Returns false when this Fabric API has no event for it. */
    static boolean onStop(Runnable listener) {
        return false;
    }

    /**
     * @param allowed whether the game may send a message itself
     * @param sent    learns what it sends
     */
    static void onSend(Predicate<String> allowed, Consumer<String> sent) {
        // Without an event for it, a mixin asks GameClient.allowsToSend instead.
    }
}
