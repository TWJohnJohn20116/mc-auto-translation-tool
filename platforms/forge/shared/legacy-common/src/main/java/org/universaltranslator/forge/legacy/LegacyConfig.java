package org.universaltranslator.forge.legacy;

import org.universaltranslator.core.ConfigSnapshot;
import org.universaltranslator.core.ConfigStore;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationTextColor;
import java.io.File;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

/** Thin platform wiring around the shared {@link ConfigSnapshot} and {@link ConfigStore}. */
final class LegacyConfig {
    private static final ConfigStore STORE = new ConfigStore(
            ConfigStore.Quarantine.MILLIS, ConfigStore.BoundedIntPolicy.FALLBACK, false);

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
    final File offlineDirectory;
    final boolean diskCache;
    final File cacheFile;
    private static volatile LegacyConfig lastLoaded;


    private LegacyConfig(ConfigSnapshot snapshot) {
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
        this.offlineDirectory = snapshot.offlineDirectory == null ? null : snapshot.offlineDirectory.toFile();
        this.diskCache = snapshot.diskCache;
        this.cacheFile = snapshot.cacheFile == null ? null : snapshot.cacheFile.toFile();
    }

    static LegacyConfig load(File configDirectory) throws IOException {
        LegacyConfig loaded = new LegacyConfig(STORE.load(configDirectory.toPath()));
        lastLoaded = loaded;
        return loaded;
    }

    static LegacyConfig liveOrLoad(File configDirectory) throws IOException {
        LegacyConfig live = LegacyTranslationRuntime.diagnosticsConfig();
        return live == null ? load(configDirectory) : live;
    }

    static LegacyConfig forEditing(File configDirectory) throws IOException {
        LegacyConfig live = LegacyTranslationRuntime.diagnosticsConfig();
        if (live != null) {
            return live;
        }
        LegacyConfig recovered = lastLoaded();
        return recovered != null ? recovered : load(configDirectory);
    }

    static LegacyConfig forEditingOrNull(File configDirectory) {
        try {
            return forEditing(configDirectory);
        } catch (Exception unreadable) {
            return null;
        }
    }

    static LegacyConfig lastLoaded() {
        return lastLoaded;
    }

    static void clearCaches() {
        ConfigStore.clearCaches();
    }

    private LegacyConfig wrap(ConfigSnapshot next) {
        return new LegacyConfig(next);
    }

    LegacyConfig withSettings(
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

    LegacyConfig withAllSettings(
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

    LegacyConfig withDraft(SettingsDraft draft) { return wrap(snapshot.withDraft(draft)); }

    LegacyConfig withEnabled(boolean enabled) { return wrap(snapshot.withEnabled(enabled)); }

    LegacyConfig withProvider(String newProvider) { return wrap(snapshot.withProvider(newProvider)); }

    LegacyConfig withHomeSettings(boolean enabled, boolean translateVanilla, String targetLanguage) {
        return wrap(snapshot.withHomeSettings(enabled, translateVanilla, targetLanguage));
    }

    TranslationQuality translationQuality() { return snapshot.translationQuality(); }
    String customSystemPrompt() { return snapshot.customSystemPrompt(); }
    int translationWorkers() { return snapshot.translationWorkers(); }
    int batchSize() { return snapshot.batchSize(); }

    LegacyConfig withPromptSettings(TranslationQuality quality, String customSystemPrompt) {
        return wrap(snapshot.withPromptSettings(quality, customSystemPrompt));
    }

    LegacyConfig withTranslationTuning(int workers, int batchSize) {
        return wrap(snapshot.withTranslationTuning(workers, batchSize));
    }

    boolean debugLog() { return snapshot.debugLog(); }

    LegacyConfig withDebugLog(boolean debugEnabled) {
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
    HudIndicatorSettings hudIndicatorSettings() { return snapshot.hudIndicatorSettings(); }

}
