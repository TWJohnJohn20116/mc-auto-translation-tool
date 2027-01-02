package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;

/** Runs something on the thread of the game. */
final class GameThread {
    private GameThread() {
    }

    static void run(Runnable task) {
        Minecraft.getInstance().execute(task);
    }
}
