package org.universaltranslator.core.provider;

import org.universaltranslator.core.TargetLanguage;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationRequest;

import java.util.Locale;

/** Tries a service with one real, tiny translation, which is the only test that proves it works. */
public final class ServiceCheck {
    private ServiceCheck() {
    }

    /**
     * Translates a greeting and closes the provider.
     *
     * @return the greeting and its translation, for the player to judge
     */
    public static String translateSample(TranslationProvider provider, String targetLanguage) throws Exception {
        try {
            // Some services reject a text that is already in the target language.
            String sample = targetLanguage != null && targetLanguage.toLowerCase(Locale.ROOT).startsWith("en")
                    ? "\u4F60\u597D" : "Hello";
            return sample + " \u2192 " + provider.translate(new TranslationRequest(
                    sample, TargetLanguage.AUTO, targetLanguage, TextKind.OTHER)).trim();
        } finally {
            if (provider instanceof AutoCloseable) {
                ((AutoCloseable) provider).close();
            }
        }
    }
}
