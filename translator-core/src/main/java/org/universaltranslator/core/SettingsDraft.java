package org.universaltranslator.core;

import org.universaltranslator.core.provider.CustomService;
import org.universaltranslator.core.provider.OnlineProviderConfig;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mutable draft of every value the settings screen can edit.
 *
 * <p>The ten platform screens used to each declare the same booleans, enums, strings and
 * counters, copy the config fields in their constructors, and reimplement the same toggle,
 * cycling, drag and save-snapshot rules. Keeping the draft here gives every generation one
 * source of truth for those decisions; platform code only maps a config snapshot into this
 * object, builds widgets, and maps the finished draft back into its own config type.
 *
 * <p>This class has no Minecraft or UI dependency and is compiled for Java 8 so the oldest
 * Ornithe and Forge targets can mount it unchanged.
 */
public final class SettingsDraft {
    private static final int[] WORKER_CHOICES = {1, 2, 4, 6, 8, 12, 16};
    private static final int[] BATCH_CHOICES = {1, 2, 4, 8, 12, 16};

    private boolean enabled;
    private boolean translateChat;
    private boolean translateOther;
    private boolean translateVanilla;
    private boolean translateOutgoing;
    private boolean translatePlayerNames;
    private boolean animatedUi;
    private boolean hudIndicator;
    private boolean diskCache;
    private boolean offlineAutoDownload;
    private OfflineModel offlineModel;
    private boolean apiFallback;
    private TranslationDisplayMode displayMode;
    private boolean translateEnglishOnly;
    private TranslationTextColor translatedTextColor;
    private HudIndicatorCorner hudIndicatorCorner;
    private int hudIndicatorSize;
    private int hudIndicatorMargin;
    private HudIndicatorColor hudIndicatorColor;
    private HudIndicatorContent hudIndicatorContent;
    private HudIndicatorVisibility hudIndicatorVisibility;
    private int hudIndicatorOffsetX;
    private int hudIndicatorOffsetY;
    private boolean hudChatMarks = true;
    /** Volatile: request workers compare the provider they started with against this value. */
    private volatile String provider;
    private volatile String llmEndpoint;
    private volatile String llmApiKey;
    private volatile String llmModel;
    private String targetLanguage;
    private String outgoingTargetLanguage;
    private TranslationQuality quality;
    private int workers;
    private int batchSize;
    /** Current text of the LibreTranslate endpoint box; not the selected LLM provider's endpoint. */
    private String endpointText;
    private String blockedKeywords;
    private String disabledKinds;
    /** Current custom-prompt editor text, before the editor-length clamp Save applies. */
    private String customPromptText;
    /** Stored fields of every online service, by configuration key. */
    private Map<String, String> serviceValues = Collections.emptyMap();
    /** What the player changed in them; kept while switching between services. */
    private final Map<String, String> serviceEdits = new LinkedHashMap<String, String>();
    /** Contents of the key boxes, which start empty because a stored key is never shown again. */
    private final Map<String, String> typedSecrets = new HashMap<String, String>();
    private int serviceRevision;
    /** {@link #customServiceValues()} as of {@link #customValuesRevision}; screens ask on every frame. */
    private Map<String, String> customValues;
    private int customValuesRevision;
    /** The service {@link #convertOpenAiCompatible} added, or null. */
    private String convertedService;
    private boolean hudDragging;
    private double hudDragLastX;
    private double hudDragLastY;

    private SettingsDraft() {
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Fluent seed used by each platform config's {@code toDraft()} mapper. */
    public static final class Builder {
        private final SettingsDraft draft = new SettingsDraft();

        public Builder enabled(boolean value) { draft.enabled = value; return this; }
        public Builder translateChat(boolean value) { draft.translateChat = value; return this; }
        public Builder translateOther(boolean value) { draft.translateOther = value; return this; }
        public Builder translateVanilla(boolean value) { draft.translateVanilla = value; return this; }
        public Builder translateOutgoing(boolean value) { draft.translateOutgoing = value; return this; }
        public Builder translatePlayerNames(boolean value) { draft.translatePlayerNames = value; return this; }
        public Builder animatedUi(boolean value) { draft.animatedUi = value; return this; }
        public Builder hudIndicator(boolean value) { draft.hudIndicator = value; return this; }
        public Builder diskCache(boolean value) { draft.diskCache = value; return this; }
        public Builder offlineAutoDownload(boolean value) { draft.offlineAutoDownload = value; return this; }
        public Builder offlineModel(OfflineModel value) { draft.offlineModel = value; return this; }
        public Builder apiFallback(boolean value) { draft.apiFallback = value; return this; }
        public Builder displayMode(TranslationDisplayMode value) { draft.displayMode = value; return this; }
        public Builder translateEnglishOnly(boolean value) { draft.translateEnglishOnly = value; return this; }
        public Builder translatedTextColor(TranslationTextColor value) { draft.translatedTextColor = value; return this; }
        public Builder hudIndicatorCorner(HudIndicatorCorner value) { draft.hudIndicatorCorner = value; return this; }
        public Builder hudIndicatorSize(int value) { draft.hudIndicatorSize = value; return this; }
        public Builder hudIndicatorMargin(int value) { draft.hudIndicatorMargin = value; return this; }
        public Builder hudIndicatorColor(HudIndicatorColor value) { draft.hudIndicatorColor = value; return this; }
        public Builder hudIndicatorContent(HudIndicatorContent value) { draft.hudIndicatorContent = value; return this; }
        public Builder hudIndicatorVisibility(HudIndicatorVisibility value) { draft.hudIndicatorVisibility = value; return this; }
        public Builder hudIndicatorOffsetX(int value) { draft.hudIndicatorOffsetX = value; return this; }
        public Builder hudIndicatorOffsetY(int value) { draft.hudIndicatorOffsetY = value; return this; }
        public Builder hudChatMarks(boolean value) { draft.hudChatMarks = value; return this; }
        public Builder provider(String value) { draft.provider = value; return this; }
        public Builder llmEndpoint(String value) { draft.llmEndpoint = value; return this; }
        public Builder llmApiKey(String value) { draft.llmApiKey = value; return this; }
        public Builder llmModel(String value) { draft.llmModel = value; return this; }
        public Builder targetLanguage(String value) { draft.targetLanguage = TargetLanguage.canonicalize(value); return this; }
        public Builder outgoingTargetLanguage(String value) { draft.outgoingTargetLanguage = TargetLanguage.canonicalize(value); return this; }
        public Builder quality(TranslationQuality value) { draft.quality = value; return this; }
        public Builder workers(int value) { draft.workers = value; return this; }
        public Builder batchSize(int value) { draft.batchSize = value; return this; }
        public Builder endpointText(String value) { draft.endpointText = nonNull(value); return this; }
        public Builder blockedKeywords(String value) { draft.blockedKeywords = nonNull(value); return this; }
        public Builder disabledKinds(String value) { draft.disabledKinds = nonNull(value); return this; }
        public Builder customPromptText(String value) { draft.customPromptText = nonNull(value); return this; }
        public Builder serviceValues(Map<String, String> values) { draft.serviceValues = new HashMap<String, String>(values); return this; }

        public SettingsDraft build() {
            return draft;
        }
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }

    public boolean enabled() { return enabled; }
    public boolean translateChat() { return translateChat; }
    public boolean translateOther() { return translateOther; }
    public boolean translateVanilla() { return translateVanilla; }
    public boolean translateOutgoing() { return translateOutgoing; }
    public boolean translatePlayerNames() { return translatePlayerNames; }
    public boolean animatedUi() { return animatedUi; }
    public boolean hudIndicator() { return hudIndicator; }
    public boolean diskCache() { return diskCache; }
    public boolean offlineAutoDownload() { return offlineAutoDownload; }
    public OfflineModel offlineModel() { return offlineModel; }
    public boolean apiFallback() { return apiFallback; }
    public TranslationDisplayMode displayMode() { return displayMode; }
    public boolean translateEnglishOnly() { return translateEnglishOnly; }
    public TranslationTextColor translatedTextColor() { return translatedTextColor; }
    public HudIndicatorCorner hudIndicatorCorner() { return hudIndicatorCorner; }
    public int hudIndicatorSize() { return hudIndicatorSize; }
    public int hudIndicatorMargin() { return hudIndicatorMargin; }
    public HudIndicatorColor hudIndicatorColor() { return hudIndicatorColor; }
    public HudIndicatorContent hudIndicatorContent() { return hudIndicatorContent; }
    public HudIndicatorVisibility hudIndicatorVisibility() { return hudIndicatorVisibility; }
    public int hudIndicatorOffsetX() { return hudIndicatorOffsetX; }
    public int hudIndicatorOffsetY() { return hudIndicatorOffsetY; }
    public boolean hudChatMarks() { return hudChatMarks; }
    public String provider() { return provider; }
    public String llmEndpoint() { return llmEndpoint; }
    public String llmApiKey() { return llmApiKey; }
    public String llmModel() { return llmModel; }
    public String targetLanguage() { return targetLanguage; }
    public String outgoingTargetLanguage() { return outgoingTargetLanguage; }
    public TranslationQuality quality() { return quality; }
    public int workers() { return workers; }
    public int batchSize() { return batchSize; }
    public String endpointText() { return endpointText; }
    public String blockedKeywords() { return blockedKeywords; }
    public String disabledKinds() { return disabledKinds; }
    public String customPromptText() { return customPromptText; }
    public boolean hudDragging() { return hudDragging; }

    public void toggleEnabled() { enabled = !enabled; }
    public void toggleTranslateChat() { translateChat = !translateChat; }
    public void toggleTranslateOther() { translateOther = !translateOther; }
    public void toggleTranslateVanilla() { translateVanilla = !translateVanilla; }
    public void toggleTranslateOutgoing() { translateOutgoing = !translateOutgoing; }
    public void toggleTranslatePlayerNames() { translatePlayerNames = !translatePlayerNames; }
    public void toggleAnimatedUi() { animatedUi = !animatedUi; }
    public void toggleHudIndicator() { hudIndicator = !hudIndicator; }
    public void toggleHudChatMarks() { hudChatMarks = !hudChatMarks; }
    public void toggleDiskCache() { diskCache = !diskCache; }
    public void toggleOfflineAutoDownload() { offlineAutoDownload = !offlineAutoDownload; }
    public void toggleApiFallback() { apiFallback = !apiFallback; }
    public void toggleTranslateEnglishOnly() { translateEnglishOnly = !translateEnglishOnly; }

    /** Swaps bilingual and translated-only display, the two choices the General tab offers. */
    public void nextDisplayMode() {
        displayMode = displayMode == TranslationDisplayMode.ORIGINAL_AND_TRANSLATED
                ? TranslationDisplayMode.TRANSLATED_ONLY
                : TranslationDisplayMode.ORIGINAL_AND_TRANSLATED;
    }

    public void nextTranslatedTextColor() {
        translatedTextColor = translatedTextColor == null ? TranslationTextColor.AQUA : translatedTextColor.next();
    }

    public void nextOfflineModel() {
        offlineModel = offlineModel == null ? OfflineModel.LITE : offlineModel.next();
    }

    public void nextQuality() {
        quality = quality == null ? TranslationQuality.DEFAULT : quality.next();
    }

    /** Cycles worker counts through the choices offered by the Engine tab. */
    public void nextWorkers() { workers = cycleChoice(workers, WORKER_CHOICES); }
    /** Cycles batch sizes through the choices offered by the Engine tab. */
    public void nextBatchSize() { batchSize = cycleChoice(batchSize, BATCH_CHOICES); }

    public void nextHudIndicatorCorner() {
        hudIndicatorCorner = nextEnum(HudIndicatorCorner.values(), hudIndicatorCorner);
    }

    public void nextHudIndicatorSize() {
        hudIndicatorSize = hudIndicatorSize >= HudIndicatorSettings.MAX_SIZE
                ? HudIndicatorSettings.MIN_SIZE : hudIndicatorSize + 1;
    }

    public void nextHudIndicatorMargin() {
        hudIndicatorMargin = hudIndicatorMargin >= HudIndicatorSettings.MAX_MARGIN
                ? HudIndicatorSettings.MIN_MARGIN : hudIndicatorMargin + 1;
    }

    public void nextHudIndicatorColor() {
        hudIndicatorColor = nextEnum(HudIndicatorColor.values(), hudIndicatorColor);
    }

    public void nextHudIndicatorContent() {
        hudIndicatorContent = nextEnum(HudIndicatorContent.values(), hudIndicatorContent);
    }

    /** Passes over the choice that needs a key, which the screens that cycle have none for. */
    public void nextHudIndicatorVisibility() {
        do {
            hudIndicatorVisibility = nextEnum(HudIndicatorVisibility.values(), hudIndicatorVisibility);
        } while (hudIndicatorVisibility == HudIndicatorVisibility.WHILE_HOLDING);
    }

    /** The worker counts the Engine tab offers, for screens that show all of them at once. */
    public static int[] workerChoices() { return WORKER_CHOICES.clone(); }
    /** The batch sizes the Engine tab offers, for screens that show all of them at once. */
    public static int[] batchChoices() { return BATCH_CHOICES.clone(); }

    // Direct setters for screens that let the player pick a value instead of cycling to it. The same
    // bounds as the cycling methods apply, so neither path can store what the other would refuse.
    public void setDisplayMode(TranslationDisplayMode value) { displayMode = value; }
    public void setTranslatedTextColor(TranslationTextColor value) { translatedTextColor = value; }
    public void setOfflineModel(OfflineModel value) { offlineModel = value; }
    public void setQuality(TranslationQuality value) { quality = value; }
    public void setWorkers(int value) { workers = value; }
    public void setBatchSize(int value) { batchSize = value; }
    public void setHudIndicatorCorner(HudIndicatorCorner value) { hudIndicatorCorner = value; }
    public void setHudIndicatorColor(HudIndicatorColor value) { hudIndicatorColor = value; }
    public void setHudIndicatorContent(HudIndicatorContent value) { hudIndicatorContent = value; }
    public void setHudIndicatorVisibility(HudIndicatorVisibility value) { hudIndicatorVisibility = value; }

    public void setHudIndicatorSize(int value) {
        hudIndicatorSize = Math.max(HudIndicatorSettings.MIN_SIZE,
                Math.min(HudIndicatorSettings.MAX_SIZE, value));
    }

    public void setHudIndicatorMargin(int value) {
        hudIndicatorMargin = Math.max(HudIndicatorSettings.MIN_MARGIN,
                Math.min(HudIndicatorSettings.MAX_MARGIN, value));
    }

    /**
     * Returns the value after {@code current}, or the first choice when the current value is not
     * one of the offered choices (for example a hand-edited or legacy value).
     */
    public static int cycleChoice(int current, int[] choices) {
        if (choices == null || choices.length == 0) {
            return current;
        }
        for (int index = 0; index < choices.length; index++) {
            if (choices[index] == current) {
                return choices[(index + 1) % choices.length];
            }
        }
        return choices[0];
    }

    private static <E> E nextEnum(E[] values, E current) {
        if (values == null || values.length == 0) {
            return current;
        }
        if (current == null) {
            return values[0];
        }
        for (int index = 0; index < values.length; index++) {
            if (values[index] == current) {
                return values[(index + 1) % values.length];
            }
        }
        return values[0];
    }

    /** Chooses a provider without reloading its editor values; the screen supplies those. */
    public void selectProvider(String selectedProvider) {
        provider = selectedProvider;
    }

    /** Chooses a service whose fields are edited with {@link #setServiceValue} and its siblings. */
    public void selectService(String selectedProvider) {
        provider = selectedProvider;
        serviceChanged();
    }

    private void serviceChanged() {
        serviceRevision++;
        if (usesLlmProvider()) {
            // Save writes these three for the selected provider; left alone they would carry the
            // address and key of another one, or an edit that was taken back, over to it.
            String[] keys = OnlineProviderConfig.llmEditorKeys(provider);
            loadLlmSettings(serviceValue(keys[0]), serviceValue(keys[1]), serviceValue(keys[2]));
        }
    }

    /** The current value of one service field, including edits that are not saved yet. */
    public String serviceValue(String key) {
        String typed = typedSecret(key).trim();
        if (!typed.isEmpty()) {
            return typed;
        }
        String edited = serviceEdits.get(key);
        return edited != null ? edited : nonNull(serviceValues.get(key));
    }

    public void setServiceValue(String key, String value) {
        String next = nonNull(value);
        if (next.equals(serviceValue(key))) {
            return;
        }
        if (next.equals(nonNull(serviceValues.get(key)))) {
            serviceEdits.remove(key);
        } else {
            serviceEdits.put(key, next);
        }
        serviceChanged();
    }

    /** What is in the box of a key; empty while the stored key is in use. */
    public String typedSecret(String key) {
        return nonNull(typedSecrets.get(key));
    }

    /** An emptied box falls back to the stored key, so a slip cannot delete it. */
    public void setTypedSecret(String key, String value) {
        if (!typedSecret(key).equals(nonNull(value))) {
            typedSecrets.put(key, nonNull(value));
            serviceChanged();
        }
    }

    public void clearSecret(String key) {
        typedSecrets.remove(key);
        setServiceValue(key, "");
        serviceChanged();
    }

    /** Every changed service field, by configuration key. */
    public Map<String, String> serviceEdits() {
        Map<String, String> edits = new LinkedHashMap<String, String>(serviceEdits);
        for (String key : typedSecrets.keySet()) {
            if (!typedSecret(key).trim().isEmpty()) {
                edits.put(key, serviceValue(key));
            }
        }
        return edits;
    }

    // ------------------------------------------------------------------ services the player added

    /** Every stored value of the added services, unsaved changes included; empty ones are left out. */
    public Map<String, String> customServiceValues() {
        if (customValues != null && customValuesRevision == serviceRevision) {
            return customValues;
        }
        Map<String, String> values = new TreeMap<String, String>();
        for (Map<String, String> source : Arrays.asList(serviceValues, serviceEdits, typedSecrets)) {
            for (String key : source.keySet()) {
                if (CustomService.isKey(key) && !serviceValue(key).trim().isEmpty()) {
                    values.put(key, serviceValue(key));
                }
            }
        }
        customValues = Collections.unmodifiableMap(values);
        customValuesRevision = serviceRevision;
        return customValues;
    }

    /** Ids of the added services, oldest number first. */
    public List<String> customServices() {
        return CustomService.ids(customServiceValues().keySet());
    }

    /** One of {@link CustomService#VALUES} of an added service. */
    public String customValue(String service, String value) {
        return serviceValue(CustomService.key(service, value));
    }

    public CustomService.Protocol customProtocol(String service) {
        return CustomService.Protocol.fromConfig(customValue(service, CustomService.PROTOCOL));
    }

    /** Adds a service without selecting it. @return its id */
    public String addCustomService(CustomService.Protocol protocol, String name) {
        String service = CustomService.free(customServices());
        setServiceValue(CustomService.key(service, CustomService.PROTOCOL), protocol.configName());
        setServiceValue(CustomService.key(service, CustomService.NAME), name);
        return service;
    }

    /** Deletes a service with its key; the caller selects another one if it was in use. */
    public void removeCustomService(String service) {
        for (String value : CustomService.VALUES) {
            clearSecret(CustomService.key(service, value));
        }
    }

    /**
     * Turns the one OpenAI-compatible service of the older settings screens into an added service.
     *
     * <p>Nothing happens while it holds only what the mod ships with. The old values go back to that
     * as well, so that the same service is not added again the next time.
     */
    public void convertOpenAiCompatible(String name) {
        boolean selected = provider != null
                && TranslationProviderCatalog.OPENAI_COMPATIBLE.equalsIgnoreCase(provider.trim());
        String[] old = OnlineProviderConfig.llmEditorKeys(TranslationProviderCatalog.OPENAI_COMPATIBLE);
        Map<String, String> shipped = OnlineProviderConfig.from(null).serviceValues();
        boolean configured = selected;
        for (String key : old) {
            configured |= !serviceValue(key).trim().equals(shipped.get(key));
        }
        if (!configured) {
            return;
        }
        String service = addCustomService(CustomService.Protocol.OPENAI, name);
        convertedService = service;
        String[] added = OnlineProviderConfig.llmEditorKeys(service);
        for (int index = 0; index < old.length; index++) {
            setServiceValue(added[index], serviceValue(old[index]));
            setServiceValue(old[index], shipped.get(old[index]));
        }
        if (selected) {
            selectService(service);
        }
    }

    /**
     * What to use when the offline engine fails, which no screen lets a player choose: the service
     * {@code configured} was turned into, or the default when the player deleted it.
     */
    String fallbackAfterEdits(String configured) {
        String service = convertedService != null
                && TranslationProviderCatalog.OPENAI_COMPATIBLE.equalsIgnoreCase(configured)
                ? convertedService : configured;
        return CustomService.isId(service) && !customServices().contains(service.toLowerCase(Locale.ROOT))
                ? "libretranslate" : service;
    }

    /** The built-in provider whose protocol the selected service speaks. */
    public String providerProtocol() {
        return CustomService.isId(provider) ? customProtocol(provider).provider() : provider;
    }

    /** The provider id, or the name the player gave the selected service. */
    public String providerLabel() {
        String name = CustomService.isId(provider) ? customValue(provider, CustomService.NAME).trim() : "";
        return name.isEmpty() ? provider : name;
    }

    /** Changes whenever the service or one of its fields does, which outdates a connection test. */
    public int serviceRevision() {
        return serviceRevision;
    }

    public void setTargetLanguage(String language) {
        targetLanguage = TargetLanguage.canonicalize(language);
    }

    public void setOutgoingTargetLanguage(String language) {
        outgoingTargetLanguage = TargetLanguage.canonicalize(language);
    }

    /** Selects a model returned by the endpoint's catalog without touching endpoint or key. */
    public void setLlmModel(String model) {
        llmModel = model;
    }

    /** Applies values returned by the separate LLM editor screen. */
    public void applyLlmSettings(String endpoint, String model, String apiKey) {
        llmEndpoint = endpoint;
        llmModel = model;
        llmApiKey = apiKey;
    }

    /** Replaces the selected provider's editor values from the config snapshot. */
    public void loadLlmSettings(String endpoint, String apiKey, String model) {
        llmEndpoint = endpoint;
        llmApiKey = apiKey;
        llmModel = model;
    }

    public void setEndpointText(String value) { endpointText = nonNull(value); }
    public void setBlockedKeywords(String value) { blockedKeywords = nonNull(value); }
    public void setDisabledKinds(String value) { disabledKinds = nonNull(value); }
    public void setCustomPromptText(String value) { customPromptText = nonNull(value); }

    /** The custom prompt as real text, for an editor with several lines. */
    public String customPrompt() {
        return TranslationPrompt.fromEditorText(customPromptText).replace("\r\n", "\n").replace('\r', '\n');
    }

    public void setCustomPrompt(String value) {
        customPromptText = TranslationPrompt.toEditorText(nonNull(value));
    }

    /** Copies all four text widgets into the draft immediately before building a saved config. */
    public void syncTextFields(String endpointValue, String blockedValue, String disabledValue,
            String promptValue) {
        setEndpointText(endpointValue);
        setBlockedKeywords(blockedValue);
        setDisabledKinds(disabledValue);
        setCustomPromptText(promptValue);
    }

    /** The prompt value Save writes after applying the editor's length clamp. */
    public String customPromptForSave() {
        return TranslationPrompt.clampEditorText(customPromptText);
    }

    public boolean isOfflineProvider() {
        return "offline".equalsIgnoreCase(provider);
    }

    public boolean usesLlmProvider() {
        return TranslationProviderCatalog.usesLlmEditor(provider);
    }

    public boolean isLibreTranslateProvider() {
        return "libretranslate".equalsIgnoreCase(provider);
    }

    /** The HUD detail buttons are editable only while the indicator itself is on. */
    public boolean hudDetailsEnabled() {
        return hudIndicator;
    }

    /** The outgoing target can only change while outgoing translation is enabled. */
    public boolean outgoingTargetEnabled() {
        return translateOutgoing;
    }

    public HudIndicatorSettings hudIndicatorSettings() {
        return new HudIndicatorSettings(hudIndicator, hudIndicatorCorner,
                hudIndicatorSize, hudIndicatorMargin, hudIndicatorColor,
                hudIndicatorContent, hudIndicatorVisibility,
                hudIndicatorOffsetX, hudIndicatorOffsetY, hudChatMarks);
    }

    /** X of the indicator's top-left corner on a previewed screen of {@code previewWidth}. */
    public int hudAnchorX(int previewWidth) {
        return hudIndicatorCorner != null && hudIndicatorCorner.isRight()
                ? previewWidth - hudIndicatorMargin - hudIndicatorSize
                : hudIndicatorMargin;
    }

    /** Y of the indicator's top-left corner on a previewed screen of {@code previewHeight}. */
    public int hudAnchorY(int previewHeight) {
        return hudIndicatorCorner != null && hudIndicatorCorner.isBottom()
                ? previewHeight - hudIndicatorMargin - hudIndicatorSize
                : hudIndicatorMargin;
    }

    /** Left edge of the indicator in a window of the given width, kept on screen like the game does. */
    public int hudLeft(int screenWidth) {
        return Math.max(0, Math.min(screenWidth - hudIndicatorSize,
                hudAnchorX(screenWidth) + hudIndicatorOffsetX));
    }

    /** Top edge of the indicator. See {@link #hudLeft(int)}. */
    public int hudTop(int screenHeight) {
        return Math.max(0, Math.min(screenHeight - hudIndicatorSize,
                hudAnchorY(screenHeight) + hudIndicatorOffsetY));
    }

    /** Moves the indicator into a corner and drops whatever a drag had added to its position. */
    public void snapHudToCorner(HudIndicatorCorner corner) {
        hudIndicatorCorner = corner;
        hudIndicatorOffsetX = 0;
        hudIndicatorOffsetY = 0;
    }

    /**
     * Places the indicator's top left pixel in a window of the given size.
     *
     * <p>It hugs whichever corner is nearest. An offset is limited, so with a fixed corner the far
     * side of a wide window could not be reached, and the indicator would drift when the window is
     * resized.
     */
    public void placeHud(int left, int top, int screenWidth, int screenHeight) {
        int x = Math.max(0, Math.min(screenWidth - hudIndicatorSize, left));
        int y = Math.max(0, Math.min(screenHeight - hudIndicatorSize, top));
        boolean right = x * 2 + hudIndicatorSize > screenWidth;
        boolean bottom = y * 2 + hudIndicatorSize > screenHeight;
        hudIndicatorCorner = bottom
                ? (right ? HudIndicatorCorner.BOTTOM_RIGHT : HudIndicatorCorner.BOTTOM_LEFT)
                : (right ? HudIndicatorCorner.TOP_RIGHT : HudIndicatorCorner.TOP_LEFT);
        hudIndicatorOffsetX = boundedOffset(x - hudAnchorX(screenWidth));
        hudIndicatorOffsetY = boundedOffset(y - hudAnchorY(screenHeight));
    }

    private static int boundedOffset(int value) {
        return Math.max(HudIndicatorSettings.MIN_OFFSET, Math.min(HudIndicatorSettings.MAX_OFFSET, value));
    }

    public void beginHudDrag(double mouseX, double mouseY) {
        hudDragging = true;
        hudDragLastX = mouseX;
        hudDragLastY = mouseY;
    }

    /**
     * Moves the drag offset by the pointer delta in preview coordinates, clamping each axis so
     * the indicator stays inside the previewed screen instead of leaving a dead zone.
     */
    public boolean dragHudTo(double mouseX, double mouseY, double scale,
            int anchorX, int anchorY, int previewWidth, int previewHeight) {
        if (!hudDragging) {
            return false;
        }
        if (scale <= 0.0D) {
            return false;
        }
        hudIndicatorOffsetX = HudPreviewGeometry.clampOffset(hudIndicatorOffsetX
                + (int) Math.round((mouseX - hudDragLastX) / scale),
                anchorX, previewWidth, hudIndicatorSize);
        hudIndicatorOffsetY = HudPreviewGeometry.clampOffset(hudIndicatorOffsetY
                + (int) Math.round((mouseY - hudDragLastY) / scale),
                anchorY, previewHeight, hudIndicatorSize);
        hudDragLastX = mouseX;
        hudDragLastY = mouseY;
        return true;
    }

    public boolean endHudDrag() {
        if (!hudDragging) {
            return false;
        }
        hudDragging = false;
        return true;
    }

    /** Drops an in-progress drag without changing the offsets, as a resize rebuild does. */
    public void cancelHudDrag() {
        hudDragging = false;
    }
}
