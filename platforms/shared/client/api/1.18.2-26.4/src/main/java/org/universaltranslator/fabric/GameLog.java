package org.universaltranslator.fabric;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes to the log of the game. */
final class GameLog {
    private static final Logger LOGGER = LoggerFactory.getLogger("universal_translator");

    private GameLog() {
    }

    static void info(String message) {
        LOGGER.info(message);
    }

    static void error(String message, Throwable failure) {
        LOGGER.error(message, failure);
    }
}
