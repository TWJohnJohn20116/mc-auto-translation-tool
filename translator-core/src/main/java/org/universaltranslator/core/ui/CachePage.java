package org.universaltranslator.core.ui;

import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.StoredTranslations;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationNotebook.Note;
import org.universaltranslator.core.UiTextKeys;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The cache page: a list of the stored translations and the one that is chosen in it.
 *
 * <p>Only the switch for the file belongs to the draft and waits for "save". What is done to a
 * translation happens at once, like in the game's own lists.
 */
final class CachePage {
    static final String TO_DISK = "cache";
    static final String CLEAR = "cache-clear";
    static final String TABS = "cache-tabs";
    static final String SEARCH = "cache-search";
    static final String LIST = "cache-list";
    static final String EDIT = "cache-edit";
    static final String SAVE = "cache-save";
    static final String AGAIN = "cache-again";
    static final String DELETE = "cache-delete";

    private static final String CACHE = SettingsPages.SCREEN + "cache.";
    private static final int RECENT = 0;
    private static final int EDITED = 2;
    private static final int QUERY_CHARS = 100;
    private static final int TRANSLATION_CHARS = 4_000;
    /** Choices offered where the list is a drop-down one, which measures all of them. */
    private static final int MAXIMUM_OPTIONS = 200;
    /** The game keeps translating behind the screen; the list need not follow every sentence. */
    private static final long REFRESH_MILLIS = 700L;

    private final SettingsPages pages;
    private final SettingsDraft draft;
    private final SettingsPages.Host host;
    private final List<UiRow> rows;
    private final List<UiField> fields = new ArrayList<UiField>(2);
    private final Map<TextKind, String> kindNames = new EnumMap<TextKind, String>(TextKind.class);
    private final UiRow list;
    final String originalCaption;
    final String translationCaption;
    final String unknown;
    final String unknownHint;
    final String editedTag;
    private final String askingCaption;
    private final String againCaption;

    private int tab = RECENT;
    private String query = "";
    /** Everything there is, and what of it the tab and the search leave over. */
    private List<Note> notes = Collections.emptyList();
    private List<Note> shown = Collections.emptyList();
    private int editedCount;
    private long bytes = -1L;
    private int saved = -1;
    private boolean ready;
    private boolean stale = true;
    private long revision;
    private long readAt;

    private int selected = -1;
    private String selectedId = "";
    private int first;
    private int visible = 1;
    /** The note whose translation was last put into the box. */
    private Note inBox;
    /** What was typed but not stored, by the id of its note. */
    private final Map<String, String> typed = new HashMap<String, String>();

    /** The request for a new translation, or null. */
    private CompletableFuture<Boolean> asking;
    private String askedId = "";
    /** The note whose request failed, or empty. */
    private String failedId = "";
    private UiDialog question;

    CachePage(SettingsPages pages, SettingsDraft draft, SettingsPages.Host host) {
        this.pages = pages;
        this.draft = draft;
        this.host = host;
        this.originalCaption = tr("original");
        this.translationCaption = tr("translation");
        this.unknown = tr("unknown");
        this.unknownHint = tr("unknown_hint");
        this.editedTag = tr("edited");
        this.askingCaption = tr("asking");
        this.againCaption = tr("again");
        for (ScopeCards.Area area : ScopeCards.Area.values()) {
            for (TextKind kind : area.kinds) {
                // Many texts of the game itself are of no particular kind; a name would mislead there.
                if (kind != TextKind.OTHER) {
                    kindNames.put(kind, host.translate(SettingsPages.SCREEN + "scopes.area."
                            + area.id.replace('-', '_')));
                }
            }
        }
        this.list = UiRow.choice(LIST, tr("list"), new String[0], () -> selected, this::select)
                .value(() -> current() == null ? "" : oneLine(current().translation)).visibleWhen(this::hasNote);
        this.rows = rows();
        fields.add(new UiField(SEARCH, tr("search"), UiField.Kind.LINE, QUERY_CHARS, () -> query, this::search));
        fields.add(new UiField(EDIT, translationCaption, UiField.Kind.AREA, TRANSLATION_CHARS, this::text,
                this::type));
    }

    UiPage page() {
        final String memoryOnly = tr("memory_only");
        return pages.page("cache", () -> {
            refresh();
            return rows;
        }).note(() -> draft.diskCache() ? "" : memoryOnly)
                .views(() -> "", this::leave).asking(() -> question).arrangedBy(new CachePageLayout(this));
    }

    List<UiField> fields() {
        return fields;
    }

    private List<UiRow> rows() {
        String searchCaption = tr("search");
        return Arrays.asList(
                pages.toggle(TO_DISK, CACHE + "save_to_disk", draft::diskCache, draft::toggleDiskCache).columns(2),
                UiRow.action(CLEAR, tr("clear"), this::askToClear).columns(2)
                        .enabledWhen(() -> !notes.isEmpty() && asking == null),
                UiRow.choice(TABS, host.translate(SettingsPages.SCREEN + "engine.sections"),
                        new String[] {tr("tab_recent"), tr("tab_all"), tr("tab_edited")}, () -> tab, this::show),
                UiRow.text(SEARCH, searchCaption, () -> query).placeholder(SettingsPages.constant(searchCaption)),
                list,
                UiRow.info("cache-original", this::originalText),
                UiRow.text(EDIT, translationCaption, this::text).multiline().visibleWhen(this::hasNote)
                        .placeholder(SettingsPages.constant("")).block(new CachePageLayout.Editor(this)),
                UiRow.action(SAVE, tr("save"), this::save).columns(3).visibleWhen(this::hasNote)
                        .enabledWhen(this::canSave),
                UiRow.action(AGAIN, againCaption, this::translateAgain).columns(3).visibleWhen(this::hasNote)
                        .enabledWhen(() -> asking == null && hasNote()
                                && host.translations().canTranslateAgain(current())),
                UiRow.action(DELETE, host.translate(SettingsPages.SCREEN + "engine.delete"), this::delete).columns(3)
                        .visibleWhen(this::hasNote).enabledWhen(() -> asking == null));
    }

    // ------------------------------------------------------------------ what is on show

    private void refresh() {
        if (asking != null) {
            if (!asking.isDone()) {
                // The note is away until the answer is there, and must not vanish from the list.
                return;
            }
            boolean replaced = !asking.isCompletedExceptionally() && asking.join();
            if (replaced) {
                typed.remove(askedId);
            } else {
                failedId = askedId;
            }
            asking = null;
            inBox = null;
            stale = true;
        }
        StoredTranslations stored = host.translations();
        long now = System.currentTimeMillis();
        if (!stale && (stored.revision() == revision || Math.abs(now - readAt) < REFRESH_MILLIS)) {
            return;
        }
        ready = stored.isReady();
        stale = !ready;
        revision = stored.revision();
        readAt = now;
        notes = stored.notes();
        bytes = stored.bytes();
        saved = stored.savedPercent();
        editedCount = 0;
        for (Note note : notes) {
            editedCount += note.edited ? 1 : 0;
        }
        filter();
    }

    private void filter() {
        String wanted = query.trim().toLowerCase(Locale.ROOT);
        List<Note> matching = new ArrayList<Note>();
        for (Note note : notes) {
            if ((tab == RECENT ? note.recent : tab != EDITED || note.edited)
                    && (wanted.isEmpty() || contains(note.original, wanted) || contains(note.translation, wanted))) {
                matching.add(note);
            }
        }
        // A new sentence goes to the top; whoever has scrolled down keeps looking at the same ones.
        String top = first > 0 && first < shown.size() ? shown.get(first).id : null;
        shown = matching;
        if (top != null) {
            int moved = indexOf(top);
            first = moved < 0 ? first : moved;
        }
        int found = indexOf(selectedId);
        selected = found >= 0 ? found : Math.min(Math.max(0, selected), shown.size() - 1);
        selectedId = selected < 0 ? "" : shown.get(selected).id;
        String[] options = new String[Math.min(MAXIMUM_OPTIONS, shown.size())];
        for (int index = 0; index < options.length; index++) {
            options[index] = oneLine(shown.get(index).translation);
        }
        list.options = options;
        fillBox();
    }

    /** Leaves the box alone while it shows what it should, because its cursor would be lost. */
    private void fillBox() {
        Note note = current();
        if (note != null && (inBox == null || !inBox.id.equals(note.id)
                || !inBox.translation.equals(note.translation))) {
            host.refreshField(EDIT);
        }
        inBox = note;
    }

    private static boolean contains(String text, String wanted) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(wanted);
    }

    private int indexOf(String id) {
        for (int index = 0; index < shown.size(); index++) {
            if (shown.get(index).id.equals(id)) {
                return index;
            }
        }
        return -1;
    }

    private void show(int wanted) {
        tab = wanted;
        toTop();
    }

    private void search(String text) {
        query = text;
        toTop();
    }

    private void toTop() {
        first = 0;
        selected = 0;
        selectedId = "";
        filter();
    }

    private boolean hasNote() {
        return selected >= 0;
    }

    Note current() {
        return selected < 0 || selected >= shown.size() ? null : shown.get(selected);
    }

    List<Note> shown() {
        return shown;
    }

    int selected() {
        return selected;
    }

    void select(int index) {
        selected = Math.max(0, Math.min(shown.size() - 1, index));
        selectedId = shown.get(selected).id;
        scrollTo(Math.max(selected - visible + 1, Math.min(selected, first)));
        fillBox();
    }

    /** First line on show, for a list with room for {@code lines} of them. */
    int first(int lines) {
        visible = Math.max(1, lines);
        scrollTo(first);
        return first;
    }

    int first() {
        return first;
    }

    void scrollTo(int line) {
        first = Math.max(0, Math.min(shown.size() - visible, line));
    }

    /** Number of matches while something is searched for, or empty. */
    String matches() {
        return query.trim().isEmpty() ? "" : tr("sentences", number(shown.size()));
    }

    /** Why the list is empty. */
    String emptyText() {
        return tr(!ready ? "loading" : !query.trim().isEmpty() ? "none_found"
                : tab == RECENT ? "none_recent" : tab == EDITED ? "none_edited" : "none_all");
    }

    /** How much there is and what it is good for: pairs of the words before and after a number, around it. */
    List<String[]> summary() {
        List<String[]> parts = new ArrayList<String[]>(3);
        parts.add(around("sentences", number(notes.size())));
        if (bytes >= 0L) {
            parts.add(new String[] {"", size(bytes), ""});
        }
        if (saved >= 0) {
            parts.add(around("saved", saved + "%"));
        }
        return parts;
    }

    private String[] around(String key, String value) {
        String text = tr(key, value);
        int at = text.indexOf(value);
        return at < 0 ? new String[] {text, "", ""}
                : new String[] {text.substring(0, at).trim(), value, text.substring(at + value.length()).trim()};
    }

    private static String size(long bytes) {
        return bytes < 1024L * 1024L ? (bytes + 1023L) / 1024L + " KB"
                : String.format(Locale.ROOT, "%.1f MB", Double.valueOf(bytes / (1024.0D * 1024.0D)));
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", Integer.valueOf(value));
    }

    String kindName(Note note) {
        String name = note.kind == null ? null : kindNames.get(note.kind);
        return name == null ? "" : name;
    }

    static String oneLine(String text) {
        return text.replace('\n', ' ').replace("\u00a7", "");
    }

    private String originalText() {
        Note note = current();
        return note == null ? emptyText() : note.original == null ? unknownHint : oneLine(note.original);
    }

    // ------------------------------------------------------------------ the chosen translation

    private String text() {
        Note note = current();
        if (note == null) {
            return "";
        }
        String unsaved = typed.get(note.id);
        return unsaved == null ? note.translation : unsaved;
    }

    private void type(String text) {
        Note note = current();
        if (note == null) {
            return;
        }
        if (text.equals(note.translation)) {
            typed.remove(note.id);
        } else {
            typed.put(note.id, text);
        }
    }

    private boolean changed() {
        return current() != null && typed.containsKey(current().id);
    }

    private boolean canSave() {
        return asking == null && changed()
                && StoredTranslations.flaw(current(), text()) == StoredTranslations.Flaw.NONE;
    }

    /** What is to be said about the text in the box, or empty. */
    String state() {
        if (!changed()) {
            return current() != null && current().id.equals(failedId) ? tr("again_failed") : "";
        }
        switch (StoredTranslations.flaw(current(), text())) {
            case EMPTY:
                return tr("not_empty");
            case VALUES:
                return tr("keep_values", String.join(" ", StoredTranslations.values(current())));
            case LINES:
                return tr("keep_lines", Integer.toString(StoredTranslations.lines(current())));
            default:
                return tr("unsaved");
        }
    }

    UiTone tone() {
        return changed() ? UiTone.WARNING : UiTone.ERROR;
    }

    String againText() {
        return asking != null && current() != null && current().id.equals(askedId) ? askingCaption : againCaption;
    }

    private void save() {
        Note note = current();
        host.translations().edit(note, text());
        typed.remove(note.id);
        failedId = "";
        inBox = null;
        stale = true;
    }

    private void translateAgain() {
        failedId = "";
        askedId = current().id;
        asking = host.translations().translateAgain(current());
    }

    private void delete() {
        Note note = current();
        host.translations().delete(note);
        typed.remove(note.id);
        stale = true;
    }

    // ------------------------------------------------------------------ clearing

    private void askToClear() {
        final int total = notes.size();
        final int kept = editedCount;
        final boolean[] keep = {kept > 0};
        question = new UiDialog(null, tr("clear_title"), tr("clear_text"), host.translate("gui.cancel"),
                () -> tr("clear_confirm", number(keep[0] ? total - kept : total)), () -> {
                    host.translations().clear(keep[0]);
                    typed.clear();
                    stale = true;
                });
        if (kept > 0) {
            final String on = host.translate(UiTextKeys.onOff(true));
            final String off = host.translate(UiTextKeys.onOff(false));
            question.option = UiRow.toggle("cache-keep", tr("keep_edited", number(kept)), () -> keep[0],
                    () -> keep[0] = !keep[0]).value(() -> keep[0] ? on : off);
        }
    }

    /** @return false when there is nothing to step back from */
    private boolean leave() {
        boolean asked = question != null;
        question = null;
        return asked;
    }

    private String tr(String key, Object... arguments) {
        return host.translate(CACHE + key, arguments);
    }
}
