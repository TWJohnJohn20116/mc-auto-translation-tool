package org.universaltranslator.fabric;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Runs something on the thread of the game, which takes no such tasks up to Minecraft 1.7.10. */
public final class GameThread {
    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();

    private GameThread() {
    }

    static void run(Runnable task) {
        TASKS.add(task);
    }

    /** Called by a mixin at the beginning of every client tick. What a task adds waits for the next one. */
    public static void runWaiting() {
        for (int left = TASKS.size(); left > 0; left--) {
            TASKS.poll().run();
        }
    }
}
