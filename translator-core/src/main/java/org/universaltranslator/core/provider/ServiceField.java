package org.universaltranslator.core.provider;

import org.universaltranslator.core.UiLimits;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * One value a player fills in to use an online service, and the table of which service needs which.
 *
 * <p>The table exists so a settings screen can offer every service the same way. Each entry names the
 * configuration key that {@link OnlineProviderConfig#create} reads, so a field cannot end up editing
 * something the translation path ignores; the provider self-test checks that.
 */
public final class ServiceField {
    public enum Kind {
        TEXT,
        /** Never shown once it is stored. */
        SECRET,
        /** One of {@link #options()}. */
        CHOICE,
        /** Free text that the service can also list. */
        MODEL
    }

    /** A signed IAM token is several thousand characters long, far beyond any API key. */
    private static final int TOKEN_MAX_CHARS = 16 * 1024;
    private static final int TEMPLATE_MAX_CHARS = 4096;

    private static final Map<String, List<ServiceField>> TABLE = new LinkedHashMap<String, List<ServiceField>>();
    private static final Set<String> KEYS = new LinkedHashSet<String>();

    static {
        service("libretranslate", endpoint("libretranslate-endpoint"), key("api-key", false));
        service("baidu", endpoint("baidu-endpoint"), named("baidu-app-id", "APP ID"),
                key("baidu-secret", true));
        service("tencent-tmt", endpoint("tencent-tmt-endpoint"),
                secret("tencent-tmt-secret-id", "SecretId"), secret("tencent-tmt-secret-key", "SecretKey"));
        service("tencent-hunyuan", secret("tencent-secret-id", "SecretId"),
                secret("tencent-secret-key", "SecretKey"),
                choice("tencent-model", "model", "hunyuan-translation-lite", "hunyuan-translation"));
        service("aliyun-mt", endpoint("aliyun-mt-endpoint"),
                secret("aliyun-access-key-id", "AccessKey ID"),
                secret("aliyun-access-key-secret", "AccessKey Secret"));
        service("youdao", endpoint("youdao-endpoint"), named("youdao-app-key", "App Key"),
                secret("youdao-secret", "App Secret"), text("youdao-vocab-id", "vocabulary", false));
        service("volcengine-mt", endpoint("volcengine-mt-endpoint"),
                secret("volcengine-access-key", "AccessKey ID"),
                secret("volcengine-secret-key", "SecretAccessKey"), text("volcengine-region", "region", true));
        service("iflytek-niutrans", endpoint("iflytek-endpoint"), named("iflytek-app-id", "APPID"),
                secret("iflytek-api-key", "APIKey"), secret("iflytek-api-secret", "APISecret"));
        service("huawei-cloud-mt", endpoint("huawei-endpoint"), text("huawei-project-id", "project", true),
                new ServiceField("huawei-auth-token", Kind.SECRET, "Token", null, true, TOKEN_MAX_CHARS));
        service("deepseek", endpoint("deepseek-endpoint"), key("deepseek-api-key", true),
                model("deepseek-model"));
        service("dashscope", endpoint("dashscope-endpoint"), key("dashscope-api-key", true),
                model("dashscope-model"));
        // Ark addresses an inference endpoint the account owner created, which no catalog lists.
        service("volcengine-ark", endpoint("volcengine-ark-endpoint"), key("volcengine-ark-api-key", true),
                text("volcengine-ark-model", "inference", true));
        service("zhipu", endpoint("zhipu-endpoint"), key("zhipu-api-key", true), model("zhipu-model"));
        // A server on this computer usually asks for no key.
        service("openai-compatible", endpoint("llm-api-endpoint"), key("llm-api-key", false),
                model("llm-api-model"));
        service("azure-openai", endpoint("azure-openai-endpoint"), key("azure-openai-api-key", true),
                text("azure-openai-model", "deployment", true),
                text("azure-openai-api-version", "api_version", false));
        service("deepl", optionalEndpoint("deepl-endpoint"), key("deepl-api-key", true),
                choice("deepl-model", "tier", "", "latency_optimized", "quality_optimized"));
        service("gemini", optionalEndpoint("gemini-endpoint"), key("gemini-api-key", true), model("gemini-model"));
        service("claude", optionalEndpoint("claude-endpoint"), key("claude-api-key", true), model("claude-model"));
        service("custom-http-json", endpoint("custom-api-endpoint"), key("custom-api-key", false),
                new ServiceField("custom-api-request-template", Kind.TEXT, null, "template", true,
                        TEMPLATE_MAX_CHARS),
                text("custom-api-response-path", "response_path", true),
                choice("custom-api-method", "method", "POST", "PUT"),
                new ServiceField("custom-api-content-type", Kind.TEXT, "Content-Type", null, true,
                        UiLimits.MODEL_ID_MAX_CHARS),
                text("custom-api-auth-header", "auth_header", false),
                text("custom-api-auth-prefix", "auth_prefix", false));
    }

    private final String key;
    private final Kind kind;
    /** The vendor's own name for the value, which is the same in every language; or null. */
    private final String vendorName;
    /** Last segment of the language key when there is no vendor name. */
    private final String labelKey;
    private final boolean required;
    private final int maxLength;
    private final String[] options;

    private ServiceField(String key, Kind kind, String vendorName, String labelKey, boolean required,
            int maxLength, String... options) {
        this.key = key;
        this.kind = kind;
        this.vendorName = vendorName;
        this.labelKey = labelKey;
        this.required = required;
        this.maxLength = maxLength;
        this.options = options;
    }

    private static ServiceField endpoint(String key) {
        return new ServiceField(key, Kind.TEXT, null, "endpoint", true, UiLimits.ENDPOINT_MAX_CHARS);
    }

    /** For the providers that fall back to their public address by themselves. */
    private static ServiceField optionalEndpoint(String key) {
        return new ServiceField(key, Kind.TEXT, null, "endpoint", false, UiLimits.ENDPOINT_MAX_CHARS);
    }

    private static ServiceField key(String key, boolean required) {
        return new ServiceField(key, Kind.SECRET, null, "key", required, UiLimits.SECRET_MAX_CHARS);
    }

    private static ServiceField secret(String key, String vendorName) {
        return new ServiceField(key, Kind.SECRET, vendorName, null, true, UiLimits.SECRET_MAX_CHARS);
    }

    private static ServiceField named(String key, String vendorName) {
        return new ServiceField(key, Kind.TEXT, vendorName, null, true, UiLimits.SECRET_MAX_CHARS);
    }

    private static ServiceField text(String key, String labelKey, boolean required) {
        return new ServiceField(key, Kind.TEXT, null, labelKey, required, UiLimits.MODEL_ID_MAX_CHARS);
    }

    private static ServiceField model(String key) {
        return new ServiceField(key, Kind.MODEL, null, "model", true, UiLimits.MODEL_ID_MAX_CHARS);
    }

    private static ServiceField choice(String key, String labelKey, String... options) {
        return new ServiceField(key, Kind.CHOICE, null, labelKey, false, UiLimits.MODEL_ID_MAX_CHARS, options);
    }

    private static void service(String provider, ServiceField... fields) {
        TABLE.put(provider, Collections.unmodifiableList(Arrays.asList(fields)));
        for (ServiceField field : fields) {
            KEYS.add(field.key);
        }
    }

    /** The fields of {@code provider}; empty for the offline engine and for an unknown id. */
    public static List<ServiceField> of(String provider) {
        List<ServiceField> fields = provider == null ? null
                : TABLE.get(provider.trim().toLowerCase(Locale.ROOT));
        return fields == null ? Collections.<ServiceField>emptyList() : fields;
    }

    /** Every field of every service. */
    public static List<ServiceField> all() {
        List<ServiceField> fields = new ArrayList<ServiceField>();
        for (List<ServiceField> service : TABLE.values()) {
            fields.addAll(service);
        }
        return fields;
    }

    /** The configuration keys of {@link #all()}. */
    public static Set<String> keys() {
        return Collections.unmodifiableSet(KEYS);
    }

    public String key() { return key; }

    public Kind kind() { return kind; }

    public String vendorName() { return vendorName; }

    public String labelKey() { return labelKey; }

    /** Whether the service refuses to start without it. */
    public boolean required() { return required; }

    public int maxLength() { return maxLength; }

    public String[] options() { return options.clone(); }
}
