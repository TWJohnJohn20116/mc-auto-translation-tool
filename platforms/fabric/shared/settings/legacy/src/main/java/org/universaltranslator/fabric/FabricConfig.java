package org.universaltranslator.fabric;

import org.universaltranslator.core.ConfigSnapshot;
import org.universaltranslator.core.ConfigStore;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.HotkeyKeys;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationTextColor;
import org.universaltranslator.core.provider.OnlineProviderConfig;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Fabric 1.0-1.13.2 configuration: the shared snapshot plus the legacy hotkey seam.
 *
 * <p>These versions have no key-binding API, so {@code settings-key} and {@code toggle-key} live in
 * the properties file and are published to {@link HotkeyKeys} once per {@link #load(Path)}. Out-of-range
 * HUD integers are clamped rather than discarded, preserving the historical behavior of this tree.
 */
final class FabricConfig {
    private static final ConfigStore STORE = new ConfigStore(
            ConfigStore.Quarantine.TIMESTAMPED, ConfigStore.BoundedIntPolicy.CLAMP, false);

    private final ConfigSnapshot snapshot;

    final boolean enabled;
    final boolean translateChat;
    final boolean translateOther;
    final boolean translateVanilla;
    final boolean translateOutgoing;
    final boolean streamOutgoing;
    final boolean translatePlayerNames;
    final boolean animatedUi;
    final boolean hudIndicator;
    final org.universaltranslator.core.HudIndicatorCorner hudIndicatorCorner;
    final int hudIndicatorSize;
    final int hudIndicatorMargin;
    final org.universaltranslator.core.HudIndicatorColor hudIndicatorColor;
    final org.universaltranslator.core.HudIndicatorContent hudIndicatorContent;
    final org.universaltranslator.core.HudIndicatorVisibility hudIndicatorVisibility;
    final int hudIndicatorOffsetX;
    final int hudIndicatorOffsetY;
    final String blockedKeywords;
    final org.universaltranslator.core.TranslationKindPolicy disabledKinds;
    final String targetLanguage;
    final String outgoingTargetLanguage;
    final TranslationDisplayMode displayMode;
    final boolean translateEnglishOnly;
    final TranslationTextColor translatedTextColor;
    final String provider;
    final String endpoint;
    final String apiKey;
    final String tencentSecretId;
    final String tencentSecretKey;
    final String tencentModel;
    final String llmEndpoint;
    final String llmApiKey;
    final String llmModel;
    final boolean offlineAutoDownload;
    final OfflineModel offlineModel;
    final boolean apiFallback;
    final String apiFallbackProvider;
    final String settingsKey;
    final String toggleKey;
    final Path offlineDirectory;
    final boolean diskCache;
    final Path cacheFile;

    private FabricConfig(ConfigSnapshot snapshot) {
        this.snapshot = snapshot;
        this.enabled = snapshot.enabled;
        this.translateChat = snapshot.translateChat;
        this.translateOther = snapshot.translateOther;
        this.translateVanilla = snapshot.translateVanilla;
        this.translateOutgoing = snapshot.translateOutgoing;
        this.streamOutgoing = snapshot.streamOutgoing;
        this.translatePlayerNames = snapshot.translatePlayerNames;
        this.animatedUi = snapshot.animatedUi;
        this.hudIndicator = snapshot.hudIndicator;
        this.hudIndicatorCorner = snapshot.hudIndicatorCorner;
        this.hudIndicatorSize = snapshot.hudIndicatorSize;
        this.hudIndicatorMargin = snapshot.hudIndicatorMargin;
        this.hudIndicatorColor = snapshot.hudIndicatorColor;
        this.hudIndicatorContent = snapshot.hudIndicatorContent;
        this.hudIndicatorVisibility = snapshot.hudIndicatorVisibility;
        this.hudIndicatorOffsetX = snapshot.hudIndicatorOffsetX;
        this.hudIndicatorOffsetY = snapshot.hudIndicatorOffsetY;
        this.blockedKeywords = snapshot.blockedKeywords;
        this.disabledKinds = snapshot.disabledKinds;
        this.targetLanguage = snapshot.targetLanguage;
        this.outgoingTargetLanguage = snapshot.outgoingTargetLanguage;
        this.displayMode = snapshot.displayMode;
        this.translateEnglishOnly = snapshot.translateEnglishOnly;
        this.translatedTextColor = snapshot.translatedTextColor;
        this.provider = snapshot.provider;
        this.endpoint = snapshot.endpoint;
        this.apiKey = snapshot.apiKey;
        this.tencentSecretId = snapshot.tencentSecretId;
        this.tencentSecretKey = snapshot.tencentSecretKey;
        this.tencentModel = snapshot.tencentModel;
        this.llmEndpoint = snapshot.llmEndpoint;
        this.llmApiKey = snapshot.llmApiKey;
        this.llmModel = snapshot.llmModel;
        this.offlineAutoDownload = snapshot.offlineAutoDownload;
        this.offlineModel = snapshot.offlineModel;
        this.apiFallback = snapshot.apiFallback;
        this.apiFallbackProvider = snapshot.apiFallbackProvider;
        this.settingsKey = snapshot.settingsKey;
        this.toggleKey = snapshot.toggleKey;
        this.offlineDirectory = snapshot.offlineDirectory;
        this.diskCache = snapshot.diskCache;
        this.cacheFile = snapshot.cacheFile;
    }

    private FabricConfig(Properties properties, Path configFile, Path cacheFile,
            java.util.Set<String> ownedPromptKeys) {
        this(ConfigSnapshot.of(properties, configFile, cacheFile, ownedPromptKeys, STORE));
    }

    static FabricConfig load(Path configDirectory) throws IOException {
        ConfigSnapshot loaded = STORE.load(configDirectory);
        // The one place the hotkeys reach their global holder, and only once per load: the codes
        // the 1.0-1.13 keyboard mixins read must match the file, not whatever the last rebuild
        // happened to carry.
        HotkeyKeys.install(loaded.settingsKey, loaded.toggleKey);
        return new FabricConfig(loaded);
    }

    /** Name of the file the last {@link #load(Path)} quarantined, or {@code null} when it was healthy. */
    static String lastCorruptionBackup() {
        return ConfigStore.lastCorruptionBackup();
    }

    private FabricConfig wrap(ConfigSnapshot next) {
        return new FabricConfig(next);
    }

    FabricConfig withSettings(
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
        return wrap(snapshot.withSettings(enabled, translateChat, translateOther, translateVanilla,
                translateOutgoing, translatePlayerNames, blockedKeywords, disabledKinds, targetLanguage,
                outgoingTargetLanguage, displayMode, translateEnglishOnly, translatedTextColor,
                provider, endpoint, llmEndpoint, llmApiKey, llmModel, offlineAutoDownload,
                offlineModel, apiFallback, diskCache, animatedUi, hudIndicator));
    }

    FabricConfig withAllSettings(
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
        return wrap(snapshot.withAllSettings(enabled, translateChat, translateOther, translateVanilla,
                translateOutgoing, translatePlayerNames, blockedKeywords, disabledKinds, targetLanguage,
                outgoingTargetLanguage, displayMode, translateEnglishOnly, translatedTextColor,
                provider, endpoint, llmEndpoint, llmApiKey, llmModel, offlineAutoDownload,
                offlineModel, apiFallback, diskCache, animatedUi, hudIndicator,
                quality, customSystemPrompt, workers, batchSize));
    }

    SettingsDraft toDraft() { return snapshot.toDraft(); }

    FabricConfig withDraft(SettingsDraft draft) { return wrap(snapshot.withDraft(draft)); }

    FabricConfig withEnabled(boolean enabled) { return wrap(snapshot.withEnabled(enabled)); }

    FabricConfig withProvider(String newProvider) { return wrap(snapshot.withProvider(newProvider)); }

    FabricConfig withHomeSettings(boolean enabled, boolean translateVanilla, String targetLanguage) {
        return wrap(snapshot.withHomeSettings(enabled, translateVanilla, targetLanguage));
    }

    TranslationQuality translationQuality() { return snapshot.translationQuality(); }
    String customSystemPrompt() { return snapshot.customSystemPrompt(); }
    int translationWorkers() { return snapshot.translationWorkers(); }
    int batchSize() { return snapshot.batchSize(); }

    FabricConfig withPromptSettings(TranslationQuality quality, String customSystemPrompt) {
        return wrap(snapshot.withPromptSettings(quality, customSystemPrompt));
    }

    FabricConfig withTranslationTuning(int workers, int batchSize) {
        return wrap(snapshot.withTranslationTuning(workers, batchSize));
    }

    boolean debugLog() { return snapshot.debugLog(); }

    FabricConfig withDebugLog(boolean debugEnabled) {
        return wrap(snapshot.withDebugLog(debugEnabled));
    }

    final Path configFile;

    void save() throws IOException { snapshot.save(); }

    void validateProviderConfiguration() throws Exception {
        snapshot.validateProviderConfiguration();
    }

    String editorEndpoint(String selectedProvider) { return snapshot.editorEndpoint(selectedProvider); }
    String editorApiKey(String selectedProvider) { return snapshot.editorApiKey(selectedProvider); }
    String editorModel(String selectedProvider) { return snapshot.editorModel(selectedProvider); }
    String editorApiVersion(String selectedProvider) { return snapshot.editorApiVersion(selectedProvider); }
    boolean allows(org.universaltranslator.core.TextKind kind) { return snapshot.allows(kind); }
    org.universaltranslator.core.TranslationProvider createProvider() { return snapshot.createProvider(); }


    HudIndicatorSettings hudIndicatorSettings() { return snapshot.hudIndicatorSettings(); }
}