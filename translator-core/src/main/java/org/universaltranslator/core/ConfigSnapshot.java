package org.universaltranslator.core;

import org.universaltranslator.core.provider.CustomService;
import org.universaltranslator.core.provider.FallbackTranslationProvider;
import org.universaltranslator.core.provider.LlamaCppOfflineProvider;
import org.universaltranslator.core.provider.OnlineProviderConfig;
import org.universaltranslator.core.ui.UiAppearance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * The loader-independent translation configuration snapshot.
 *
 * <p>All four platform config types (Fabric legacy/modern, Forge, Forge legacy) parse, validate,
 * migrate, serialize and interpret the same {@code universal-translator.properties} keys. Keeping
 * that logic here gives them one source of truth; each platform class only chooses the file path,
 * load timing and the few platform-specific seams (hotkeys, cache, diagnostics attach).
 *
 * <p>Immutable: every {@code withXxx} method returns a new snapshot built from {@link #properties()}
 * so a rebuild is a pure function of the snapshot plus any advanced keys still on disk.
 * Compiled for Java 8 so the oldest Ornithe and Forge targets can mount it unchanged.
 */
public final class ConfigSnapshot {
    /** Highest configuration schema version written by this build. */
    public static final int CURRENT_VERSION = 6;
    public static final String FILE_NAME = "universal-translator.properties";
    /** Hotkey used when the configured name is missing or blank; matches {@code HotkeyKeys}. */
    public static final String DEFAULT_SETTINGS_KEY = "U";
    public static final String DEFAULT_TOGGLE_KEY = "F8";
    private static final String SAVE_COMMENT =
            "MC Auto Translation Tool - online translation may send selected game, mod, and modpack text to this endpoint";

    public final boolean enabled;
    public final boolean translateChat;
    public final boolean translateOther;
    public final boolean translateVanilla;
    public final boolean translateOutgoing;
    public final boolean streamOutgoing;
    public final boolean translatePlayerNames;
    public final boolean animatedUi;
    public final UiAppearance uiAppearance;
    public final boolean hudIndicator;
    public final HudIndicatorCorner hudIndicatorCorner;
    public final int hudIndicatorSize;
    public final int hudIndicatorMargin;
    public final HudIndicatorColor hudIndicatorColor;
    public final HudIndicatorContent hudIndicatorContent;
    public final HudIndicatorVisibility hudIndicatorVisibility;
    public final int hudIndicatorOffsetX;
    public final int hudIndicatorOffsetY;
    public final boolean hudChatMarks;
    public final String blockedKeywords;
    /** Parsed once per snapshot so {@link #allows(TextKind)} never re-parses per line of text. */
    public final TranslationKindPolicy disabledKinds;
    public final String targetLanguage;
    public final String outgoingTargetLanguage;
    public final TranslationDisplayMode displayMode;
    public final boolean translateEnglishOnly;
    public final TranslationTextColor translatedTextColor;
    public final String provider;
    public final String endpoint;
    public final String apiKey;
    public final String tencentSecretId;
    public final String tencentSecretKey;
    public final String tencentModel;
    public final String llmEndpoint;
    public final String llmApiKey;
    public final String llmModel;
    public final boolean offlineAutoDownload;
    public final OfflineModel offlineModel;
    public final boolean apiFallback;
    public final String apiFallbackProvider;
    public final String settingsKey;
    public final String toggleKey;
    public final Path offlineDirectory;
    public final boolean diskCache;
    public final Path cacheFile;
    public final Path configFile;

    private final OnlineProviderConfig onlineProviderConfig;
    /**
     * Advanced-panel keys ({@code translation-quality}, {@code custom-system-prompt},
     * {@code debug-log}) this snapshot wrote itself and must therefore keep when the disk copy is
     * merged back during a rebuild.
     */
    private final Set<String> ownedPromptKeys;
    private final ConfigStore store;

    private ConfigSnapshot(Properties properties, Path configFile, Path cacheFile,
            Set<String> ownedPromptKeys, ConfigStore store) {
        this.ownedPromptKeys = Collections.unmodifiableSet(
                new LinkedHashSet<String>(ownedPromptKeys));
        this.store = store;
        this.enabled = Boolean.parseBoolean(properties.getProperty("enabled", "false"));
        this.translateChat = Boolean.parseBoolean(properties.getProperty("translate-chat", "true"));
        this.translateOther = Boolean.parseBoolean(properties.getProperty("translate-other", "true"));
        this.translateVanilla = Boolean.parseBoolean(
                properties.getProperty("translate-vanilla", "true"));
        this.translateOutgoing = Boolean.parseBoolean(
                properties.getProperty("translate-outgoing", "false"));
        this.streamOutgoing = Boolean.parseBoolean(
                properties.getProperty("stream-outgoing", "true"));
        this.translatePlayerNames = Boolean.parseBoolean(
                properties.getProperty("translate-player-names", "false"));
        this.animatedUi = Boolean.parseBoolean(properties.getProperty("animated-ui", "true"));
        this.uiAppearance = UiAppearance.fromConfig(properties.getProperty(UiAppearance.THEME_KEY),
                properties.getProperty(UiAppearance.ACCENT_KEY));
        this.hudIndicator = Boolean.parseBoolean(properties.getProperty("hud-indicator", "true"));
        this.hudIndicatorCorner = parseField("hud-indicator-corner",
                properties.getProperty("hud-indicator-corner", "top-left"),
                HudIndicatorCorner.TOP_LEFT, HudIndicatorCorner::fromConfig);
        this.hudIndicatorSize = parseBoundedInt(
                properties.getProperty("hud-indicator-size", "6"), 6,
                HudIndicatorSettings.MIN_SIZE, HudIndicatorSettings.MAX_SIZE, true);
        this.hudIndicatorMargin = parseBoundedInt(
                properties.getProperty("hud-indicator-margin", "4"), 4,
                HudIndicatorSettings.MIN_MARGIN, HudIndicatorSettings.MAX_MARGIN, true);
        this.hudIndicatorColor = parseField("hud-indicator-color",
                properties.getProperty("hud-indicator-color", "green"),
                HudIndicatorColor.GREEN, HudIndicatorColor::fromConfig);
        this.hudIndicatorContent = parseField("hud-indicator-content",
                properties.getProperty("hud-indicator-content", "dot"),
                HudIndicatorContent.DOT, HudIndicatorContent::fromConfig);
        this.hudIndicatorVisibility = parseField("hud-indicator-visibility",
                properties.getProperty("hud-indicator-visibility", "always"),
                HudIndicatorVisibility.ALWAYS, HudIndicatorVisibility::fromConfig);
        this.hudIndicatorOffsetX = parseBoundedInt(
                properties.getProperty("hud-indicator-offset-x", "0"),
                0, HudIndicatorSettings.MIN_OFFSET, HudIndicatorSettings.MAX_OFFSET, true);
        this.hudIndicatorOffsetY = parseBoundedInt(
                properties.getProperty("hud-indicator-offset-y", "0"),
                0, HudIndicatorSettings.MIN_OFFSET, HudIndicatorSettings.MAX_OFFSET, true);
        this.hudChatMarks = Boolean.parseBoolean(properties.getProperty("hud-chat-marks", "true"));
        this.blockedKeywords = boundedKeywords(properties.getProperty("blocked-keywords", ""));
        this.disabledKinds = TranslationKindPolicy.parse(properties.getProperty("disabled-kinds", ""));
        this.targetLanguage = properties.getProperty("target-language", TargetLanguage.SIMPLIFIED_CHINESE).trim();
        this.outgoingTargetLanguage = properties.getProperty(
                "outgoing-target-language", "en").trim();
        this.displayMode = parseField("display-mode",
                properties.getProperty("display-mode", "translated-only"),
                TranslationDisplayMode.TRANSLATED_ONLY, TranslationDisplayMode::fromConfig);
        this.translateEnglishOnly = Boolean.parseBoolean(
                properties.getProperty("translate-english-only", "true"));
        this.translatedTextColor = parseField("translated-text-color",
                properties.getProperty("translated-text-color", "original"),
                TranslationTextColor.ORIGINAL, TranslationTextColor::fromConfig);
        this.provider = properties.getProperty("provider", "offline").trim();
        this.endpoint = properties.getProperty(
                "libretranslate-endpoint", "http://127.0.0.1:5000/translate").trim();
        this.apiKey = properties.getProperty("api-key", "").trim();
        this.tencentSecretId = properties.getProperty("tencent-secret-id", "").trim();
        this.tencentSecretKey = properties.getProperty("tencent-secret-key", "").trim();
        this.tencentModel = properties.getProperty(
                "tencent-model", "hunyuan-translation-lite").trim();
        this.llmEndpoint = properties.getProperty(
                "llm-api-endpoint", "http://127.0.0.1:8080/v1/chat/completions").trim();
        this.llmApiKey = properties.getProperty("llm-api-key", "").trim();
        this.llmModel = properties.getProperty("llm-api-model", "local-model").trim();
        this.offlineAutoDownload = Boolean.parseBoolean(
                properties.getProperty("offline-auto-download", "true"));
        this.offlineModel = parseField("offline-model",
                properties.getProperty("offline-model", "lite"),
                OfflineModel.LITE, OfflineModel::fromConfig);
        this.apiFallback = Boolean.parseBoolean(properties.getProperty("api-fallback", "false"));
        this.apiFallbackProvider = properties.getProperty(
                "api-fallback-provider", "libretranslate").trim();
        this.settingsKey = hotkey("settings-key",
                properties.getProperty("settings-key", DEFAULT_SETTINGS_KEY),
                DEFAULT_SETTINGS_KEY);
        this.toggleKey = hotkey("toggle-key",
                properties.getProperty("toggle-key", DEFAULT_TOGGLE_KEY),
                DEFAULT_TOGGLE_KEY);
        this.diskCache = Boolean.parseBoolean(properties.getProperty("disk-cache", "true"));
        this.onlineProviderConfig = OnlineProviderConfig.from(properties);
        this.configFile = configFile;
        this.cacheFile = cacheFile;
        this.offlineDirectory = configFile == null
                ? null : configFile.getParent().resolve("universal-translator-offline");
    }

    /** Creates a snapshot for a loaded configuration file. */
    public static ConfigSnapshot of(Properties properties, Path configFile, Path cacheFile,
            ConfigStore store) {
        return new ConfigSnapshot(properties, configFile, cacheFile,
                Collections.<String>emptySet(), store);
    }

    /** Creates a snapshot with explicit advanced-key claims; used by {@link ConfigStore}. */
    public static ConfigSnapshot of(Properties properties, Path configFile, Path cacheFile,
            Set<String> ownedPromptKeys, ConfigStore store) {
        return new ConfigSnapshot(properties, configFile, cacheFile, ownedPromptKeys, store);
    }

    /** The configuration defaults shared by every loader. */
    public static Properties defaults() {
        Properties properties = new Properties();
        properties.setProperty("config-version", Integer.toString(CURRENT_VERSION));
        properties.setProperty("enabled", "false");
        properties.setProperty("translate-chat", "true");
        properties.setProperty("translate-other", "true");
        properties.setProperty("translate-vanilla", "true");
        properties.setProperty("translate-outgoing", "false");
        properties.setProperty("stream-outgoing", "true");
        properties.setProperty("translate-player-names", "false");
        properties.setProperty("animated-ui", "true");
        properties.setProperty(UiAppearance.THEME_KEY, UiAppearance.DEFAULT.themeName());
        properties.setProperty(UiAppearance.ACCENT_KEY, UiAppearance.DEFAULT.accent().configName());
        properties.setProperty("hud-indicator", "true");
        properties.setProperty("hud-indicator-corner", "top-left");
        properties.setProperty("hud-indicator-size", "6");
        properties.setProperty("hud-indicator-margin", "4");
        properties.setProperty("hud-indicator-color", "green");
        properties.setProperty("hud-indicator-content", "dot");
        properties.setProperty("hud-indicator-visibility", "always");
        properties.setProperty("hud-indicator-offset-x", "0");
        properties.setProperty("hud-indicator-offset-y", "0");
        properties.setProperty("hud-chat-marks", "true");
        properties.setProperty("blocked-keywords", "");
        properties.setProperty("disabled-kinds", "");
        properties.setProperty("settings-key", DEFAULT_SETTINGS_KEY);
        properties.setProperty("toggle-key", DEFAULT_TOGGLE_KEY);
        properties.setProperty("target-language", TargetLanguage.SIMPLIFIED_CHINESE);
        properties.setProperty("outgoing-target-language", "en");
        properties.setProperty("display-mode", "translated-only");
        properties.setProperty("translate-english-only", "true");
        properties.setProperty("translated-text-color", "original");
        properties.setProperty("provider", "offline");
        properties.setProperty("libretranslate-endpoint", "http://127.0.0.1:5000/translate");
        properties.setProperty("api-key", "");
        properties.setProperty("tencent-secret-id", "");
        properties.setProperty("tencent-secret-key", "");
        properties.setProperty("tencent-model", "hunyuan-translation-lite");
        properties.setProperty("llm-api-endpoint", "http://127.0.0.1:8080/v1/chat/completions");
        properties.setProperty("llm-api-key", "");
        properties.setProperty("llm-api-model", "local-model");
        properties.setProperty("offline-auto-download", "true");
        properties.setProperty("offline-model", "lite");
        properties.setProperty("api-fallback", "false");
        properties.setProperty("api-fallback-provider", "libretranslate");
        properties.setProperty("disk-cache", "true");
        OnlineProviderConfig.applyDefaults(properties);
        return properties;
    }

    /** Merges a stored file onto the defaults and applies the historical migration rules. */
    public static Properties migrated(Properties stored) {
        Properties properties = defaults();
        properties.putAll(stored);
        boolean legacyMigration = !stored.containsKey("config-version");
        if (legacyMigration) {
            // Per key: only a value the file does not have is defaulted, so a hand-written file
            // that simply predates the version key keeps the player's choices.
            if (!stored.containsKey("display-mode")) {
                properties.setProperty("display-mode", "translated-only");
            }
            if (!stored.containsKey("translate-english-only")) {
                properties.setProperty("translate-english-only", "true");
            }
            if (!stored.containsKey("translated-text-color")) {
                properties.setProperty("translated-text-color", "original");
            }
        }
        properties.setProperty("config-version", Integer.toString(CURRENT_VERSION));
        return properties;
    }

    public static int configVersion(Properties properties) {
        try {
            return Integer.parseInt(properties.getProperty("config-version", "1").trim());
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    public static String saveComment() {
        return SAVE_COMMENT;
    }

    public HudIndicatorSettings hudIndicatorSettings() {
        return new HudIndicatorSettings(
                hudIndicator, hudIndicatorCorner, hudIndicatorSize, hudIndicatorMargin, hudIndicatorColor,
                hudIndicatorContent, hudIndicatorVisibility,
                hudIndicatorOffsetX, hudIndicatorOffsetY, hudChatMarks);
    }

    public Set<String> ownedPromptKeys() {
        return ownedPromptKeys;
    }

    public ConfigStore store() {
        return store;
    }

    /**
     * The keys this snapshot already claimed plus {@code keys}, as an immutable set.
     *
     * <p>Each {@code withXxx} claims exactly what it writes and inherits the rest, so
     * {@link #properties()} keeps the protection for every advanced key the caller did not touch.
     */
    public Set<String> claimedKeys(String... keys) {
        Set<String> claimed = new LinkedHashSet<String>(ownedPromptKeys);
        Collections.addAll(claimed, keys);
        return Collections.unmodifiableSet(claimed);
    }

    /**
     * Rebuilds the full property set from this snapshot, merging the advanced keys still on disk
     * unless this snapshot claimed them, and always writing the hotkey names from the snapshot.
     */
    public Properties properties() {
        Properties properties = new Properties();
        onlineProviderConfig.writeTo(properties);
        if (store != null) {
            Properties stored = store.diskProperties(configFile);
            if (stored == null) {
                OnlineProviderConfig.preservePromptSettings(configFile, properties, ownedPromptKeys);
            } else {
                for (String key : OnlineProviderConfig.promptKeys()) {
                    if (ownedPromptKeys.contains(key)) {
                        continue;
                    }
                    if (stored.containsKey(key)) {
                        properties.setProperty(key, stored.getProperty(key, ""));
                    }
                }
            }
        }
        properties.setProperty("config-version", Integer.toString(CURRENT_VERSION));
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("translate-chat", Boolean.toString(translateChat));
        properties.setProperty("translate-other", Boolean.toString(translateOther));
        properties.setProperty("translate-vanilla", Boolean.toString(translateVanilla));
        properties.setProperty("translate-outgoing", Boolean.toString(translateOutgoing));
        properties.setProperty("stream-outgoing", Boolean.toString(streamOutgoing));
        properties.setProperty("translate-player-names", Boolean.toString(translatePlayerNames));
        properties.setProperty("animated-ui", Boolean.toString(animatedUi));
        properties.setProperty(UiAppearance.THEME_KEY, uiAppearance.themeName());
        properties.setProperty(UiAppearance.ACCENT_KEY, uiAppearance.accent().configName());
        properties.setProperty("hud-indicator", Boolean.toString(hudIndicator));
        properties.setProperty("hud-indicator-corner", hudIndicatorCorner.configName());
        properties.setProperty("hud-indicator-size", Integer.toString(hudIndicatorSize));
        properties.setProperty("hud-indicator-margin", Integer.toString(hudIndicatorMargin));
        properties.setProperty("hud-indicator-color", hudIndicatorColor.configName());
        properties.setProperty("hud-indicator-content", hudIndicatorContent.configName());
        properties.setProperty("hud-indicator-visibility", hudIndicatorVisibility.configName());
        properties.setProperty("hud-indicator-offset-x", Integer.toString(hudIndicatorOffsetX));
        properties.setProperty("hud-indicator-offset-y", Integer.toString(hudIndicatorOffsetY));
        properties.setProperty("hud-chat-marks", Boolean.toString(hudChatMarks));
        properties.setProperty("blocked-keywords", blockedKeywords);
        properties.setProperty("disabled-kinds", disabledKinds.storageForm());
        // Written from the snapshot, never from the global HotkeyKeys: a rebuild that reached the
        // global holder would round-trip through nameOf(), which only eight of the named codes
        // survive, and would write the default over the player's value.
        properties.setProperty("settings-key", settingsKey);
        properties.setProperty("toggle-key", toggleKey);
        properties.setProperty("target-language", targetLanguage);
        properties.setProperty("outgoing-target-language", outgoingTargetLanguage);
        properties.setProperty("display-mode", displayMode == TranslationDisplayMode.ORIGINAL_AND_TRANSLATED
                ? "bilingual" : "translated-only");
        properties.setProperty("translate-english-only", Boolean.toString(translateEnglishOnly));
        properties.setProperty("translated-text-color", translatedTextColor.configName());
        properties.setProperty("provider", provider);
        properties.setProperty("libretranslate-endpoint", endpoint);
        properties.setProperty("api-key", apiKey);
        properties.setProperty("tencent-secret-id", tencentSecretId);
        properties.setProperty("tencent-secret-key", tencentSecretKey);
        properties.setProperty("tencent-model", tencentModel);
        properties.setProperty("llm-api-endpoint", llmEndpoint);
        properties.setProperty("llm-api-key", llmApiKey);
        properties.setProperty("llm-api-model", llmModel);
        properties.setProperty("offline-auto-download", Boolean.toString(offlineAutoDownload));
        properties.setProperty("offline-model", offlineModel.configName());
        properties.setProperty("api-fallback", Boolean.toString(apiFallback));
        properties.setProperty("api-fallback-provider", apiFallbackProvider);
        properties.setProperty("disk-cache", Boolean.toString(diskCache));
        return properties;
    }

    private ConfigSnapshot rebuild(Properties properties, Set<String> claimed) {
        return new ConfigSnapshot(properties, configFile, cacheFile, claimed, store);
    }

    /** Writes the general form onto {@code properties}; the half every save path shares. */
    public void applyFormSettings(Properties properties,
            boolean enabled,
            boolean translateChat,
            boolean translateOther,
            boolean translateVanilla,
            boolean translateOutgoing,
            boolean translatePlayerNames,
            String blockedKeywords,
            String disabledKinds,
            String targetLanguage,
            String outgoingTargetLanguage,
            TranslationDisplayMode displayMode,
            boolean translateEnglishOnly,
            TranslationTextColor translatedTextColor,
            String provider,
            String endpoint,
            String llmEndpoint,
            String llmApiKey,
            String llmModel,
            boolean offlineAutoDownload,
            OfflineModel offlineModel,
            boolean apiFallback,
            boolean diskCache,
            boolean animatedUi,
            HudIndicatorSettings hudIndicator) {
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("translate-chat", Boolean.toString(translateChat));
        properties.setProperty("translate-other", Boolean.toString(translateOther));
        properties.setProperty("translate-vanilla", Boolean.toString(translateVanilla));
        properties.setProperty("translate-outgoing", Boolean.toString(translateOutgoing));
        properties.setProperty("stream-outgoing", Boolean.toString(streamOutgoing));
        properties.setProperty("translate-player-names", Boolean.toString(translatePlayerNames));
        properties.setProperty("blocked-keywords", boundedKeywords(blockedKeywords));
        properties.setProperty("disabled-kinds", TranslationKindPolicy.normalizeForStorage(disabledKinds));
        // The hotkey names are not written here: properties() already carries them from this snapshot.
        properties.setProperty("target-language", targetLanguage.trim());
        properties.setProperty("outgoing-target-language", outgoingTargetLanguage.trim());
        properties.setProperty("display-mode", displayMode == TranslationDisplayMode.ORIGINAL_AND_TRANSLATED
                ? "bilingual" : "translated-only");
        properties.setProperty("translate-english-only", Boolean.toString(translateEnglishOnly));
        properties.setProperty("translated-text-color", translatedTextColor.configName());
        properties.setProperty("provider", provider.trim());
        properties.setProperty("libretranslate-endpoint", endpoint.trim());
        OnlineProviderConfig.applyLlmEditorSettings(
                properties, provider, llmEndpoint, llmApiKey, llmModel);
        properties.setProperty("offline-auto-download", Boolean.toString(offlineAutoDownload));
        properties.setProperty("offline-model",
                (offlineModel == null ? OfflineModel.LITE : offlineModel).configName());
        properties.setProperty("api-fallback", Boolean.toString(apiFallback));
        properties.setProperty("disk-cache", Boolean.toString(diskCache));
        properties.setProperty("animated-ui", Boolean.toString(animatedUi));
        properties.setProperty("hud-indicator", Boolean.toString(hudIndicator.isIndicator()));
        properties.setProperty("hud-indicator-corner", hudIndicator.getCorner().configName());
        properties.setProperty("hud-indicator-size", Integer.toString(hudIndicator.getSize()));
        properties.setProperty("hud-indicator-margin", Integer.toString(hudIndicator.getMargin()));
        properties.setProperty("hud-indicator-color", hudIndicator.getColor().configName());
        properties.setProperty("hud-indicator-content", hudIndicator.getContent().configName());
        properties.setProperty("hud-indicator-visibility", hudIndicator.getVisibility().configName());
        properties.setProperty("hud-indicator-offset-x", Integer.toString(hudIndicator.getOffsetX()));
        properties.setProperty("hud-indicator-offset-y", Integer.toString(hudIndicator.getOffsetY()));
        properties.setProperty("hud-chat-marks", Boolean.toString(hudIndicator.isChatMarks()));
    }

    public ConfigSnapshot withSettings(
            boolean enabled,
            boolean translateChat,
            boolean translateOther,
            boolean translateVanilla,
            boolean translateOutgoing,
            boolean translatePlayerNames,
            String blockedKeywords,
            String disabledKinds,
            String targetLanguage,
            String outgoingTargetLanguage,
            TranslationDisplayMode displayMode,
            boolean translateEnglishOnly,
            TranslationTextColor translatedTextColor,
            String provider,
            String endpoint,
            String llmEndpoint,
            String llmApiKey,
            String llmModel,
            boolean offlineAutoDownload,
            OfflineModel offlineModel,
            boolean apiFallback,
            boolean diskCache,
            boolean animatedUi,
            HudIndicatorSettings hudIndicator) {
        Properties properties = properties();
        applyFormSettings(properties, enabled, translateChat, translateOther, translateVanilla,
                translateOutgoing, translatePlayerNames, blockedKeywords, disabledKinds, targetLanguage,
                outgoingTargetLanguage, displayMode, translateEnglishOnly, translatedTextColor,
                provider, endpoint, llmEndpoint, llmApiKey, llmModel, offlineAutoDownload,
                offlineModel, apiFallback, diskCache, animatedUi, hudIndicator);
        return rebuild(properties, ownedPromptKeys);
    }

    /** The settings screen's whole Save, built from one read of the file instead of four. */
    public ConfigSnapshot withAllSettings(
            boolean enabled,
            boolean translateChat,
            boolean translateOther,
            boolean translateVanilla,
            boolean translateOutgoing,
            boolean translatePlayerNames,
            String blockedKeywords,
            String disabledKinds,
            String targetLanguage,
            String outgoingTargetLanguage,
            TranslationDisplayMode displayMode,
            boolean translateEnglishOnly,
            TranslationTextColor translatedTextColor,
            String provider,
            String endpoint,
            String llmEndpoint,
            String llmApiKey,
            String llmModel,
            boolean offlineAutoDownload,
            OfflineModel offlineModel,
            boolean apiFallback,
            boolean diskCache,
            boolean animatedUi,
            HudIndicatorSettings hudIndicator,
            TranslationQuality quality,
            String customSystemPrompt,
            int workers,
            int batchSize) {
        Properties properties = properties();
        applyFormSettings(properties, enabled, translateChat, translateOther, translateVanilla,
                translateOutgoing, translatePlayerNames, blockedKeywords, disabledKinds, targetLanguage,
                outgoingTargetLanguage, displayMode, translateEnglishOnly, translatedTextColor,
                provider, endpoint, llmEndpoint, llmApiKey, llmModel, offlineAutoDownload,
                offlineModel, apiFallback, diskCache, animatedUi, hudIndicator);
        OnlineProviderConfig.applyPromptSettings(properties, quality, customSystemPrompt);
        OnlineProviderConfig.applyTranslationTuning(properties, workers, batchSize);
        return rebuild(properties, claimedKeys(OnlineProviderConfig.QUALITY_KEY,
                OnlineProviderConfig.CUSTOM_PROMPT_KEY));
    }

    /** Loads this immutable snapshot into the shared mutable draft used by every settings screen. */
    public SettingsDraft toDraft() {
        return SettingsDraft.builder()
                .enabled(enabled)
                .translateChat(translateChat)
                .translateOther(translateOther)
                .translateVanilla(translateVanilla)
                .translateOutgoing(translateOutgoing)
                .translatePlayerNames(translatePlayerNames)
                .animatedUi(animatedUi)
                .hudIndicator(hudIndicator)
                .diskCache(diskCache)
                .offlineAutoDownload(offlineAutoDownload)
                .offlineModel(offlineModel)
                .apiFallback(apiFallback)
                .displayMode(displayMode)
                .translateEnglishOnly(translateEnglishOnly)
                .translatedTextColor(translatedTextColor)
                .hudIndicatorCorner(hudIndicatorCorner)
                .hudIndicatorSize(hudIndicatorSize)
                .hudIndicatorMargin(hudIndicatorMargin)
                .hudIndicatorColor(hudIndicatorColor)
                .hudIndicatorContent(hudIndicatorContent)
                .hudIndicatorVisibility(hudIndicatorVisibility)
                .hudIndicatorOffsetX(hudIndicatorOffsetX)
                .hudIndicatorOffsetY(hudIndicatorOffsetY)
                .hudChatMarks(hudChatMarks)
                .provider(provider)
                .llmEndpoint(editorEndpoint(provider))
                .llmApiKey(editorApiKey(provider))
                .llmModel(editorModel(provider))
                .targetLanguage(targetLanguage)
                .outgoingTargetLanguage(outgoingTargetLanguage)
                .quality(translationQuality())
                .workers(translationWorkers())
                .batchSize(batchSize())
                .serviceValues(onlineProviderConfig.serviceValues())
                .endpointText(endpoint)
                .blockedKeywords(blockedKeywords)
                .disabledKinds(disabledKinds.storageForm())
                .customPromptText(TranslationPrompt.toEditorText(
                        TranslationPrompt.clampForEditor(customSystemPrompt())))
                .build();
    }

    /** Builds the saved snapshot from the shared draft in one pass. */
    public ConfigSnapshot withDraft(SettingsDraft draft) {
        ConfigSnapshot saved = withAllSettings(
                draft.enabled(),
                draft.translateChat(),
                draft.translateOther(),
                draft.translateVanilla(),
                draft.translateOutgoing(),
                draft.translatePlayerNames(),
                draft.blockedKeywords(),
                draft.disabledKinds(),
                draft.targetLanguage(),
                draft.outgoingTargetLanguage(),
                draft.displayMode(),
                draft.translateEnglishOnly(),
                draft.translatedTextColor(),
                draft.provider(),
                draft.endpointText(),
                draft.llmEndpoint(),
                draft.llmApiKey(),
                draft.llmModel(),
                draft.offlineAutoDownload(),
                draft.offlineModel(),
                draft.apiFallback(),
                draft.diskCache(),
                draft.animatedUi(),
                draft.hudIndicatorSettings(),
                draft.quality(),
                draft.customPromptForSave(),
                draft.workers(),
                draft.batchSize());
        Map<String, String> edits = draft.serviceEdits();
        if (edits.isEmpty()) {
            return saved;
        }
        Properties properties = saved.properties();
        properties.putAll(edits);
        properties.setProperty("api-fallback-provider", draft.fallbackAfterEdits(apiFallbackProvider));
        return rebuild(properties, saved.ownedPromptKeys);
    }

    public ConfigSnapshot withEnabled(boolean enabled) {
        Properties properties = properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        return rebuild(properties, ownedPromptKeys);
    }

    /** Same configuration with a different look of the self-drawn screens. */
    public ConfigSnapshot withAppearance(UiAppearance appearance) {
        Properties properties = properties();
        properties.setProperty(UiAppearance.THEME_KEY, appearance.themeName());
        properties.setProperty(UiAppearance.ACCENT_KEY, appearance.accent().configName());
        return rebuild(properties, ownedPromptKeys);
    }

    /** Same configuration with a different provider name, without saving anything. */
    public ConfigSnapshot withProvider(String newProvider) {
        Properties properties = properties();
        properties.setProperty("provider", newProvider == null ? "" : newProvider.trim());
        return rebuild(properties, ownedPromptKeys);
    }

    public ConfigSnapshot withHomeSettings(boolean enabled, boolean translateVanilla,
            String targetLanguage) {
        Properties properties = properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("translate-vanilla", Boolean.toString(translateVanilla));
        properties.setProperty("target-language", targetLanguage.trim());
        return rebuild(properties, ownedPromptKeys);
    }

    /** The provider id, or the name the player gave the service, for the player's own HUD. */
    public String providerLabel() {
        String name = !CustomService.isId(provider) ? ""
                : onlineProviderConfig.serviceValues().get(CustomService.key(provider, CustomService.NAME));
        return name == null || name.trim().isEmpty() ? provider : name.trim();
    }

    public TranslationQuality translationQuality() {
        return onlineProviderConfig.translationQuality();
    }

    public String customSystemPrompt() {
        return onlineProviderConfig.customSystemPrompt();
    }

    public int translationWorkers() {
        return onlineProviderConfig.translationWorkers();
    }

    public int batchSize() {
        return onlineProviderConfig.batchSize();
    }

    public ConfigSnapshot withPromptSettings(TranslationQuality quality, String customSystemPrompt) {
        Properties properties = properties();
        OnlineProviderConfig.applyPromptSettings(properties, quality, customSystemPrompt);
        return rebuild(properties, claimedKeys(OnlineProviderConfig.QUALITY_KEY,
                OnlineProviderConfig.CUSTOM_PROMPT_KEY));
    }

    public ConfigSnapshot withTranslationTuning(int workers, int batchSize) {
        Properties properties = properties();
        OnlineProviderConfig.applyTranslationTuning(properties, workers, batchSize);
        return rebuild(properties, ownedPromptKeys);
    }

    public boolean debugLog() {
        return onlineProviderConfig.debugLog();
    }

    public ConfigSnapshot withDebugLog(boolean debugEnabled) {
        Properties properties = properties();
        OnlineProviderConfig.applyDebugLog(properties, debugEnabled);
        return rebuild(properties, claimedKeys(OnlineProviderConfig.DEBUG_LOG_KEY));
    }

    /** Saves this snapshot through its store, preserving the store's quarantine and locking rules. */
    public void save() throws IOException {
        if (store != null) {
            store.save(this);
        }
    }

    /** Checks that the configured provider can actually be built, before the settings are applied. */
    public void validateProviderConfiguration() throws Exception {
        if ("offline".equalsIgnoreCase(provider)) {
            if (!offlineAutoDownload && offlineDirectory != null) {
                Path model = offlineModel.file(offlineDirectory);
                if (!Files.isRegularFile(model)) {
                    throw new IOException("Offline model is missing: " + model.getFileName());
                }
            }
            // Server start and model load belong to initialize, which may download first.
            return;
        }
        TranslationProvider candidate = createProvider();
        if (candidate instanceof AutoCloseable) {
            ((AutoCloseable) candidate).close();
        }
    }

    public String editorEndpoint(String selectedProvider) {
        return onlineProviderConfig.llmEditorSettings(selectedProvider).endpoint();
    }

    public String editorApiKey(String selectedProvider) {
        return onlineProviderConfig.llmEditorSettings(selectedProvider).apiKey();
    }

    public String editorModel(String selectedProvider) {
        return onlineProviderConfig.llmEditorSettings(selectedProvider).model();
    }

    public String editorApiVersion(String selectedProvider) {
        return onlineProviderConfig.llmEditorApiVersion(selectedProvider);
    }

    /** Whether this snapshot allows translating the given content surface. */
    public boolean allows(TextKind kind) {
        if (!enabled) {
            return false;
        }
        boolean chat = kind == TextKind.CHAT || kind == TextKind.SYSTEM_MESSAGE;
        // The per-surface list narrows the two halves; it never widens them.
        return (chat ? translateChat : translateOther) && disabledKinds.allows(kind);
    }

    public TranslationProvider createProvider() {
        if ("offline".equalsIgnoreCase(provider)) {
            TranslationProvider local = LlamaCppOfflineProvider.forModel(
                    offlineDirectory, offlineAutoDownload, offlineModel);
            return apiFallback
                    ? new FallbackTranslationProvider(local, createApiProvider(apiFallbackProvider))
                    : local;
        }
        return createApiProvider(provider);
    }

    private TranslationProvider createApiProvider(String selectedProvider) {
        return onlineProviderConfig.create(selectedProvider);
    }

    /** A hotkey name, validated and normalized to the spelling {@link HotkeyKeys} reports back. */
    public static String hotkey(String key, String raw, String fallback) {
        if (raw == null) {
            return fallback;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return fallback;
        }
        int code = HotkeyKeys.codeOf(trimmed, -1);
        if (code < 0) {
            // A name this build does not know used to be written back verbatim while the game
            // silently listened for the default, so the file said "Ctrl" and the hotkey was U.
            DebugLog.global().log("config-fallback", "setting", key, "value", trimmed,
                    "used", fallback);
            return fallback;
        }
        return HotkeyKeys.nameOf(code);
    }

    /**
     * Runs one field's parser and substitutes {@code fallback} when it throws.
     *
     * <p>A throw here escapes the constructor and therefore {@code load()}; the platform bootstrap
     * answers that by shutting the client down before the settings screen can be built. One cosmetic
     * key must never do that.
     */
    public static <T> T parseField(String key, String raw, T fallback, FieldParser<T> parser) {
        try {
            return parser.parse(raw);
        } catch (RuntimeException malformed) {
            DebugLog.global().log("config-fallback", "setting", key, "value", raw,
                    "used", String.valueOf(fallback));
            return fallback;
        }
    }

    /** A single configuration value reader; the throwing case is handled by {@link #parseField}. */
    public interface FieldParser<T> {
        T parse(String raw);
    }

    /**
     * Parses a bounded integer. Values outside the range are clamped when {@code clamp} is true
     * (Fabric legacy) and discarded when false (the other loaders); both behaviors are preserved so
     * a shared core never silently changes a platform's historical handling of hand-edited values.
     */
    public static int parseBoundedInt(String raw, int fallback, int min, int max, boolean clamp) {
        try {
            if (raw == null) {
                return fallback;
            }
            int parsed = Integer.parseInt(raw.trim());
            return clamp ? Math.max(min, Math.min(max, parsed))
                    : (parsed < min || parsed > max ? fallback : parsed);
        } catch (RuntimeException invalid) {
            return fallback;
        }
    }

    public static String boundedKeywords(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized.length() <= TranslationBlocklist.MAX_CONFIG_LENGTH
                ? normalized : normalized.substring(0, TranslationBlocklist.MAX_CONFIG_LENGTH);
    }
}
