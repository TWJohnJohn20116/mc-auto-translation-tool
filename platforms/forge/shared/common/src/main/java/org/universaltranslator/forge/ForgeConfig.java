package org.universaltranslator.forge;

import org.universaltranslator.core.ConfigSnapshot;
import org.universaltranslator.core.ConfigStore;
import org.universaltranslator.core.DebugLog;
import org.universaltranslator.core.HudIndicatorSettings;
import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.TranslationDisplayMode;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationTextColor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

/**
 * Forge configuration: the shared snapshot plus the live/rescue ladder used by settings entry points.
 */
final class ForgeConfig {
    private static final ConfigStore STORE = new ConfigStore(
            ConfigStore.Quarantine.MILLIS, ConfigStore.BoundedIntPolicy.FALLBACK, true);
    private static volatile ForgeConfig lastLoaded;

    private final ConfigSnapshot snapshot;

    private ForgeConfig(ConfigSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    private ForgeConfig(Properties properties, Path configFile, Path cacheFile,
            Set<String> ownedPromptKeys) {
        this(ConfigSnapshot.of(properties, configFile, cacheFile, ownedPromptKeys, STORE));
    }

    static ForgeConfig load(Path configDirectory) throws IOException {
        ForgeConfig loaded = new ForgeConfig(STORE.load(configDirectory));
        lastLoaded = loaded;
        return loaded;
    }

    public static ForgeConfig liveOrLoad(Path configDirectory) throws IOException {
        ForgeConfig live = ForgeTranslationRuntime.diagnosticsConfig();
        return live == null ? load(configDirectory) : live;
    }

    static ForgeConfig forEditing(Path configDirectory) throws IOException {
        ForgeConfig live = ForgeTranslationRuntime.diagnosticsConfig();
        if (live != null) {
            return live;
        }
        ForgeConfig recovered = lastLoaded();
        return recovered != null ? recovered : load(configDirectory);
    }

    static ForgeConfig forEditingOrNull(Path configDirectory) {
        try {
            return forEditing(configDirectory);
        } catch (Exception unreadable) {
            return null;
        }
    }

    static ForgeConfig lastLoaded() {
        return lastLoaded;
    }

    static void clearCaches() {
        ConfigStore.clearCaches();
    }

    private ForgeConfig wrap(ConfigSnapshot next) {
        return new ForgeConfig(next);
    }

    ForgeConfig withSettings(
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

    SettingsDraft toDraft() { return snapshot.toDraft(); }

    ForgeConfig withDraft(SettingsDraft draft) { return wrap(snapshot.withDraft(draft)); }

    ForgeConfig withEnabled(boolean enabled) { return wrap(snapshot.withEnabled(enabled)); }

    ForgeConfig withProvider(String newProvider) { return wrap(snapshot.withProvider(newProvider)); }

    ForgeConfig withHomeSettings(boolean enabled, boolean translateVanilla, String targetLanguage) {
        return wrap(snapshot.withHomeSettings(enabled, translateVanilla, targetLanguage));
    }

    TranslationQuality translationQuality() { return snapshot.translationQuality(); }
    String customSystemPrompt() { return snapshot.customSystemPrompt(); }
    int translationWorkers() { return snapshot.translationWorkers(); }
    int batchSize() { return snapshot.batchSize(); }

    ForgeConfig withPromptSettings(TranslationQuality quality, String customSystemPrompt) {
        return wrap(snapshot.withPromptSettings(quality, customSystemPrompt));
    }

    ForgeConfig withTranslationTuning(int workers, int batchSize) {
        return wrap(snapshot.withTranslationTuning(workers, batchSize));
    }

    boolean debugLog() { return snapshot.debugLog(); }

    ForgeConfig withDebugLog(boolean debugEnabled) {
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
