package org.universaltranslator.core.provider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The services a player adds: a name of their own, one of three protocols and where to reach it.
 *
 * <p>Each has a number and stores its values as {@code custom-service-<number>-<value>}; the part
 * before the value is what {@code provider} is set to. A service exists for as long as one of its
 * values is not empty, so emptying all of them deletes it.
 */
public final class CustomService {
    /** How a service is talked to; the names are what the configuration file holds. */
    public enum Protocol {
        OPENAI("openai", "openai-compatible"),
        ANTHROPIC("anthropic", "claude"),
        GEMINI("gemini", "gemini");

        private final String configName;
        private final String provider;

        Protocol(String configName, String provider) {
            this.configName = configName;
            this.provider = provider;
        }

        public String configName() { return configName; }

        /** The built-in provider that speaks this protocol. */
        public String provider() { return provider; }

        /** OpenAI, which most relays offer, for anything unknown. */
        public static Protocol fromConfig(String value) {
            for (Protocol protocol : values()) {
                if (value != null && protocol.configName.equalsIgnoreCase(value.trim())) {
                    return protocol;
                }
            }
            return OPENAI;
        }
    }

    public static final String NAME = "name";
    public static final String PROTOCOL = "protocol";
    public static final String ENDPOINT = "endpoint";
    public static final String KEY = "api-key";
    public static final String MODEL = "model";
    /** Everything stored for one service. */
    public static final List<String> VALUES = Collections.unmodifiableList(
            Arrays.asList(NAME, PROTOCOL, ENDPOINT, KEY, MODEL));

    /** How many the settings screen lets a player add. */
    public static final int LIMIT = 20;
    public static final int NAME_MAX_CHARS = 32;

    private static final String PREFIX = "custom-service-";
    private static final Pattern ID = Pattern.compile(PREFIX + "([1-9][0-9]{0,2})");
    private static final Pattern STORED = Pattern.compile(
            "(" + PREFIX + "[1-9][0-9]{0,2})-(?:name|protocol|endpoint|api-key|model)");

    private CustomService() {
    }

    /** Whether {@code provider} is the id of an added service, existing or not. */
    public static boolean isId(String provider) {
        return provider != null && ID.matcher(provider.trim().toLowerCase(Locale.ROOT)).matches();
    }

    /** The number of {@code id}, or 0 when it is not the id of an added service. */
    public static int number(String id) {
        Matcher matcher = ID.matcher(id == null ? "" : id.trim().toLowerCase(Locale.ROOT));
        return matcher.matches() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    public static String id(int number) {
        return PREFIX + number;
    }

    /** Configuration key of one of the {@link #VALUES}. */
    public static String key(String id, String value) {
        return id.trim().toLowerCase(Locale.ROOT) + '-' + value;
    }

    public static boolean isKey(String key) {
        return key != null && STORED.matcher(key).matches();
    }

    /** The services that {@code keys} belong to, in the order of their numbers. */
    public static List<String> ids(Iterable<String> keys) {
        Set<Integer> numbers = new TreeSet<Integer>();
        for (String key : keys) {
            Matcher matcher = STORED.matcher(key);
            if (matcher.matches()) {
                numbers.add(Integer.valueOf(number(matcher.group(1))));
            }
        }
        List<String> ids = new ArrayList<String>();
        for (Integer number : numbers) {
            ids.add(id(number.intValue()));
        }
        return ids;
    }

    /** The id of a service to be added beside {@code taken}. */
    public static String free(List<String> taken) {
        int number = 1;
        while (taken.contains(id(number))) {
            number++;
        }
        return id(number);
    }
}
