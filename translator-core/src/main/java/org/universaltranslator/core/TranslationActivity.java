package org.universaltranslator.core;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Process-wide count of translations currently in flight, so the HUD indicator can show whether
 * work is happening without every platform runtime having to publish its own status.
 *
 * <p>{@link TranslationCoordinator} is the single choke point every platform goes through, so it
 * marks this; the HUD mixins only read it. That is why this is a static counter rather than a
 * field on {@link HomeQuickSettingsState}: the snapshot is rebuilt from config whenever settings
 * change, while this changes per translation.
 *
 * <p>Deliberately leak-tolerant: {@link #end()} never drives the count below zero. A missed end
 * would otherwise pin the indicator to "translating" forever, and a double end would do the same
 * by going negative.
 */
public final class TranslationActivity {
    private static final AtomicInteger IN_FLIGHT = new AtomicInteger();
    private static final AtomicLong TRANSLATED = new AtomicLong();
    private static final AtomicLong FAILED = new AtomicLong();
    private static volatile String lastFailureReason = "";

    private TranslationActivity() {
    }

    /** Call once when a translation is handed to a provider. */
    public static void begin() {
        IN_FLIGHT.incrementAndGet();
    }

    /** Call once when that translation settles, successfully or not. Safe to call unbalanced. */
    public static void end() {
        IN_FLIGHT.updateAndGet(current -> current > 0 ? current - 1 : 0);
    }

    /** Call once for a text that came back translated. */
    static void recordTranslated() {
        TRANSLATED.incrementAndGet();
    }

    /** Call once for a text the provider could not translate. */
    static void recordFailed(String reason) {
        // Before the count, so whoever sees the new count also sees its reason.
        lastFailureReason = reason;
        FAILED.incrementAndGet();
    }

    /** Texts translated since the game started; only the difference between two readings matters. */
    public static long translated() {
        return TRANSLATED.get();
    }

    /** Texts that failed since the game started. A text refused by a full queue is not among them. */
    public static long failed() {
        return FAILED.get();
    }

    /** One of the {@code REASON_*} keys of {@link TranslationStats}, empty before the first failure. */
    public static String lastFailureReason() {
        return lastFailureReason;
    }

    public static boolean isTranslating() {
        return IN_FLIGHT.get() > 0;
    }

    /** Texts being translated right now: a chat message, a line of an interface or a whole tooltip each. */
    public static int inFlight() {
        return IN_FLIGHT.get();
    }
}
