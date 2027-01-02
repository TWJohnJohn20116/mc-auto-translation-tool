package org.universaltranslator.core;

/**
 * Turns the counters of the running translation into the one thing the HUD says about it.
 *
 * <p>The counters change many times per second and most translations settle within a few frames, so
 * showing them as they are would only flicker. Work is announced once it takes a moment, the result
 * stays on screen long enough to be read, and a problem stays until something was translated again.
 *
 * <p>Render thread only. The time is passed in, so every rule here can be tested without waiting.
 */
public final class HudStatus {
    public enum State {
        /** Translation is on and has nothing to do. */
        IDLE,
        WORKING,
        DONE,
        /** The offline engine is being downloaded or started. */
        WAITING,
        FAILED,
        OFF
    }

    /** What to show; the same object for as long as nothing about it changed. */
    public static final class View {
        private final State state;
        private final String key;
        private final Object argument;
        private final boolean fixable;

        private View(State state, String key, Object argument, boolean fixable) {
            this.state = state;
            this.key = key;
            this.argument = argument;
            this.fixable = fixable;
        }

        public State state() {
            return state;
        }

        /**
         * The phrase for this state, empty while there is nothing to say.
         *
         * @param settingsKey name of the key that opens the settings, or empty when it has none
         * @param toggleKey   name of the key that switches translation, or empty when it has none
         */
        public String text(UiTranslator translator, String settingsKey, String toggleKey) {
            if (key.isEmpty()) {
                return "";
            }
            if (state == State.OFF) {
                return toggleKey.isEmpty() ? translator.translate(PREFIX + key)
                        : translator.translate(PREFIX + "off_key", toggleKey);
            }
            String text = argument == null ? translator.translate(PREFIX + key)
                    : translator.translate(PREFIX + key, argument);
            return fixable && !settingsKey.isEmpty()
                    ? translator.translate(PREFIX + "fix_key", text, settingsKey) : text;
        }

        private boolean same(State otherState, String otherKey, Object otherArgument) {
            return state == otherState && key.equals(otherKey)
                    && (argument == null ? otherArgument == null : argument.equals(otherArgument));
        }
    }

    /** Language keys of the phrases, followed by the name of the state. */
    public static final String PREFIX = "hud.universal_translator.";
    /** How long work has to last before it is announced. */
    static final long ANNOUNCE_MILLIS = 400L;
    /** A pause shorter than this belongs to the same piece of work. */
    static final long PAUSE_MILLIS = 600L;
    static final long DONE_MILLIS = 2_000L;
    /** A problem is readable for at least this long, even when the next text succeeds at once. */
    static final long FAILED_MILLIS = 3_000L;
    /** One text that could not be translated says little about the service, so that passes by itself. */
    static final long FAILED_TEXT_MILLIS = 6_000L;
    /** Being switched off is news for this long. */
    static final long OFF_MILLIS = 4_000L;
    private static final long NONE = Long.MIN_VALUE;
    private static final String OFFLINE_FAILED = "离线翻译失败：";
    private static final String IN_PROGRESS = "正在";

    private Object session;
    private long seenTranslated;
    private long seenFailed;
    private String failure;
    private long failedAt;
    private boolean recovered;
    private long busySince = NONE;
    private long quietSince = NONE;
    private long translatedBefore;
    private boolean announced;
    private int remaining;
    private long doneCount;
    private long doneUntil = NONE;
    private long offSince = NONE;
    private long updatedAt;
    private View view = new View(State.IDLE, "", null, false);

    /**
     * @param now           milliseconds of a clock that only runs forward
     * @param session       any object that is replaced when the settings are applied again, which is
     *                      when problems of the previous settings are no longer worth showing
     * @param engineStatus  status of the provider itself, empty for one that has none
     * @param inFlight      see {@link TranslationActivity#inFlight()}
     * @param translated    see {@link TranslationActivity#translated()}
     * @param failed        see {@link TranslationActivity#failed()}
     * @param failureReason see {@link TranslationActivity#lastFailureReason()}
     */
    public View update(long now, Object session, boolean enabled, String engineStatus, int inFlight,
            long translated, long failed, String failureReason) {
        if (session != this.session) {
            this.session = session;
            seenTranslated = translated;
            seenFailed = failed;
            failure = null;
            busySince = NONE;
            quietSince = NONE;
            announced = false;
            doneUntil = NONE;
        }
        updatedAt = now;
        offSince = enabled ? NONE : offSince == NONE ? now : offSince;
        followFailures(now, translated, failed, failureReason);
        followWork(now, inFlight, translated);
        seenTranslated = translated;

        String engine = engineStatus == null ? "" : engineStatus.trim();
        if (!enabled) {
            return show(State.OFF, "off", null, false);
        }
        if (engine.startsWith(OFFLINE_FAILED)) {
            return show(State.FAILED, "failed.offline", null, true);
        }
        // Also covers the engine's own retries, which begin with what went wrong.
        if (engine.contains(IN_PROGRESS)) {
            return waiting(engine);
        }
        if (failure != null) {
            boolean fixable = TranslationStats.REASON_AUTH.equals(failure)
                    || TranslationStats.REASON_CLIENT.equals(failure);
            return show(State.FAILED, "failed." + failure.replace('-', '_'), null, fixable);
        }
        if (announced) {
            return show(State.WORKING, "working", Integer.valueOf(remaining), false);
        }
        if (doneUntil != NONE && now < doneUntil) {
            return show(State.DONE, "done", Long.valueOf(doneCount), false);
        }
        return show(State.IDLE, "", null, false);
    }

    /** Whether the last update has something to report; that translation is off only counts at first. */
    public boolean hasNews() {
        State state = view.state();
        return state != State.IDLE && (state != State.OFF || updatedAt - offSince < OFF_MILLIS);
    }

    private void followFailures(long now, long translated, long failed, String reason) {
        if (failed != seenFailed) {
            seenFailed = failed;
            failure = reason == null || reason.isEmpty() ? TranslationStats.REASON_OTHER : reason;
            failedAt = now;
            recovered = false;
        } else if (translated != seenTranslated) {
            recovered = true;
        }
        if (failure == null) {
            return;
        }
        boolean oneText = TranslationStats.REASON_INVALID_OUTPUT.equals(failure);
        if (recovered && now - failedAt >= FAILED_MILLIS || oneText && now - failedAt >= FAILED_TEXT_MILLIS) {
            failure = null;
        }
    }

    private void followWork(long now, int inFlight, long translated) {
        if (inFlight > 0) {
            if (busySince == NONE) {
                busySince = now;
                translatedBefore = seenTranslated;
            }
            quietSince = NONE;
            remaining = inFlight;
            announced |= now - busySince >= ANNOUNCE_MILLIS;
        } else if (busySince != NONE) {
            if (quietSince == NONE) {
                quietSince = now;
            }
            if (now - quietSince >= PAUSE_MILLIS) {
                if (announced && translated > translatedBefore) {
                    doneCount = translated - translatedBefore;
                    doneUntil = now + DONE_MILLIS;
                }
                busySince = NONE;
                quietSince = NONE;
                announced = false;
            }
        }
    }

    private View waiting(String engine) {
        boolean model = engine.contains("下载离线模型");
        if (!model && !engine.contains("下载离线引擎")) {
            return show(State.WAITING, "starting", null, false);
        }
        String percent = percent(engine);
        String key = model ? "model" : "engine";
        return percent == null ? show(State.WAITING, key, null, false)
                : show(State.WAITING, key + "_percent", percent, false);
    }

    /** The {@code 43%} of {@code 正在下载离线模型：43%（210/491 MB）}, or null before the first progress. */
    private static String percent(String engine) {
        int end = engine.indexOf('%');
        int start = end;
        while (start > 0 && Character.isDigit(engine.charAt(start - 1))) {
            start--;
        }
        return start == end ? null : engine.substring(start, end + 1);
    }

    private View show(State state, String key, Object argument, boolean fixable) {
        if (!view.same(state, key, argument)) {
            view = new View(state, key, argument, fixable);
        }
        return view;
    }
}
