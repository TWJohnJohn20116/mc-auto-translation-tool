package org.universaltranslator.fabric;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Writes to the log of the game, which logs with SLF4J only from Minecraft 1.18.2 on. */
final class GameLog {
    private static final Logger LOGGER = LogManager.getLogger("universal_translator");

    private GameLog() {
    }

    static void info(String message) {
        LOGGER.info(message);
    }

    static void error(String message, Throwable failure) {
        LOGGER.error(message, failure);
    }
}
