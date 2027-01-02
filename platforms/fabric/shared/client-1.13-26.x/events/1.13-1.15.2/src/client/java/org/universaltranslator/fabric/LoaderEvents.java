package org.universaltranslator.fabric;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The events the client listens to, without Fabric API.
 *
 * <p>Before Minecraft 1.16 there is no Fabric API that covers every version: 1.13 has none at all and 1.14 a
 * different one for nearly every release. Nobody should have to look for the right one, so mixins of this mod
 * report what it needs to know.
 */
public final class LoaderEvents {
    private static Runnable tickListener = () -> { };

    private LoaderEvents() {
    }

    static void onTick(Runnable listener) {
        tickListener = listener;
    }

    /** Called by a mixin at the end of every client tick. */
    public static void ticked() {
        tickListener.run();
    }

    /** Returns false because nothing reports it here. */
    static boolean onStop(Runnable listener) {
        return false;
    }

    /**
     * @param allowed whether the game may send a message itself
     * @param sent    learns what it sends
     */
    static void onSend(Predicate<String> allowed, Consumer<String> sent) {
        // A mixin asks GameClient.allowsToSend instead.
    }
}
