package org.universaltranslator.core;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/**
 * The credentials this process has seen, so that anything written for someone else to read can drop
 * them by value.
 *
 * <p>The pattern rules in {@link DiagnosticsLogExporter} recognise a credential by the name in front
 * of it or by its shape. A relay that echoes a short key back in a plain sentence matches neither.
 */
public final class SecretValues {
    /** Shorter values would blank out ordinary words and numbers. */
    private static final int MINIMUM_CHARS = 8;
    private static final int MAXIMUM_VALUES = 256;

    private static final Set<String> SEEN = new LinkedHashSet<String>();
    /** Longest first, so a value contained in another one cannot leave the rest of it behind. */
    private static volatile String[] ordered = new String[0];

    private SecretValues() {
    }

    /** Remembers every credential setting of {@code properties}. */
    public static void remember(Properties properties) {
        for (String key : properties.stringPropertyNames()) {
            if (ConfigSecrets.isSecretKey(key)) {
                remember(properties.getProperty(key, ""));
            }
        }
    }

    public static void remember(String value) {
        if (value == null || ConfigSecrets.isEncrypted(value)) {
            return;
        }
        String trimmed = value.trim();
        add(trimmed);
        // "Bearer <token>" in a custom header: a server usually echoes the token alone.
        int space = trimmed.lastIndexOf(' ');
        if (space >= 0) {
            add(trimmed.substring(space + 1));
        }
    }

    /** {@code text} with every remembered credential replaced by {@code placeholder}. */
    public static String hide(String text, String placeholder) {
        if (text == null) {
            return null;
        }
        String clean = text;
        for (String secret : ordered) {
            if (clean.contains(secret)) {
                clean = clean.replace(secret, placeholder);
            }
        }
        return clean;
    }

    private static synchronized void add(String value) {
        if (value.length() < MINIMUM_CHARS || !SEEN.add(value)) {
            return;
        }
        if (SEEN.size() > MAXIMUM_VALUES) {
            SEEN.remove(SEEN.iterator().next());
        }
        String[] next = SEEN.toArray(new String[0]);
        Arrays.sort(next, new Comparator<String>() {
            @Override
            public int compare(String first, String second) {
                return second.length() - first.length();
            }
        });
        ordered = next;
    }
}
