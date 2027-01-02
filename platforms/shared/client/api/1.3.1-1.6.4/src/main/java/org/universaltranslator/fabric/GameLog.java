package org.universaltranslator.fabric;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Writes to the log of the game, which logs with the one of Java up to Minecraft 1.6.4. */
final class GameLog {
    private static final Logger LOGGER = Logger.getLogger("universal_translator");

    private GameLog() {
    }

    static void info(String message) {
        LOGGER.info(message);
    }

    static void error(String message, Throwable failure) {
        LOGGER.log(Level.SEVERE, message, failure);
    }
}
