package org.universaltranslator.core.ui;

import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.SettingsSelectionList;
import org.universaltranslator.core.TranslationProviderCatalog;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.UiLimits;
import org.universaltranslator.core.provider.CustomService;
import org.universaltranslator.core.provider.OfflineModelFiles;
import org.universaltranslator.core.provider.ServiceField;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The engine page: the service in use on top, what can be set for it below, and sub-pages to choose
 * or add another service and to choose a model.
 *
 * <p>Only settings the chosen service reads are offered. A translation service takes neither a
 * quality mode nor a prompt nor batches, and the offline engine none of the speed settings either.
 */
final class EnginePage {
    static final String SERVICE = "service";
    static final String TEST = "test";
    static final String SEARCH = "model-search";
    static final String PROMPT = "prompt";
    private static final String QUALITY = "quality";
    private static final String ENGINE = SettingsPages.SCREEN + "engine.";
    private static final String FIELD = SettingsPages.SCREEN + "field.";

    private static final String CUSTOM = ENGINE + "custom.";
    private static final String OFFLINE = ENGINE + "offline.";
    private static final String OFFLINE_ID = "offline";
    /** The rows of an added service; which one they edit depends on the selected service. */
    private static final String CUSTOM_NAME = "custom-name";
    private static final String CUSTOM_ENDPOINT = "custom-endpoint";
    private static final String CUSTOM_KEY = "custom-key";
    private static final String CUSTOM_MODEL = "custom-model";

    private enum View { SETTINGS, SERVICES, ADD, MODELS }

    private enum Section { CONNECTION, STYLE, PROMPT }

    private final SettingsPages pages;
    private final SettingsDraft draft;
    private final SettingsPages.Host host;
    private final List<UiField> fields = new ArrayList<UiField>();
    private final Map<String, List<UiRow>> serviceRows = new HashMap<String, List<UiRow>>();
    private final List<UiRow> custom;
    private final OfflineModelFiles files;
    private final List<UiRow> pinned;
    private final List<UiRow> offline;
    private final UiRow test;
    private final UiRow delete;
    private final List<UiRow> style;
    private final List<UiRow> prompt;
    /** The services that come with the mod; {@link #serviceCards()} adds the others. */
    private final List<UiRow> services;
    private final UiRow add;
    private final List<UiRow> protocols;
    private final UiRow back;
    private final UiRow search;

    private View view = View.SETTINGS;
    private Section section = Section.CONNECTION;
    /** The service that was selected before the current one; it returns when that is deleted. */
    private String previous = "";
    private List<UiRow> cards;
    private int cardsRevision;

    /** Asked before something is deleted; null while nothing is. */
    private UiDialog question;
    /** Why the model could not be deleted the last time, or empty. */
    private String notDeleted = "";

    private boolean testing;
    private String testAnswer = "";
    private boolean testFailed;
    /** {@link SettingsDraft#serviceRevision()} the answer belongs to. */
    private int testedRevision = -1;

    private List<String> models = Collections.emptyList();
    private boolean fetching;
    private String fetchProblem = "";
    /** Counts the requests for a model list, so that only the latest answer is used. */
    private int fetchRun;
    private String wanted = "";
    private List<UiRow> modelRows;

    /** Kept while the built-in prompt is selected, so switching back brings the text back. */
    private String setAside = "";
    private boolean ownPrompt;

    EnginePage(SettingsPages pages, SettingsDraft draft, SettingsPages.Host host) {
        this.pages = pages;
        this.draft = draft;
        this.host = host;
        this.ownPrompt = !draft.customPrompt().isEmpty();
        this.files = host.offlineModels();
        draft.convertOpenAiCompatible(tr(CUSTOM + "converted"));
        for (String provider : TranslationProviderCatalog.values()) {
            if (TranslationProviderCatalog.OPENAI_COMPATIBLE.equals(provider)) {
                // An added service does the same, and there can be several of them.
                continue;
            }
            List<UiRow> rows = new ArrayList<UiRow>();
            for (ServiceField field : ServiceField.of(provider)) {
                rows.add(fieldRow(field));
            }
            serviceRows.put(provider, rows);
        }
        this.custom = custom();
        this.pinned = pinned();
        this.offline = offline();
        this.test = UiRow.action(TEST, tr(ENGINE + "test"), this::startTest).enabledWhen(() -> !testing)
                .block(new EngineBlocks.Test(this::testText, this::testTone));
        this.delete = UiRow.action("custom-delete", tr(CUSTOM + "delete"), this::askToDeleteService);
        this.style = style();
        this.prompt = prompt();
        this.services = services();
        this.add = pages.track("custom-services", UiRow.action("service-add", tr(CUSTOM + "add"),
                () -> view = View.ADD).columns(3).block(new EngineBlocks.Entry(() -> false)),
                draft::customServiceValues);
        this.protocols = protocols();
        this.back = UiRow.action("engine-back", tr(SettingsPages.SCREEN + "llm.select_back"), this::leave).pinned();
        this.search = UiRow.text(SEARCH, tr(ENGINE + "models_title"), () -> wanted)
                .hint(tr(ENGINE + "model_search")).pinned()
                .button(tr(ENGINE + "refresh"), () -> !fetching, this::fetchModels);
        fields.add(new UiField(SEARCH, search.label, UiField.Kind.LINE, UiLimits.MODEL_ID_MAX_CHARS,
                () -> wanted, this::search));
    }

    UiPage page() {
        return pages.page(SettingsPages.PAGE_ENGINE, this::rows).headedBy(new Header())
                .views(() -> view + "/" + section, this::leave).asking(() -> question);
    }

    List<UiField> fields() {
        return fields;
    }

    /** Label of the first value the chosen service cannot do without, or null when none is absent. */
    String missingField() {
        for (UiRow row : connection()) {
            if (row.missing.getAsBoolean()) {
                return row.label;
            }
        }
        return null;
    }

    /** The fields of the selected service. */
    private List<UiRow> connection() {
        List<UiRow> rows = CustomService.isId(draft.provider()) ? custom : serviceRows.get(provider());
        return rows == null ? Collections.<UiRow>emptyList() : rows;
    }

    private List<UiRow> rows() {
        List<UiRow> rows = new ArrayList<UiRow>();
        if (view == View.SERVICES) {
            rows.add(back);
            rows.addAll(serviceCards());
            return rows;
        }
        if (view == View.ADD) {
            rows.add(back);
            rows.addAll(protocols);
            return rows;
        }
        if (view == View.MODELS) {
            rows.add(back);
            rows.add(search);
            rows.addAll(modelRows());
            return rows;
        }
        rows.addAll(pinned);
        if (section == Section.STYLE) {
            rows.addAll(style);
        } else if (section == Section.PROMPT) {
            rows.addAll(prompt);
        } else if (draft.isOfflineProvider()) {
            rows.addAll(offline);
        } else {
            rows.addAll(connection());
            rows.add(test);
            if (CustomService.isId(draft.provider())) {
                rows.add(delete);
            }
        }
        return rows;
    }

    private String provider() {
        return draft.provider() == null ? "" : draft.provider().trim().toLowerCase(Locale.ROOT);
    }

    /** @return false when the main view is on show already */
    private boolean leave() {
        if (question != null) {
            question = null;
            return true;
        }
        boolean away = view != View.SETTINGS;
        view = view == View.ADD ? View.SERVICES : View.SETTINGS;
        return away;
    }

    private void ask(String logo, String title, String text, Runnable delete) {
        question = new UiDialog(logo, title, text, tr("gui.cancel"), tr(ENGINE + "delete"), delete);
    }

    // ------------------------------------------------------------------ the service and its sections

    private List<UiRow> pinned() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(pages.track("provider", UiRow.action(SERVICE, pages.label(SettingsPages.OPTION + "provider"),
                () -> view = View.SERVICES).value(this::serviceName).pinned(), draft::provider));
        rows.add(UiRow.info("privacy", this::privacy).pinned());
        rows.add(sections("sections-model", TranslationProviderCatalog::usesPrompt,
                new String[] {tr(ENGINE + "tab.connection"), tr(ENGINE + "tab.style"), tr(ENGINE + "tab.prompt")}));
        rows.add(sections("sections-service",
                provider -> !draft.isOfflineProvider() && !TranslationProviderCatalog.usesPrompt(provider),
                new String[] {tr(ENGINE + "tab.connection"), tr(ENGINE + "tab.speed")}));
        return rows;
    }

    private UiRow sections(String id, Predicate<String> offered, String[] names) {
        return UiRow.choice(id, tr(ENGINE + "sections"), names, () -> section.ordinal(),
                index -> section = Section.values()[index]).pinned()
                .visibleWhen(() -> offered.test(draft.provider()));
    }

    private String serviceName() {
        return CustomService.isId(draft.provider()) ? customName(provider())
                : host.optionName(SettingsSelectionList.Kind.PROVIDER, draft.provider());
    }

    private String privacy() {
        return tr(ENGINE + (draft.isOfflineProvider() ? "privacy_local" : "privacy_online"));
    }

    private boolean tested() {
        return testedRevision == draft.serviceRevision();
    }

    private String state() {
        if (draft.isOfflineProvider()) {
            return offlineReady() ? tr(ENGINE + "status.local") : tr(OFFLINE + "needed");
        }
        String missing = missingField();
        if (missing != null) {
            return tr(ENGINE + "status.missing", missing);
        }
        if (testing) {
            return tr(ENGINE + "testing");
        }
        return !tested() ? tr(ENGINE + "test_ok_config")
                : tr(ENGINE + (testFailed ? "status.failed" : "status.ok"));
    }

    private UiTone stateTone() {
        if (draft.isOfflineProvider()) {
            return offlineReady() ? UiTone.SUCCESS : UiTone.WARNING;
        }
        if (missingField() != null) {
            return UiTone.WARNING;
        }
        return testing || !tested() ? UiTone.MUTED : testFailed ? UiTone.ERROR : UiTone.SUCCESS;
    }

    // ------------------------------------------------------------------ connection

    private UiRow fieldRow(final ServiceField field) {
        final String key = field.key();
        final String label = field.vendorName() != null ? field.vendorName() : tr(FIELD + field.labelKey());
        Supplier<Object> state = () -> draft.serviceValue(key);
        if (field.kind() == ServiceField.Kind.CHOICE) {
            final String[] options = field.options();
            String[] names = new String[options.length];
            for (int index = 0; index < options.length; index++) {
                names[index] = optionName(options[index]);
            }
            return pages.track(key, UiRow.choice(key, label, names,
                    () -> Arrays.asList(options).indexOf(draft.serviceValue(key).trim()),
                    index -> draft.setServiceValue(key, options[index]))
                    .value(() -> draft.serviceValue(key)), state);
        }
        String needed = tr(FIELD + "needed");
        String optional = tr(FIELD + "optional");
        return pages.track(key, textRow(key, () -> key, label, field.kind(), field.maxLength(), field::required,
                () -> field.required() ? needed : optional), state);
    }

    /**
     * A text box for one value of a service.
     *
     * @param key   where the value is stored, which may change while the row stays
     * @param empty what the box shows while there is no value
     */
    private UiRow textRow(final String id, final Supplier<String> key, String label, ServiceField.Kind kind,
            int maxLength, final BooleanSupplier required, final Supplier<String> empty) {
        final BooleanSupplier filled = () -> !draft.serviceValue(key.get()).trim().isEmpty();
        final BooleanSupplier missing = () -> required.getAsBoolean() && !filled.getAsBoolean();
        if (kind == ServiceField.Kind.SECRET) {
            final String saved = tr(FIELD + "saved");
            fields.add(new UiField(id, label, UiField.Kind.SECRET, maxLength,
                    () -> draft.typedSecret(key.get()), value -> draft.setTypedSecret(key.get(), value)));
            return UiRow.text(id, label, () -> draft.typedSecret(key.get())).secret()
                    .placeholder(() -> filled.getAsBoolean() ? saved : empty.get()).missingWhen(missing)
                    .button(tr(ENGINE + "clear"), filled, () -> {
                        draft.clearSecret(key.get());
                        host.refreshField(id);
                    });
        }
        fields.add(new UiField(id, label, UiField.Kind.LINE, maxLength,
                () -> draft.serviceValue(key.get()), value -> draft.setServiceValue(key.get(), value)));
        UiRow row = UiRow.text(id, label, () -> draft.serviceValue(key.get())).placeholder(empty)
                .missingWhen(missing);
        if (kind == ServiceField.Kind.MODEL) {
            row.button(tr(ENGINE + "choose"), () -> true, this::openModels);
        }
        return row;
    }

    /** DeepL's speed variants have names of their own; every other option is a technical term. */
    private String optionName(String option) {
        if (option.isEmpty()) {
            return tr(FIELD + "tier_auto");
        }
        if ("latency_optimized".equals(option)) {
            return tr(SettingsPages.VALUE + "quality.fast");
        }
        return "quality_optimized".equals(option) ? tr(SettingsPages.VALUE + "quality.high") : option;
    }

    private List<UiRow> offline() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(pages.track("offline-model", UiRow.info("offline-models",
                SettingsPages.constant(pages.label(SettingsPages.OPTION + "model"))), draft::offlineModel));
        for (OfflineModel model : OfflineModel.values()) {
            rows.add(modelCard(model));
        }
        rows.add(UiRow.info("offline-problem", this::offlineProblem)
                .visibleWhen(() -> !offlineProblem().isEmpty()));
        rows.add(pages.toggle("download", ENGINE + "download",
                draft::offlineAutoDownload, draft::toggleOfflineAutoDownload).columns(2));
        rows.add(pages.toggle("fallback", ENGINE + "fallback",
                draft::apiFallback, draft::toggleApiFallback).columns(2));
        rows.add(UiRow.action("offline-folder", tr(OFFLINE + "folder"), () -> {
            try {
                host.openFolder(files.folder());
            } catch (IOException notCreated) {
                // Nothing can be stored there either; the next download says why.
            }
        }));
        return rows;
    }

    // ------------------------------------------------------------------ the offline models on disk

    /** What the first button of a model does. */
    private enum Act {
        NONE(""), DOWNLOAD("get"), RESUME("resume"), STOP("stop"), DELETE("");

        private final String caption;

        Act(String caption) {
            this.caption = caption;
        }
    }

    private Act act(OfflineModel model) {
        switch (files.state(model)) {
            case ABSENT:
                return Act.DOWNLOAD;
            case PARTIAL:
                return Act.RESUME;
            case DOWNLOADING:
                return files.stopping(model) ? Act.NONE : Act.STOP;
            default:
                return Act.DELETE;
        }
    }

    /** Pressing the card chooses the model; its buttons download and delete it. */
    private UiRow modelCard(final OfflineModel model) {
        final String delete = tr(ENGINE + "delete");
        final String description = tr(ENGINE + "model_" + model.configName());
        final Map<Act, String> captions = new EnumMap<Act, String>(Act.class);
        for (Act act : Act.values()) {
            captions.put(act, act.caption.isEmpty() ? act == Act.DELETE ? delete : "" : tr(OFFLINE + act.caption));
        }
        return UiRow.action("offline-model-" + model.configName(), model.displayName(),
                () -> draft.setOfflineModel(model)).value(() -> modelState(model)).columns(2)
                .button(() -> captions.get(act(model)), () -> act(model) != Act.NONE, () -> run(act(model), model))
                .button(delete, () -> files.state(model) == OfflineModelFiles.State.PARTIAL
                        && !host.offlineModelInUse(model), () -> run(Act.DELETE, model))
                .block(new EngineBlocks.Model(() -> draft.offlineModel() == model,
                        () -> arriving(model) ? transferDetails(files.bytesPerSecond(model), files.bytes(model),
                                model.expectedBytes()) : description, () -> modelState(model),
                        () -> files.state(model) == OfflineModelFiles.State.DOWNLOADING ? percent(model) : -1));
    }

    private void run(Act act, final OfflineModel model) {
        notDeleted = "";
        if (act == Act.STOP) {
            files.cancel(model);
        } else if (act != Act.DELETE) {
            files.download(model);
        } else if (host.offlineModelInUse(model)) {
            notDeleted = tr(OFFLINE + "in_use", model.displayName());
        } else {
            ask(OFFLINE_ID, tr(OFFLINE + "delete_title", model.displayName()),
                    tr(OFFLINE + "delete_text", size(files.bytes(model))),
                    () -> notDeleted = files.delete(model) ? "" : tr(OFFLINE + "delete_failed", model.displayName()));
        }
    }

    private int percent(OfflineModel model) {
        return (int) Math.min(100L, files.bytes(model) * 100L / model.expectedBytes());
    }

    private String modelState(OfflineModel model) {
        switch (files.state(model)) {
            case ABSENT:
                return tr(OFFLINE + "absent");
            case PARTIAL:
                return tr(OFFLINE + "partial", percent(model) + "%");
            case DOWNLOADING:
                if (files.stopping(model)) {
                    return tr(OFFLINE + "stopping");
                }
                return files.bytes(model) >= model.expectedBytes() ? tr(OFFLINE + "checking")
                        : tr(OFFLINE + "downloading", percent(model) + "%");
            default:
                return tr(OFFLINE + "installed");
        }
    }

    /** Whether more of the model is still to come, and not only its check. */
    private boolean arriving(OfflineModel model) {
        return files.state(model) == OfflineModelFiles.State.DOWNLOADING && !files.stopping(model)
                && files.bytes(model) < model.expectedBytes();
    }

    /**
     * The speed first, because a narrow card cuts the end off.
     *
     * @param speed bytes per second, or negative while that is not known
     */
    static String transferDetails(long speed, long done, long total) {
        String amount = size(done) + " / " + size(total);
        if (speed < 0L) {
            return amount;
        }
        return (speed < 1_000_000L ? speed / 1_000L + " KB/s"
                : String.format(Locale.ROOT, "%.1f MB/s", Double.valueOf(speed / 1.0E6D))) + " \u00B7 " + amount;
    }

    private static String size(long bytes) {
        return bytes < 1_000_000_000L ? bytes / 1_000_000L + " MB"
                : String.format(Locale.ROOT, "%.1f GB", Double.valueOf(bytes / 1.0E9D));
    }

    private String offlineProblem() {
        if (!notDeleted.isEmpty()) {
            return notDeleted;
        }
        for (OfflineModel model : OfflineModel.values()) {
            if (!files.failure(model).isEmpty()) {
                return tr(OFFLINE + "download_failed", model.displayName(), files.failure(model));
            }
        }
        return "";
    }

    /** Whether the chosen model is there or will be downloaded when it is needed. */
    private boolean offlineReady() {
        return draft.offlineAutoDownload()
                || files.state(draft.offlineModel()) == OfflineModelFiles.State.INSTALLED;
    }

    // ------------------------------------------------------------------ a service the player added

    private String customName(String service) {
        String name = draft.customValue(service, CustomService.NAME).trim();
        return name.isEmpty() ? tr(CUSTOM + "default", CustomService.number(service)) : name;
    }

    private CustomService.Protocol protocol() {
        return draft.customProtocol(provider());
    }

    /** Where a value of the selected service is stored; only asked while it is an added one. */
    private Supplier<String> customKey(final String value) {
        return () -> CustomService.key(provider(), value);
    }

    private List<UiRow> custom() {
        final CustomService.Protocol[] choices = CustomService.Protocol.values();
        String[] names = new String[choices.length];
        for (int index = 0; index < choices.length; index++) {
            names[index] = tr(CUSTOM + choices[index].configName());
        }
        final String needed = tr(FIELD + "needed");
        final String optional = tr(FIELD + "optional");
        final String official = tr(CUSTOM + "official");
        // Relays and programs on this computer have an address of their own and often need no key.
        final BooleanSupplier openAi = () -> protocol() == CustomService.Protocol.OPENAI;
        return Arrays.asList(
                textRow(CUSTOM_NAME, customKey(CustomService.NAME), tr(CUSTOM + "name"), ServiceField.Kind.TEXT,
                        CustomService.NAME_MAX_CHARS, () -> false, this::serviceName).columns(2),
                UiRow.choice("custom-protocol", tr(CUSTOM + "protocol"), names, () -> protocol().ordinal(),
                        index -> draft.setServiceValue(CustomService.key(provider(), CustomService.PROTOCOL),
                                choices[index].configName())).columns(2),
                textRow(CUSTOM_ENDPOINT, customKey(CustomService.ENDPOINT), tr(FIELD + "endpoint"),
                        ServiceField.Kind.TEXT, UiLimits.ENDPOINT_MAX_CHARS, openAi,
                        () -> openAi.getAsBoolean() ? "https://example.com/v1" : official),
                textRow(CUSTOM_KEY, customKey(CustomService.KEY), tr(FIELD + "key"), ServiceField.Kind.SECRET,
                        UiLimits.SECRET_MAX_CHARS, () -> !openAi.getAsBoolean(),
                        () -> openAi.getAsBoolean() ? optional : needed),
                textRow(CUSTOM_MODEL, customKey(CustomService.MODEL), tr(FIELD + "model"), ServiceField.Kind.MODEL,
                        UiLimits.MODEL_ID_MAX_CHARS, () -> true, () -> needed));
    }

    private List<UiRow> protocols() {
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(UiRow.info("custom-note", SettingsPages.constant(tr(CUSTOM + "note"))));
        for (final CustomService.Protocol protocol : CustomService.Protocol.values()) {
            String name = protocol.configName();
            rows.add(UiRow.action("custom-add-" + name, tr(CUSTOM + name), () -> choose(draft.addCustomService(protocol,
                    tr(CUSTOM + "default", CustomService.number(CustomService.free(draft.customServices()))))))
                    .block(new EngineBlocks.Entry(() -> false, name, tr(CUSTOM + name + "_info"))));
        }
        return rows;
    }

    private void askToDeleteService() {
        final String service = provider();
        ask(protocol().configName(), tr(CUSTOM + "delete_title", customName(service)), tr(CUSTOM + "delete_text"),
                () -> deleteService(service));
    }

    private void deleteService(String service) {
        draft.removeCustomService(service);
        boolean kept = CustomService.isId(previous) ? draft.customServices().contains(previous)
                : !previous.isEmpty();
        select(kept ? previous : OFFLINE_ID);
        previous = "";
        view = View.SERVICES;
    }

    private void startTest() {
        final int revision = draft.serviceRevision();
        testing = true;
        testedRevision = -1;
        host.testConnection((answer, failed) -> {
            testing = false;
            if (revision == draft.serviceRevision()) {
                testAnswer = answer;
                testFailed = failed.booleanValue();
                testedRevision = revision;
            }
        });
    }

    private String testText() {
        return testing ? tr(ENGINE + "testing") : tested() ? testAnswer : tr(ENGINE + "test_hint");
    }

    private UiTone testTone() {
        return testing || !tested() ? UiTone.MUTED : testFailed ? UiTone.ERROR : UiTone.SUCCESS;
    }

    // ------------------------------------------------------------------ quality, speed and prompt

    /** A prompt of one's own replaces the quality mode, unless it asks for it by name. */
    private boolean qualityUsed() {
        String own = draft.customPrompt();
        return own.trim().isEmpty() || own.contains("{mode}");
    }

    private List<UiRow> style() {
        final TranslationQuality[] qualities = TranslationQuality.values();
        String[] names = new String[qualities.length];
        String[] details = new String[qualities.length];
        for (int index = 0; index < qualities.length; index++) {
            names[index] = pages.named("quality.", qualities[index].configName());
            details[index] = tr(ENGINE + "quality_" + qualities[index].configName());
        }
        final String unused = tr(ENGINE + "quality_unused");
        final BooleanSupplier model = () -> TranslationProviderCatalog.usesPrompt(draft.provider());
        String caption = pages.label(SettingsPages.OPTION + "quality");
        UiRow quality = pages.track(QUALITY, UiRow.choice(QUALITY, caption, names,
                () -> SettingsPages.indexOf(qualities, draft.quality()),
                index -> draft.setQuality(qualities[index])), draft::quality)
                .block(new EngineBlocks.Cards(caption, details, true, () -> qualityUsed() ? "" : unused))
                .visibleWhen(model).enabledWhen(this::qualityUsed);
        UiRow workers = pages.numbers("workers", tr(ENGINE + "workers"), SettingsDraft.workerChoices(),
                draft::workers, draft::setWorkers).block(new EngineBlocks.Slider());
        UiRow batch = pages.numbers("batch-size", tr(ENGINE + "batch"), SettingsDraft.batchChoices(),
                draft::batchSize, draft::setBatchSize).block(new EngineBlocks.Slider()).visibleWhen(model);
        UiRow picture = UiRow.info("throughput", () -> tr(ENGINE + "throughput", draft.workers() * sentences()))
                .block(new EngineBlocks.Throughput(draft::workers, this::sentences));
        return Arrays.asList(quality, workers, batch, picture);
    }

    /** Sentences in one request; a translation service gets every sentence by itself. */
    private int sentences() {
        return TranslationProviderCatalog.usesPrompt(draft.provider()) ? draft.batchSize() : 1;
    }

    private List<UiRow> prompt() {
        BooleanSupplier builtIn = () -> !ownPrompt;
        String placeholder = tr(ENGINE + "prompt_placeholder");
        String[] insertNames = {tr(ENGINE + "prompt_target"), tr(ENGINE + "prompt_source"),
                tr(ENGINE + "prompt_kind"), tr(ENGINE + "prompt_mode")};
        UiRow editor = UiRow.text(PROMPT, tr(SettingsPages.SCREEN + "diagnostics.prompt"), draft::customPrompt)
                .hint(placeholder).multiline().visibleWhen(() -> ownPrompt)
                .block(new EngineBlocks.Prompt(tr(ENGINE + "prompt_insert"), insertNames, tr(ENGINE + "prompt_fixed"),
                        () -> draft.customPrompt().length(), UiLimits.PROMPT_MAX_CHARS,
                        text -> host.insertText(PROMPT, text)));
        fields.add(new UiField(PROMPT, editor.label, UiField.Kind.AREA, UiLimits.PROMPT_MAX_CHARS,
                draft::customPrompt, draft::setCustomPrompt));
        return Arrays.asList(
                UiRow.choice("prompt-source", tr(ENGINE + "prompt_use"),
                        new String[] {tr(ENGINE + "prompt_builtin"), tr(ENGINE + "prompt_own")},
                        () -> ownPrompt ? 1 : 0, index -> usePrompt(index == 1)),
                UiRow.info("prompt-builtin", SettingsPages.constant(tr(ENGINE + "prompt_builtin_note"))).visibleWhen(builtIn),
                UiRow.info("prompt-lost", SettingsPages.constant(tr(ENGINE + "prompt_lost")))
                        .visibleWhen(() -> !ownPrompt && !setAside.isEmpty()),
                pages.track(PROMPT, editor, draft::customPromptText));
    }

    private void usePrompt(boolean own) {
        if (own == ownPrompt) {
            return;
        }
        ownPrompt = own;
        String text = setAside;
        setAside = own ? "" : draft.customPrompt();
        draft.setCustomPrompt(own ? text : "");
        host.refreshField(PROMPT);
    }

    // ------------------------------------------------------------------ choosing a service

    private List<UiRow> services() {
        List<UiRow> local = new ArrayList<UiRow>();
        List<UiRow> ai = new ArrayList<UiRow>();
        List<UiRow> plain = new ArrayList<UiRow>();
        for (String id : TranslationProviderCatalog.values()) {
            if (TranslationProviderCatalog.OPENAI_COMPATIBLE.equals(id)) {
                continue;
            }
            UiRow row = serviceCard(id, host.optionName(SettingsSelectionList.Kind.PROVIDER, id), id);
            (OFFLINE_ID.equals(id) ? local : TranslationProviderCatalog.usesPrompt(id) ? ai : plain).add(row);
        }
        List<UiRow> rows = new ArrayList<UiRow>();
        rows.add(heading("local"));
        rows.addAll(local);
        rows.add(heading("ai"));
        rows.addAll(ai);
        rows.add(heading("service"));
        rows.addAll(plain);
        rows.add(heading("custom"));
        return rows;
    }

    private UiRow serviceCard(final String id, String name, String logo) {
        return UiRow.action("service-" + id, name, () -> choose(id)).columns(3)
                .block(new EngineBlocks.Entry(() -> id.equalsIgnoreCase(draft.provider()), logo, ""));
    }

    /** Every service that can be chosen, with the added ones and the way to add another at the end. */
    private List<UiRow> serviceCards() {
        if (cards == null || cardsRevision != draft.serviceRevision()) {
            cards = new ArrayList<UiRow>(services);
            List<String> added = draft.customServices();
            for (String id : added) {
                cards.add(serviceCard(id, customName(id), draft.customProtocol(id).configName()));
            }
            if (added.size() < CustomService.LIMIT) {
                cards.add(add);
            }
            cardsRevision = draft.serviceRevision();
        }
        return cards;
    }

    private UiRow heading(String group) {
        return UiRow.info("group-" + group, SettingsPages.constant(tr(ENGINE + "group." + group)));
    }

    private void choose(String provider) {
        if (!provider.equalsIgnoreCase(draft.provider())) {
            previous = provider();
            select(provider);
        }
        view = View.SETTINGS;
    }

    private void select(String provider) {
        draft.selectService(provider);
        section = Section.CONNECTION;
        if (CustomService.isId(provider)) {
            // The same boxes serve every added service.
            for (String box : Arrays.asList(CUSTOM_NAME, CUSTOM_ENDPOINT, CUSTOM_KEY, CUSTOM_MODEL)) {
                host.refreshField(box);
            }
        }
    }

    // ------------------------------------------------------------------ choosing a model

    private void openModels() {
        view = View.MODELS;
        search("");
        host.refreshField(SEARCH);
        fetchModels();
    }

    private void search(String text) {
        wanted = text == null ? "" : text;
        modelRows = null;
    }

    private void fetchModels() {
        final int run = ++fetchRun;
        fetching = true;
        models = Collections.emptyList();
        modelRows = null;
        host.fetchModels((found, problem) -> {
            if (run == fetchRun) {
                fetching = false;
                models = found;
                fetchProblem = problem;
                modelRows = null;
            }
        });
    }

    private String fetchState() {
        return fetching ? tr(SettingsPages.SCREEN + "llm.fetching")
                : fetchProblem.isEmpty() ? tr(ENGINE + "model_count", models.size()) : fetchProblem;
    }

    private List<UiRow> modelRows() {
        if (modelRows != null) {
            return modelRows;
        }
        List<UiRow> rows = new ArrayList<UiRow>();
        String typed = wanted.trim();
        rows.add(UiRow.info("model-state", this::fetchState));
        if (!typed.isEmpty() && !models.contains(typed)) {
            // Not every service lists all it offers.
            rows.add(modelRow(typed, tr(ENGINE + "model_use", typed)));
        }
        for (String name : models) {
            if (name.toLowerCase(Locale.ROOT).contains(typed.toLowerCase(Locale.ROOT))) {
                rows.add(modelRow(name, name));
            }
        }
        modelRows = rows;
        return rows;
    }

    private UiRow modelRow(final String name, String label) {
        return UiRow.action("model-" + name, label, () -> chooseModel(name))
                .block(new EngineBlocks.Entry(() -> name.equals(draft.serviceValue(modelKey()).trim())));
    }

    private String modelKey() {
        if (CustomService.isId(draft.provider())) {
            return CustomService.key(provider(), CustomService.MODEL);
        }
        for (ServiceField field : ServiceField.of(draft.provider())) {
            if (field.kind() == ServiceField.Kind.MODEL) {
                return field.key();
            }
        }
        return "";
    }

    private void chooseModel(String name) {
        draft.setServiceValue(modelKey(), name);
        host.refreshField(CustomService.isId(draft.provider()) ? CUSTOM_MODEL : modelKey());
        view = View.SETTINGS;
    }

    private String tr(String key, Object... arguments) {
        return host.translate(key, arguments);
    }

    // ------------------------------------------------------------------ the part that never scrolls

    private final class Header implements UiPageHeader {
        private static final int EDGE = 6;
        private static final int CARD = 32;
        private static final int TABS = 16;
        private static final int BAR = 22;
        private static final int ICON = 22;
        private static final int MIN_WIDTH = 200;
        /** What the rows below must keep. */
        private static final int MIN_ROWS = 60;

        @Override
        public int height(int width, int height) {
            int wantedHeight = view == View.MODELS ? BAR + UiPanelLayout.ROW_HEIGHT : view != View.SETTINGS ? BAR
                    : draft.isOfflineProvider() ? 4 + CARD + 4 : 4 + CARD + 4 + TABS + 2;
            return width < MIN_WIDTH || height - wantedHeight < MIN_ROWS ? 0 : wantedHeight;
        }

        @Override
        public void draw(UiPanel.Stage stage, UiRect area) {
            if (view != View.SETTINGS) {
                drawBar(stage, area);
                return;
            }
            drawCard(stage, new UiRect(area.left + EDGE, area.top + 4, area.right - EDGE, area.top + 4 + CARD));
            for (UiRow row : pinned) {
                if (row.kind == UiRow.Kind.CHOICE && row.visible.getAsBoolean()) {
                    drawTabs(stage, row, new UiRect(area.left + EDGE, area.bottom - TABS - 2,
                            area.right - EDGE, area.bottom - 2));
                }
            }
        }

        private void drawCard(UiPanel.Stage stage, UiRect card) {
            UiTheme theme = stage.theme;
            UiMetrics metrics = stage.metrics;
            stage.canvas.roundFill(card.left, card.top, card.right, card.bottom, 5, theme.control);
            String name = serviceName();
            int left = card.left + 7;
            boolean added = CustomService.isId(draft.provider());
            // A provider set by hand in the configuration file may be none of them.
            if (added || serviceRows.containsKey(provider())) {
                UiControls.logo(stage, added ? protocol().configName() : provider(), card.left + 5, card.top + 5, ICON);
                left = card.left + 5 + ICON + 7;
            }

            UiRow service = pinned.get(0);
            String change = tr(ENGINE + "change");
            int width = UiControls.buttonWidth(metrics, change, card.width() / 4) + 6;
            UiRect button = new UiRect(card.right - 6 - width, card.top + 8, card.right - 6, card.top + 24);
            stage.place(service, button);
            boolean focused = stage.focused(service.id);
            if (focused) {
                UiControls.ring(stage, new UiRect(button.left - 1, button.top - 1, button.right + 1,
                        button.bottom + 1), UiControls.RADIUS + 1, theme.control);
            }
            stage.canvas.roundFill(button.left, button.top, button.right, button.bottom, UiControls.RADIUS,
                    stage.over(button) ? theme.accentHover : theme.accent);
            String caption = UiText.ellipsize(metrics, change, width - 4);
            stage.canvas.text(caption, button.left + (width - metrics.width(caption) + 1) / 2, button.top + 4,
                    theme.onAccent);
            stage.click(button, service.action);

            int room = button.left - 6 - left;
            String state = state();
            int pill = Math.min(metrics.width(state) + 10, room / 2);
            String shown = UiText.ellipsize(metrics, name, room - pill - 6);
            stage.canvas.text(shown, left, card.top + 6, theme.text);
            int pillLeft = left + metrics.width(shown) + 6;
            stage.canvas.roundFill(pillLeft, card.top + 4, pillLeft + pill, card.top + 16, 5, theme.panel);
            stage.canvas.text(UiText.ellipsize(metrics, state, pill - 10), pillLeft + 5, card.top + 6,
                    theme.tone(stateTone()));
            stage.canvas.text(UiText.ellipsize(metrics, privacy(), room), left, card.top + 19, theme.textMuted);
        }

        private void drawTabs(UiPanel.Stage stage, final UiRow row, UiRect area) {
            UiTheme theme = stage.theme;
            int limit = area.width() / row.options.length;
            int left = area.left;
            stage.place(row, area);
            stage.canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, theme.border);
            for (int index = 0; index < row.options.length; index++) {
                final int option = index;
                int width = Math.min(limit, stage.metrics.width(row.options[index]) + 18);
                UiRect tab = new UiRect(left, area.top, left + width, area.bottom);
                boolean chosen = index == row.number.getAsInt();
                boolean over = stage.over(tab);
                UiRect shape = new UiRect(tab.left + 1, tab.top + 1, tab.right - 1, tab.bottom - 3);
                if (chosen && stage.focused(row.id)) {
                    UiControls.ring(stage, shape, UiControls.RADIUS, theme.panel);
                } else if (over && !chosen) {
                    stage.canvas.roundFill(shape.left, shape.top, shape.right, shape.bottom, UiControls.RADIUS,
                            theme.rowHover);
                }
                if (chosen) {
                    stage.canvas.fill(tab.left + 4, tab.bottom - 2, tab.right - 4, tab.bottom, theme.accent);
                }
                String name = UiText.ellipsize(stage.metrics, row.options[index], width - 6);
                stage.canvas.text(name, tab.left + (width - stage.metrics.width(name) + 1) / 2, tab.top + 3,
                        chosen || over ? theme.text : theme.textMuted);
                stage.click(tab, () -> row.change.accept(option));
                left += width;
            }
        }

        private String barTitle() {
            return tr(view == View.ADD ? CUSTOM + "add_title"
                    : ENGINE + (view == View.MODELS ? "models_title" : "services_title"));
        }

        private void drawBar(UiPanel.Stage stage, UiRect area) {
            UiTheme theme = stage.theme;
            int width = UiControls.buttonWidth(stage.metrics, back.label, area.width() / 3);
            UiRect button = new UiRect(area.left + EDGE + 2, area.top + 4, area.left + EDGE + 2 + width, area.top + 18);
            stage.place(back, button);
            UiControls.button(stage, button, back.label, true, stage.focused(back.id), back.action);
            stage.canvas.text(UiText.ellipsize(stage.metrics, barTitle(), area.right - EDGE - button.right - 8),
                    button.right + 8, area.top + 7, theme.text);
            if (view == View.MODELS) {
                stage.fieldLine(search, new UiRect(area.left + EDGE + 2, area.top + BAR + 1,
                        area.right - EDGE - 2, area.bottom - 4));
            }
            stage.canvas.fill(area.left, area.bottom - 1, area.right, area.bottom, theme.rowLine);
        }
    }
}
