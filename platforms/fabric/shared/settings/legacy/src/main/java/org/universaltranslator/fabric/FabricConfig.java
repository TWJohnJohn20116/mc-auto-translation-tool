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

    private FabricConfig(ConfigSnapshot snapshot) {
        this.snapshot = snapshot;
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

    Path configFile() { return snapshot.configFile; }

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

    // Fields used directly by platform callers.
    final boolean enabled = snapshot.enabled;
    final boolean translateChat = snapshot.translateChat;
    final boolean translateOther = snapshot.translateOther;
    final boolean translateVanilla = snapshot.translateVanilla;
    final boolean translateOutgoing = snapshot.translateOutgoing;
    final boolean streamOutgoing = snapshot.streamOutgoing;
    final boolean translatePlayerNames = snapshot.translatePlayerNames;
    final boolean animatedUi = snapshot.animatedUi;
    final boolean hudIndicator = snapshot.hudIndicator;
    final org.universaltranslator.core.HudIndicatorCorner hudIndicatorCorner = snapshot.hudIndicatorCorner;
    final int hudIndicatorSize = snapshot.hudIndicatorSize;
    final int hudIndicatorMargin = snapshot.hudIndicatorMargin;
    final org.universaltranslator.core.HudIndicatorColor hudIndicatorColor = snapshot.hudIndicatorColor;
    final org.universaltranslator.core.HudIndicatorContent hudIndicatorContent = snapshot.hudIndicatorContent;
    final org.universaltranslator.core.HudIndicatorVisibility hudIndicatorVisibility = snapshot.hudIndicatorVisibility;
    final int hudIndicatorOffsetX = snapshot.hudIndicatorOffsetX;
    final int hudIndicatorOffsetY = snapshot.hudIndicatorOffsetY;
    final String blockedKeywords = snapshot.blockedKeywords;
    final org.universaltranslator.core.TranslationKindPolicy disabledKinds = snapshot.disabledKinds;
    final String targetLanguage = snapshot.targetLanguage;
    final String outgoingTargetLanguage = snapshot.outgoingTargetLanguage;
    final TranslationDisplayMode displayMode = snapshot.displayMode;
    final boolean translateEnglishOnly = snapshot.translateEnglishOnly;
    final TranslationTextColor translatedTextColor = snapshot.translatedTextColor;
    final String provider = snapshot.provider;
    final String endpoint = snapshot.endpoint;
    final String apiKey = snapshot.apiKey;
    final String tencentSecretId = snapshot.tencentSecretId;
    final String tencentSecretKey = snapshot.tencentSecretKey;
    final String tencentModel = snapshot.tencentModel;
    final String llmEndpoint = snapshot.llmEndpoint;
    final String llmApiKey = snapshot.llmApiKey;
    final String llmModel = snapshot.llmModel;
    final boolean offlineAutoDownload = snapshot.offlineAutoDownload;
    final OfflineModel offlineModel = snapshot.offlineModel;
    final boolean apiFallback = snapshot.apiFallback;
    final String apiFallbackProvider = snapshot.apiFallbackProvider;
    final String settingsKey = snapshot.settingsKey;
    final String toggleKey = snapshot.toggleKey;
    final Path offlineDirectory = snapshot.offlineDirectory;
    final boolean diskCache = snapshot.diskCache;
    final Path cacheFile = snapshot.cacheFile;

    HudIndicatorSettings hudIndicatorSettings() { return snapshot.hudIndicatorSettings(); }
}
