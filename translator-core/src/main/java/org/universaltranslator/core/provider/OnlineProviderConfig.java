package org.universaltranslator.core.provider;

import org.universaltranslator.core.SecretValues;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.TranslationPrompt;
import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationProviderCatalog;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.net.HttpJsonClient;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** Immutable, whitelisted online-provider settings shared by every loader/version. */
public final class OnlineProviderConfig {
    private static final String CUSTOM_HEADER_PREFIX = "custom-api-header.";
    /**
     * Range of {@code api-read-timeout-ms}, which also decides how long a stream may deliver nothing:
     * a user who raises it for a slow endpoint must not keep losing the stream at a fixed 180 s.
     */
    private static final int DEFAULT_READ_TIMEOUT_MILLIS = 120000;
    private static final int MINIMUM_READ_TIMEOUT_MILLIS = 1000;
    private static final int MAXIMUM_READ_TIMEOUT_MILLIS = 300000;
    /**
     * Range of {@code api-connect-timeout-ms}.
     *
     * <p>Named so the diagnostics line reports the same range {@code create()} enforces: two literal
     * copies of 250/60000 would let the report and the clamp drift apart.
     */
    private static final int DEFAULT_CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int MINIMUM_CONNECT_TIMEOUT_MILLIS = 250;
    private static final int MAXIMUM_CONNECT_TIMEOUT_MILLIS = 60000;
    /**
     * The quality key, as a constant the platform configuration classes reuse.
     *
     * <p>They have to claim exactly the key they write when they save (see
     * {@link #preservePromptSettings(Path, Properties, Set)}); a literal per config class would drift
     * from this list silently, and a wrong claim either loses the change or drops the protection.
     */
    public static final String QUALITY_KEY = "translation-quality";
    /** The custom system prompt key; see {@link #QUALITY_KEY}. */
    public static final String CUSTOM_PROMPT_KEY = "custom-system-prompt";
    /** The opt-in request trace switch; see {@link #QUALITY_KEY}. */
    public static final String DEBUG_LOG_KEY = "debug-log";
    /**
     * Keys edited by the in-game advanced panel rather than by a settings screen.
     *
     * <p>They are re-read from disk before every save (see {@link #preservePromptSettings}) so that
     * pressing Save on a settings screen that was opened before the panel ran cannot write a stale
     * snapshot back over them. The one exception is a save that is writing one of them on purpose;
     * that caller has to claim the key through
     * {@link #preservePromptSettings(Path, Properties, Set)}, otherwise the re-read would undo its
     * own change.
     */
    private static final String[] PROMPT_KEYS = {
            QUALITY_KEY, CUSTOM_PROMPT_KEY, DEBUG_LOG_KEY};
    /**
     * {@link #PROMPT_KEYS} as a lookup set.
     *
     * <p>A caller that is writing these keys on purpose has to say so (see the three-argument
     * {@link #preservePromptSettings}), and it compares against this set; exposing the array itself
     * would let a caller mutate the whitelist for everyone.
     */
    private static final Set<String> PROMPT_KEYS_SET = Collections.unmodifiableSet(
            new LinkedHashSet<String>(Arrays.asList(PROMPT_KEYS)));
    private static final String[] KEYS = {
            "libretranslate-endpoint", "api-key",
            "tencent-secret-id", "tencent-secret-key", "tencent-model",
            "llm-api-endpoint", "llm-api-key", "llm-api-model",
            QUALITY_KEY, CUSTOM_PROMPT_KEY, DEBUG_LOG_KEY,
            "api-connect-timeout-ms", "api-read-timeout-ms", "api-max-attempts",
            "api-min-request-interval-ms",
            "translation-workers", "batch-size", "batch-window-ms",
            "baidu-endpoint", "baidu-app-id", "baidu-secret",
            "tencent-tmt-endpoint", "tencent-tmt-secret-id", "tencent-tmt-secret-key",
            "aliyun-mt-endpoint", "aliyun-access-key-id", "aliyun-access-key-secret",
            "youdao-endpoint", "youdao-app-key", "youdao-secret", "youdao-vocab-id",
            "volcengine-mt-endpoint", "volcengine-access-key", "volcengine-secret-key",
            "volcengine-region",
            "iflytek-endpoint", "iflytek-app-id", "iflytek-api-key", "iflytek-api-secret",
            "huawei-endpoint", "huawei-project-id", "huawei-auth-token",
            "deepseek-endpoint", "deepseek-api-key", "deepseek-model",
            "dashscope-endpoint", "dashscope-api-key", "dashscope-model",
            "volcengine-ark-endpoint", "volcengine-ark-api-key", "volcengine-ark-model",
            "zhipu-endpoint", "zhipu-api-key", "zhipu-model",
            "azure-openai-endpoint", "azure-openai-api-key", "azure-openai-model",
            "azure-openai-api-version",
            "deepl-endpoint", "deepl-api-key", "deepl-model",
            "gemini-endpoint", "gemini-api-key", "gemini-model",
            "claude-endpoint", "claude-api-key", "claude-model",
            "custom-api-endpoint", "custom-api-method", "custom-api-content-type",
            "custom-api-key", "custom-api-auth-header", "custom-api-auth-prefix",
            "custom-api-request-template", "custom-api-response-path"
    };

    private final Properties values;

    /** Three fields shared by OpenAI-compatible provider configuration screens. */
    public static final class LlmEditorSettings {
        private final String endpoint;
        private final String apiKey;
        private final String model;

        private LlmEditorSettings(String endpoint, String apiKey, String model) {
            this.endpoint = endpoint;
            this.apiKey = apiKey;
            this.model = model;
        }

        public String endpoint() {
            return endpoint;
        }

        public String apiKey() {
            return apiKey;
        }

        public String model() {
            return model;
        }
    }

    private OnlineProviderConfig(Properties values) {
        this.values = values;
    }

    public static OnlineProviderConfig from(Properties source) {
        Properties copy = new Properties();
        applyDefaults(copy);
        if (source != null) {
            for (String key : KEYS) {
                if (source.containsKey(key)) {
                    copy.setProperty(key, source.getProperty(key, ""));
                }
            }
            for (String key : source.stringPropertyNames()) {
                String value = source.getProperty(key, "");
                // An emptied value of an added service is dropped, which is how such a service goes away.
                if (key.startsWith(CUSTOM_HEADER_PREFIX)
                        || CustomService.isKey(key) && !value.trim().isEmpty()) {
                    copy.setProperty(key, value);
                }
            }
        }
        // Every service is configured through here, so this is where logs learn what to hide.
        SecretValues.remember(copy);
        return new OnlineProviderConfig(copy);
    }

    public static void applyDefaults(Properties properties) {
        putDefault(properties, "libretranslate-endpoint", "http://127.0.0.1:5000/translate");
        putDefault(properties, "api-key", "");
        putDefault(properties, "tencent-secret-id", "");
        putDefault(properties, "tencent-secret-key", "");
        putDefault(properties, "tencent-model", "hunyuan-translation-lite");
        putDefault(properties, "llm-api-endpoint", "http://127.0.0.1:8080/v1/chat/completions");
        putDefault(properties, "llm-api-key", "");
        putDefault(properties, "llm-api-model", "local-model");
        putDefault(properties, QUALITY_KEY, TranslationQuality.DEFAULT.configName());
        putDefault(properties, CUSTOM_PROMPT_KEY, "");
        // Off by default: the trace records text previews, so it is only written when asked for.
        putDefault(properties, DEBUG_LOG_KEY, "false");
        putDefault(properties, "api-connect-timeout-ms", "5000");
        putDefault(properties, "api-read-timeout-ms",
                Integer.toString(DEFAULT_READ_TIMEOUT_MILLIS));
        putDefault(properties, "api-max-attempts", "3");
        putDefault(properties, "api-min-request-interval-ms", "60");
        // Throughput settings. They are clamped rather than rejected, so a hand-edited typo falls
        // back to these defaults instead of breaking translation.
        putDefault(properties, "translation-workers",
                Integer.toString(TranslationTuning.DEFAULT_WORKERS));
        putDefault(properties, "batch-size", Integer.toString(TranslationTuning.DEFAULT_BATCH_SIZE));
        putDefault(properties, "batch-window-ms",
                Integer.toString(TranslationTuning.DEFAULT_BATCH_WINDOW_MILLIS));

        putDefault(properties, "baidu-endpoint", "https://fanyi-api.baidu.com/api/trans/vip/translate");
        putDefault(properties, "baidu-app-id", "");
        putDefault(properties, "baidu-secret", "");
        putDefault(properties, "tencent-tmt-endpoint", "https://tmt.tencentcloudapi.com/");
        putDefault(properties, "tencent-tmt-secret-id", "");
        putDefault(properties, "tencent-tmt-secret-key", "");
        putDefault(properties, "aliyun-mt-endpoint",
                "https://mt.cn-hangzhou.aliyuncs.com/api/translate/web/general");
        putDefault(properties, "aliyun-access-key-id", "");
        putDefault(properties, "aliyun-access-key-secret", "");
        putDefault(properties, "youdao-endpoint", "https://openapi.youdao.com/api");
        putDefault(properties, "youdao-app-key", "");
        putDefault(properties, "youdao-secret", "");
        putDefault(properties, "youdao-vocab-id", "");
        putDefault(properties, "volcengine-mt-endpoint", "https://translate.volcengineapi.com/");
        putDefault(properties, "volcengine-access-key", "");
        putDefault(properties, "volcengine-secret-key", "");
        putDefault(properties, "volcengine-region", "cn-north-1");
        putDefault(properties, "iflytek-endpoint", "https://ntrans.xfyun.cn/v2/ots");
        putDefault(properties, "iflytek-app-id", "");
        putDefault(properties, "iflytek-api-key", "");
        putDefault(properties, "iflytek-api-secret", "");
        putDefault(properties, "huawei-endpoint", "https://nlp-ext.cn-north-4.myhuaweicloud.com");
        putDefault(properties, "huawei-project-id", "");
        putDefault(properties, "huawei-auth-token", "");

        putDefault(properties, "deepseek-endpoint", "https://api.deepseek.com/chat/completions");
        putDefault(properties, "deepseek-api-key", "");
        putDefault(properties, "deepseek-model", "deepseek-v4-flash");
        putDefault(properties, "dashscope-endpoint",
                "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions");
        putDefault(properties, "dashscope-api-key", "");
        putDefault(properties, "dashscope-model", "qwen-plus");
        putDefault(properties, "volcengine-ark-endpoint",
                "https://ark.cn-beijing.volces.com/api/v3/chat/completions");
        putDefault(properties, "volcengine-ark-api-key", "");
        putDefault(properties, "volcengine-ark-model", "");
        putDefault(properties, "zhipu-endpoint",
                "https://open.bigmodel.cn/api/paas/v4/chat/completions");
        putDefault(properties, "zhipu-api-key", "");
        putDefault(properties, "zhipu-model", "glm-5.2");

        putDefault(properties, "azure-openai-endpoint", AzureOpenAiTranslationProvider.DEFAULT_ENDPOINT);
        putDefault(properties, "azure-openai-api-key", "");
        // The deployment name is the user's own, so there is no useful default to ship.
        putDefault(properties, "azure-openai-model", "");
        putDefault(properties, "azure-openai-api-version",
                AzureOpenAiTranslationProvider.DEFAULT_API_VERSION);
        putDefault(properties, "deepl-endpoint", DeepLTranslationProvider.DEFAULT_ENDPOINT);
        putDefault(properties, "deepl-api-key", "");
        // This field is DeepL's model_type, not a model name. The mod is latency sensitive, and the
        // settings screen's connection test needs a non-empty value, so the latency variant ships as
        // the default; "quality_optimized" or an empty value are both accepted.
        putDefault(properties, "deepl-model", "latency_optimized");
        putDefault(properties, "gemini-endpoint", GeminiTranslationProvider.DEFAULT_ENDPOINT);
        putDefault(properties, "gemini-api-key", "");
        putDefault(properties, "gemini-model", "gemini-2.5-flash");
        putDefault(properties, "claude-endpoint", ClaudeTranslationProvider.DEFAULT_ENDPOINT);
        putDefault(properties, "claude-api-key", "");
        putDefault(properties, "claude-model", "claude-sonnet-4-5");

        putDefault(properties, "custom-api-endpoint", "http://127.0.0.1:5000/translate");
        putDefault(properties, "custom-api-method", "POST");
        putDefault(properties, "custom-api-content-type", "application/json; charset=utf-8");
        putDefault(properties, "custom-api-key", "");
        putDefault(properties, "custom-api-auth-header", "Authorization");
        putDefault(properties, "custom-api-auth-prefix", "Bearer ");
        putDefault(properties, "custom-api-request-template",
                "{\"text\":${textJson},\"source\":${sourceJson},\"target\":${targetJson}}");
        putDefault(properties, "custom-api-response-path", "translatedText");
    }

    public void writeTo(Properties target) {
        for (String key : KEYS) {
            target.setProperty(key, values.getProperty(key, ""));
        }
        for (String key : values.stringPropertyNames()) {
            if (key.startsWith(CUSTOM_HEADER_PREFIX) || CustomService.isKey(key)) {
                target.setProperty(key, values.getProperty(key, ""));
            }
        }
    }

    /**
     * The value of every {@link ServiceField} and of every {@link CustomService}, exactly as stored,
     * by configuration key.
     */
    public Map<String, String> serviceValues() {
        Map<String, String> fields = new LinkedHashMap<String, String>();
        for (String key : ServiceField.keys()) {
            fields.put(key, rawValue(key));
        }
        for (String key : values.stringPropertyNames()) {
            if (CustomService.isKey(key)) {
                fields.put(key, rawValue(key));
            }
        }
        return fields;
    }

    /** Returns the independently stored editor values for the selected LLM provider. */
    public LlmEditorSettings llmEditorSettings(String provider) {
        String[] keys = llmEditorKeys(provider);
        return new LlmEditorSettings(value(keys[0]), value(keys[1]), value(keys[2]));
    }

    /**
     * The {@code api-version} the translation path would use for the selected provider.
     *
     * <p>Only Azure OpenAI addresses its resource with a version query, and the value lives in a key
     * its settings screens never show: {@link #create} builds the provider from
     * {@code azure-openai-api-version}, so a connection test that could only reach the pinned default
     * disagreed with the translation it was checking. Every other provider answers {@code null},
     * which means "there is no version to pass".
     */
    public String llmEditorApiVersion(String provider) {
        String selected = provider == null ? "" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        return "azure-openai".equals(selected) ? value("azure-openai-api-version") : null;
    }

    /** Selected translation quality mode; an unknown value falls back to the historical prompt. */
    public TranslationQuality translationQuality() {
        return TranslationQuality.fromConfig(value(QUALITY_KEY));
    }

    /** Custom system prompt, or an empty string to use the built-in prompt of the active mode. */
    public String customSystemPrompt() {
        return value(CUSTOM_PROMPT_KEY);
    }

    /** The prompt configuration every chat-completion provider built from here receives. */
    public TranslationPrompt.Settings promptSettings() {
        return new TranslationPrompt.Settings(translationQuality(), customSystemPrompt());
    }

    /**
     * Concurrent translation threads; 1 means fully serial.
     *
     * <p>Out-of-range values are pulled into range and an unparseable one falls back to
     * {@link TranslationTuning#DEFAULT_WORKERS}, so a hand-edited configuration can never stop
     * translation from working. The offline llama.cpp provider ignores this entirely and always
     * runs one worker, because its local server is single-threaded.
     */
    public int translationWorkers() {
        return TranslationTuning.clamp(value("translation-workers"),
                TranslationTuning.DEFAULT_WORKERS,
                TranslationTuning.MINIMUM_WORKERS, TranslationTuning.MAXIMUM_WORKERS);
    }

    /**
     * Largest number of texts one request may carry.
     *
     * <p>1 disables batching: the provider translates every text with a request of its own. The
     * offline llama.cpp provider ignores this and always uses 1.
     */
    public int batchSize() {
        return TranslationTuning.clamp(value("batch-size"),
                TranslationTuning.DEFAULT_BATCH_SIZE,
                TranslationTuning.MINIMUM_BATCH_SIZE, TranslationTuning.MAXIMUM_BATCH_SIZE);
    }

    /** How long a request waits for siblings to batch with, in milliseconds; 0 does not wait. */
    public int batchWindowMillis() {
        return TranslationTuning.clamp(value("batch-window-ms"),
                TranslationTuning.DEFAULT_BATCH_WINDOW_MILLIS,
                TranslationTuning.MINIMUM_BATCH_WINDOW_MILLIS,
                TranslationTuning.MAXIMUM_BATCH_WINDOW_MILLIS);
    }

    /**
     * The throughput settings every provider built from here receives.
     *
     * <p>The worker count is carried for the round trip only; no provider reads
     * {@link TranslationTuning#workers()}, because concurrency is decided by the platform's thread
     * pool. Batching is what a provider takes from here, through
     * {@link TranslationTuning#batching()}, {@link TranslationTuning#batchSize()} and
     * {@link TranslationTuning#batchWindowMillis()}, plus the request interval the batch layer has
     * to pace its own retries and per-line repairs with — those requests are sent from inside one
     * translation call, so the gate {@link ResilientTranslationProvider} owns never sees them.
     */
    public TranslationTuning tuning() {
        return new TranslationTuning(translationWorkers(), batchSize(), batchWindowMillis(),
                integer("api-min-request-interval-ms",
                        TranslationTuning.DEFAULT_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MINIMUM_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MAXIMUM_REQUEST_INTERVAL_MILLIS));
    }

    /**
     * Writes the two throughput settings the settings screens expose, leaving every other key
     * untouched.
     *
     * <p>Like {@link #applyPromptSettings} the values go straight into the properties, so the
     * platform configuration classes do not have to know about them. {@code batch-window-ms} has no
     * in-game control and is deliberately left alone here.
     */
    public static void applyTranslationTuning(Properties target, int workers, int batchSize) {
        if (target == null) {
            throw new IllegalArgumentException("Target properties are required");
        }
        target.setProperty("translation-workers",
                Integer.toString(TranslationTuning.clamp(workers,
                        TranslationTuning.MINIMUM_WORKERS, TranslationTuning.MAXIMUM_WORKERS)));
        target.setProperty("batch-size",
                Integer.toString(TranslationTuning.clamp(batchSize,
                        TranslationTuning.MINIMUM_BATCH_SIZE, TranslationTuning.MAXIMUM_BATCH_SIZE)));
    }

    /**
     * The effective throughput settings, with a note for every value that had to be clamped.
     *
     * <p>Read back from the configuration file so the diagnostics bundle can show what the mod is
     * really running with. The file itself still holds whatever the user typed, and an unusable
     * value is silently replaced rather than reported at load time, so without these lines a
     * surprising worker count or a batch that never forms would be impossible to explain.
     *
     * <p>The retry, interval and timeout keys are reported for the same reason and with more force:
     * none of them has an in-game control, so the file is the only place they can be typed, and a typo
     * in one of them was invisible everywhere — the effective value silently became the default and the
     * only symptom was "the setting does nothing".
     *
     * @param configFile configuration file to read; {@code null} reports the defaults
     */
    public static List<String> effectiveSettingsLines(Path configFile) {
        Properties stored = new Properties();
        if (configFile != null) {
            try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
                stored.load(reader);
            } catch (IOException unreadable) {
                return Collections.singletonList(
                        "Translation settings: configuration file could not be read");
            } catch (RuntimeException malformed) {
                return Collections.singletonList(
                        "Translation settings: configuration file could not be parsed");
            }
        }
        OnlineProviderConfig config = from(stored);
        List<String> lines = new ArrayList<String>(7);
        // The label used to read "Translation workers", which presented a platform setting as if it
        // were the provider's concurrency. Nothing inside a provider reads it — the platform runtime
        // decides how many threads call in — so the line now says where the value is actually used.
        lines.add(settingLine("Translation workers (platform thread pool; providers ignore it)",
                "translation-workers",
                stored.getProperty("translation-workers"),
                config.translationWorkers(), TranslationTuning.DEFAULT_WORKERS,
                TranslationTuning.MINIMUM_WORKERS, TranslationTuning.MAXIMUM_WORKERS));
        lines.add(settingLine("Batch size", "batch-size",
                stored.getProperty("batch-size"),
                config.batchSize(), TranslationTuning.DEFAULT_BATCH_SIZE,
                TranslationTuning.MINIMUM_BATCH_SIZE, TranslationTuning.MAXIMUM_BATCH_SIZE));
        lines.add(settingLine("Batch window (ms)", "batch-window-ms",
                stored.getProperty("batch-window-ms"),
                config.batchWindowMillis(), TranslationTuning.DEFAULT_BATCH_WINDOW_MILLIS,
                TranslationTuning.MINIMUM_BATCH_WINDOW_MILLIS,
                TranslationTuning.MAXIMUM_BATCH_WINDOW_MILLIS));
        lines.add(settingLine("Connect timeout (ms)", "api-connect-timeout-ms",
                stored.getProperty("api-connect-timeout-ms"),
                config.integer("api-connect-timeout-ms", DEFAULT_CONNECT_TIMEOUT_MILLIS,
                        MINIMUM_CONNECT_TIMEOUT_MILLIS, MAXIMUM_CONNECT_TIMEOUT_MILLIS),
                DEFAULT_CONNECT_TIMEOUT_MILLIS, MINIMUM_CONNECT_TIMEOUT_MILLIS,
                MAXIMUM_CONNECT_TIMEOUT_MILLIS));
        lines.add(settingLine("Read timeout (ms)", "api-read-timeout-ms",
                stored.getProperty("api-read-timeout-ms"),
                config.integer("api-read-timeout-ms", DEFAULT_READ_TIMEOUT_MILLIS,
                        MINIMUM_READ_TIMEOUT_MILLIS, MAXIMUM_READ_TIMEOUT_MILLIS),
                DEFAULT_READ_TIMEOUT_MILLIS, MINIMUM_READ_TIMEOUT_MILLIS,
                MAXIMUM_READ_TIMEOUT_MILLIS));
        lines.add(settingLine("Attempts per request", "api-max-attempts",
                stored.getProperty("api-max-attempts"),
                config.integer("api-max-attempts", TranslationTuning.DEFAULT_ATTEMPTS,
                        TranslationTuning.MINIMUM_ATTEMPTS, TranslationTuning.MAXIMUM_ATTEMPTS),
                TranslationTuning.DEFAULT_ATTEMPTS, TranslationTuning.MINIMUM_ATTEMPTS,
                TranslationTuning.MAXIMUM_ATTEMPTS));
        lines.add(settingLine("Minimum request interval (ms)", "api-min-request-interval-ms",
                stored.getProperty("api-min-request-interval-ms"),
                config.integer("api-min-request-interval-ms",
                        TranslationTuning.DEFAULT_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MINIMUM_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MAXIMUM_REQUEST_INTERVAL_MILLIS),
                TranslationTuning.DEFAULT_REQUEST_INTERVAL_MILLIS,
                TranslationTuning.MINIMUM_REQUEST_INTERVAL_MILLIS,
                TranslationTuning.MAXIMUM_REQUEST_INTERVAL_MILLIS));
        return lines;
    }

    /** One diagnostics line: the effective value plus why it is not simply what the file holds. */
    private static String settingLine(
            String label,
            String key,
            String raw,
            int effective,
            int fallback,
            int minimum,
            int maximum
    ) {
        String trimmed = raw == null ? "" : raw.trim();
        StringBuilder line = new StringBuilder(80);
        line.append(label).append(": ").append(effective);
        int parsed;
        try {
            parsed = Integer.parseInt(trimmed);
        } catch (NumberFormatException notANumber) {
            return line.append(" (default ").append(fallback).append("; ").append(key)
                    .append("=\"").append(trimmed).append("\" is not a number)").toString();
        }
        if (parsed != effective) {
            return line.append(" (clamped from ").append(parsed).append("; ").append(key)
                    .append(" must be between ").append(minimum).append(" and ").append(maximum)
                    .append(')').toString();
        }
        return line.append(" (").append(key).append('=').append(parsed).append(')').toString();
    }

    /**
     * Whether the opt-in request trace is written to {@code config/universal-translator-debug.log}.
     *
     * <p>Off by default. The trace records provider, model, host, text kind, length and a bounded
     * text preview, so it is only ever written when a user turns it on; with it off every logging
     * call returns immediately and the translation path is unchanged.
     */
    public boolean debugLog() {
        return Boolean.parseBoolean(value(DEBUG_LOG_KEY));
    }

    /**
     * Writes the debug-mode switch, leaving every other key untouched.
     *
     * <p>Like the prompt settings it is edited by the diagnostics screen, so it is part of
     * {@link #PROMPT_KEYS} and survives a settings screen that is still holding a stale snapshot of
     * the whole file.
     */
    public static void applyDebugLog(Properties target, boolean debugEnabled) {
        if (target == null) {
            throw new IllegalArgumentException("Target properties are required");
        }
        target.setProperty(DEBUG_LOG_KEY, Boolean.toString(debugEnabled));
    }

    /**
     * Writes the prompt settings, leaving every other key untouched.
     *
     * <p>Both keys are part of {@link #KEYS}, so they survive the round trip through the platform
     * configuration classes' {@code toProperties()}/{@code withSettings(...)} path without those
     * classes having to know about them.
     */
    public static void applyPromptSettings(
            Properties target,
            TranslationQuality quality,
            String customSystemPrompt
    ) {
        if (target == null) {
            throw new IllegalArgumentException("Target properties are required");
        }
        target.setProperty(QUALITY_KEY,
                (quality == null ? TranslationQuality.DEFAULT : quality).configName());
        target.setProperty(CUSTOM_PROMPT_KEY,
                customSystemPrompt == null ? "" : customSystemPrompt.trim());
    }

    /**
     * All the advanced-panel keys, as an unmodifiable set.
     *
     * <p>The platform configuration classes claim the keys they write one by one, using the three
     * {@code *_KEY} constants; this accessor is for callers that have to reason about the whole set
     * and keeps them from re-spelling the names.
     *
     * @return unmodifiable set of the advanced-panel keys
     */
    public static Set<String> promptKeys() {
        return PROMPT_KEYS_SET;
    }

    /**
     * Copies the advanced settings that are currently stored on disk into {@code target}.
     *
     * <p>They are edited by the diagnostics screen, which can run while a settings screen is still
     * open holding an older snapshot of the whole file. Without this re-read, pressing Save there
     * would write that stale snapshot back and silently undo the change. Every other key remains
     * owned by the settings screen, so only {@link #PROMPT_KEYS} are re-read.
     *
     * <p>Equivalent to {@link #preservePromptSettings(Path, Properties, Set)} with no keys owned by
     * the caller, which is what a plain settings-screen save wants.
     *
     * @param configFile configuration file to read; {@code null} does nothing
     * @param target properties about to be written back
     */
    public static void preservePromptSettings(Path configFile, Properties target) {
        preservePromptSettings(configFile, target, Collections.<String>emptySet());
    }

    /**
     * Copies the advanced settings from disk into {@code target}, leaving {@code ownedKeys} alone.
     *
     * <p>Needed because "re-read from disk" is the wrong answer for the caller that just changed one
     * of these keys itself: the platform config classes re-read on every {@code toProperties()}, so
     * a value written by {@code applyPromptSettings} (or {@code applyDebugLog}) was restored to the
     * older on-disk value by the very next rebuild — including the one {@code save()} does. The
     * settings screen still wants the stale-snapshot protection for keys it does not touch, hence
     * the per-call opt-out instead of dropping the re-read.
     *
     * @param configFile configuration file to read; {@code null} does nothing
     * @param target properties about to be written back
     * @param ownedKeys keys the caller is writing on purpose this time; they must not be overwritten
     *                  by the value already on disk. {@code null} is treated as an empty set.
     */
    public static void preservePromptSettings(
            Path configFile, Properties target, Set<String> ownedKeys) {
        if (configFile == null || target == null) {
            return;
        }
        Properties stored = new Properties();
        try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            stored.load(reader);
        } catch (IOException unreadable) {
            // A file that cannot be read is not a reason to fail a save; the snapshot is written as
            // it stands, exactly as it was before this method existed. Leaving no trace was the
            // problem: a value the diagnostics panel had just written was silently overwritten by the
            // stale snapshot and nothing said why.
            logUnreadable(configFile, unreadable);
            return;
        } catch (RuntimeException malformed) {
            logUnreadable(configFile, malformed);
            return;
        }
        for (String key : PROMPT_KEYS) {
            if (ownedKeys != null && ownedKeys.contains(key)) {
                continue;
            }
            if (stored.containsKey(key)) {
                target.setProperty(key, stored.getProperty(key, ""));
            }
        }
    }

    /**
     * Leaves one trace line when a save could not re-read the keys this method protects.
     *
     * <p>Without it the protection disappears exactly when it is needed — a locked or truncated file —
     * and the user only sees that a value they just changed came back.
     */
    private static void logUnreadable(Path configFile, Throwable cause) {
        DebugLog.global().log("prompt-keys-not-refreshed",
                "file", String.valueOf(configFile.getFileName()),
                "cause", cause.getClass().getSimpleName());
    }

    /**
     * Writes only the selected provider's LLM editor values, preserving every other credential.
     *
     * <p>Providers that do not use the LLM editor (Baidu, Youdao, offline, custom HTTP JSON, ...) are
     * skipped entirely: the settings screen keeps the last loaded editor values in its fields when such a
     * provider is selected, so writing them here would clobber the generic {@code llm-api-*} keys that
     * back {@code openai-compatible} / local llama.cpp with another provider's endpoint, key and model.</p>
     */
    public static void applyLlmEditorSettings(
            Properties target,
            String provider,
            String endpoint,
            String apiKey,
            String model
    ) {
        if (target == null) {
            throw new IllegalArgumentException("Target properties are required");
        }
        if (!TranslationProviderCatalog.usesLlmEditor(provider)) {
            return;
        }
        String[] keys = llmEditorKeys(provider);
        target.setProperty(keys[0], clean(endpoint));
        target.setProperty(keys[1], clean(apiKey));
        target.setProperty(keys[2], clean(model));
    }

    public TranslationProvider create(String provider) {
        String selected = provider == null ? "" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        int readTimeoutMillis = integer("api-read-timeout-ms", DEFAULT_READ_TIMEOUT_MILLIS,
                MINIMUM_READ_TIMEOUT_MILLIS, MAXIMUM_READ_TIMEOUT_MILLIS);
        HttpJsonClient http = new HttpJsonClient(
                integer("api-connect-timeout-ms", DEFAULT_CONNECT_TIMEOUT_MILLIS,
                        MINIMUM_CONNECT_TIMEOUT_MILLIS, MAXIMUM_CONNECT_TIMEOUT_MILLIS),
                readTimeoutMillis);
        TranslationProvider raw;
        if ("libretranslate".equals(selected)) {
            raw = new LibreTranslateProvider(value("libretranslate-endpoint"), value("api-key"), http);
        } else if ("tencent-hunyuan".equals(selected)) {
            raw = new TencentHunyuanProvider(value("tencent-secret-id"),
                    value("tencent-secret-key"), value("tencent-model"), http);
        } else if ("baidu".equals(selected)) {
            raw = new BaiduTranslationProvider(value("baidu-endpoint"), value("baidu-app-id"),
                    value("baidu-secret"), http);
        } else if ("tencent-tmt".equals(selected)) {
            raw = new TencentTmtProvider(value("tencent-tmt-endpoint"),
                    value("tencent-tmt-secret-id"), value("tencent-tmt-secret-key"), http);
        } else if ("aliyun-mt".equals(selected)) {
            raw = new AliyunMachineTranslationProvider(value("aliyun-mt-endpoint"),
                    value("aliyun-access-key-id"), value("aliyun-access-key-secret"), http);
        } else if ("youdao".equals(selected)) {
            raw = new YoudaoTranslationProvider(value("youdao-endpoint"), value("youdao-app-key"),
                    value("youdao-secret"), value("youdao-vocab-id"), http);
        } else if ("volcengine-mt".equals(selected)) {
            raw = new VolcengineMachineTranslationProvider(value("volcengine-mt-endpoint"),
                    value("volcengine-access-key"), value("volcengine-secret-key"),
                    value("volcengine-region"), http);
        } else if ("iflytek-niutrans".equals(selected)) {
            raw = new IflytekNiuTransProvider(value("iflytek-endpoint"), value("iflytek-app-id"),
                    value("iflytek-api-key"), value("iflytek-api-secret"), http);
        } else if ("huawei-cloud-mt".equals(selected)) {
            raw = new HuaweiCloudTranslationProvider(value("huawei-endpoint"),
                    value("huawei-project-id"), value("huawei-auth-token"), http);
        } else if ("deepseek".equals(selected)) {
            raw = openAi("deepseek", "deepseek-endpoint", "deepseek-api-key", "deepseek-model", http);
        } else if ("dashscope".equals(selected)) {
            raw = openAi("dashscope", "dashscope-endpoint", "dashscope-api-key", "dashscope-model", http);
        } else if ("volcengine-ark".equals(selected)) {
            raw = openAi("volcengine-ark", "volcengine-ark-endpoint",
                    "volcengine-ark-api-key", "volcengine-ark-model", http);
        } else if ("zhipu".equals(selected)) {
            raw = openAi("zhipu", "zhipu-endpoint", "zhipu-api-key", "zhipu-model", http);
        } else if ("openai-compatible".equals(selected)) {
            raw = openAi("openai-compatible", "llm-api-endpoint", "llm-api-key", "llm-api-model", http);
        } else if ("azure-openai".equals(selected)) {
            raw = new AzureOpenAiTranslationProvider(value("azure-openai-endpoint"),
                    value("azure-openai-api-key"), value("azure-openai-model"),
                    value("azure-openai-api-version"), http, promptSettings(), tuning());
        } else if ("deepl".equals(selected)) {
            raw = new DeepLTranslationProvider(value("deepl-endpoint"), value("deepl-api-key"),
                    value("deepl-model"), http);
        } else if ("gemini".equals(selected)) {
            raw = new GeminiTranslationProvider(value("gemini-endpoint"), value("gemini-api-key"),
                    value("gemini-model"), http, promptSettings(), tuning());
        } else if ("claude".equals(selected)) {
            raw = new ClaudeTranslationProvider(value("claude-endpoint"), value("claude-api-key"),
                    value("claude-model"), http, promptSettings(), tuning());
        } else if ("custom-http-json".equals(selected)) {
            raw = custom(http);
        } else if (CustomService.isId(selected)) {
            raw = added(selected, http);
        } else {
            throw new IllegalArgumentException("Unsupported online translation provider: " + provider);
        }
        return new ResilientTranslationProvider(raw,
                integer("api-max-attempts", TranslationTuning.DEFAULT_ATTEMPTS,
                        TranslationTuning.MINIMUM_ATTEMPTS, TranslationTuning.MAXIMUM_ATTEMPTS),
                integer("api-min-request-interval-ms",
                        TranslationTuning.DEFAULT_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MINIMUM_REQUEST_INTERVAL_MILLIS,
                        TranslationTuning.MAXIMUM_REQUEST_INTERVAL_MILLIS));
    }

    private TranslationProvider openAi(
            String providerId,
            String endpointKey,
            String apiKeyKey,
            String modelKey,
            HttpJsonClient http
    ) {
        String apiKey = value(apiKeyKey);
        if (!"openai-compatible".equals(providerId)) {
            ProviderSupport.requireCredential(providerId + " API key", apiKey);
        }
        if ("volcengine-ark".equals(providerId) && value(modelKey).isEmpty()) {
            // Ark's model field is an inference-endpoint id that only the account owner can create,
            // so there is no default to ship; saying "model is required" would send the user looking
            // for a model name that does not exist in this API.
            throw new IllegalArgumentException("Volcengine Ark 需要在火山方舟控制台建立推理接入点，"
                    + "并把该接入点的 ID 填入 volcengine-ark-model（它不是模型名称）");
        }
        return new OpenAiChatTranslationProvider(
                value(endpointKey), apiKey, value(modelKey), providerId, http, promptSettings(),
                tuning());
    }

    /** The ids below are those of the protocols, so what a player named a service stays out of logs. */
    private TranslationProvider added(String service, HttpJsonClient http) {
        String[] keys = llmEditorKeys(service);
        CustomService.Protocol protocol = CustomService.Protocol.fromConfig(
                value(CustomService.key(service, CustomService.PROTOCOL)));
        switch (protocol) {
            case ANTHROPIC:
                return new ClaudeTranslationProvider(value(keys[0]), value(keys[1]), value(keys[2]), http,
                        promptSettings(), tuning());
            case GEMINI:
                return new GeminiTranslationProvider(value(keys[0]), value(keys[1]), value(keys[2]), http,
                        promptSettings(), tuning());
            default:
                return openAi(protocol.provider(), keys[0], keys[1], keys[2], http);
        }
    }

    private TranslationProvider custom(HttpJsonClient http) {
        String apiKey = value("custom-api-key");
        Map<String, String> headers = new LinkedHashMap<String, String>();
        String authHeader = value("custom-api-auth-header");
        if (!apiKey.isEmpty() && !authHeader.isEmpty()) {
            headers.put(authHeader, rawValue("custom-api-auth-prefix") + "${apiKey}");
        }
        for (String key : values.stringPropertyNames()) {
            if (key.startsWith(CUSTOM_HEADER_PREFIX) && key.length() > CUSTOM_HEADER_PREFIX.length()) {
                headers.put(key.substring(CUSTOM_HEADER_PREFIX.length()), values.getProperty(key, ""));
            }
        }
        return new CustomHttpJsonTranslationProvider(
                value("custom-api-endpoint"), value("custom-api-method"),
                value("custom-api-content-type"), value("custom-api-request-template"),
                value("custom-api-response-path"), headers, apiKey, http);
    }

    private String value(String key) {
        return values.getProperty(key, "").trim();
    }

    private String rawValue(String key) {
        return values.getProperty(key, "");
    }

    /**
     * Reads a numeric setting, clamping instead of rejecting.
     *
     * <p>These four keys have no in-game control, so the only way to set them is to edit the file by
     * hand — and a hand edit is exactly where a typo happens. Throwing here disabled translation for
     * the whole session, which is the opposite of what every other numeric key in this file does:
     * {@link TranslationTuning#clamp(int, int, int)} is what {@code translationWorkers},
     * {@code batchSize} and {@code batchWindowMillis} already use, and its class comment says a typo
     * there must not stop translation from working. One file, one policy.
     */
    private int integer(String key, int fallback, int minimum, int maximum) {
        return TranslationTuning.clamp(value(key), fallback, minimum, maximum);
    }

    private static void putDefault(Properties properties, String key, String value) {
        if (!properties.containsKey(key)) {
            properties.setProperty(key, value);
        }
    }

    /** The configuration keys holding the endpoint, the key and the model of an LLM provider. */
    public static String[] llmEditorKeys(String provider) {
        String selected = provider == null ? "" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        if ("deepseek".equals(selected)) {
            return new String[]{"deepseek-endpoint", "deepseek-api-key", "deepseek-model"};
        }
        if ("dashscope".equals(selected)) {
            return new String[]{"dashscope-endpoint", "dashscope-api-key", "dashscope-model"};
        }
        if ("volcengine-ark".equals(selected)) {
            return new String[]{"volcengine-ark-endpoint", "volcengine-ark-api-key", "volcengine-ark-model"};
        }
        if ("zhipu".equals(selected)) {
            return new String[]{"zhipu-endpoint", "zhipu-api-key", "zhipu-model"};
        }
        if ("azure-openai".equals(selected)) {
            return new String[]{"azure-openai-endpoint", "azure-openai-api-key",
                    "azure-openai-model"};
        }
        if ("deepl".equals(selected)) {
            return new String[]{"deepl-endpoint", "deepl-api-key", "deepl-model"};
        }
        if ("gemini".equals(selected)) {
            return new String[]{"gemini-endpoint", "gemini-api-key", "gemini-model"};
        }
        if ("claude".equals(selected)) {
            return new String[]{"claude-endpoint", "claude-api-key", "claude-model"};
        }
        if (CustomService.isId(selected)) {
            return new String[]{CustomService.key(selected, CustomService.ENDPOINT),
                    CustomService.key(selected, CustomService.KEY),
                    CustomService.key(selected, CustomService.MODEL)};
        }
        // Keep the historical generic values available while offline or another provider is selected.
        return new String[]{"llm-api-endpoint", "llm-api-key", "llm-api-model"};
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
