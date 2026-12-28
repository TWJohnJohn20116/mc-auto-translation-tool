package org.universaltranslator.core.ui;

import org.universaltranslator.core.SettingsDraft;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.TranslationKindPolicy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The eight places of the game that can be switched, over the settings that already existed.
 *
 * <p>The file keeps its three switches and its list of excluded surfaces, because the button screens
 * of the other versions and files edited by hand use them. A single surface named there, such as
 * {@code sign}, makes its card {@link State#PARTIAL} and stays in the list until that card is pressed.
 */
final class ScopeCards {
    enum Area {
        CHAT("chat"),
        SCOREBOARD("scoreboard"),
        PLAYER_LIST("player-list"),
        TITLES("titles"),
        ITEMS("items"),
        WORLD("world"),
        MODS("misc"),
        /**
         * Has no surfaces of its own: its text is the {@link TextKind#OTHER} of {@link #MODS}, drawn
         * by a screen of the game. It can therefore be off alone, but not on alone.
         */
        VANILLA("");

        final String id;
        private final String group;
        private final Set<TextKind> kinds;

        Area(String group) {
            this.id = name().toLowerCase(Locale.ROOT).replace('_', '-');
            this.group = group;
            this.kinds = TranslationKindPolicy.kinds(group);
        }
    }

    enum State { OFF, PARTIAL, ON }

    private final SettingsDraft draft;
    private String parsedFrom;
    private TranslationKindPolicy policy = TranslationKindPolicy.none();

    ScopeCards(SettingsDraft draft) {
        this.draft = draft;
    }

    State state(Area area) {
        if (area == Area.VANILLA) {
            return draft.translateVanilla() && draft.translateOther() && policy().allows(TextKind.OTHER)
                    ? State.ON : State.OFF;
        }
        if (!(area == Area.CHAT ? draft.translateChat() : draft.translateOther())) {
            return State.OFF;
        }
        int excluded = 0;
        for (TextKind kind : area.kinds) {
            excluded += policy().allows(kind) ? 0 : 1;
        }
        return excluded == 0 ? State.ON : excluded == area.kinds.size() ? State.OFF : State.PARTIAL;
    }

    /** Off when it is completely on, completely on otherwise. */
    void press(Area area) {
        set(area, state(area) != State.ON);
    }

    void setAll(boolean on) {
        setChat(on);
        if (draft.translateOther() != on) {
            draft.toggleTranslateOther();
        }
        setVanilla(on);
        draft.setDisabledKinds("");
    }

    private void set(Area area, boolean on) {
        if (area == Area.VANILLA) {
            if (on && !(draft.translateOther() && policy().allows(TextKind.OTHER))) {
                set(Area.MODS, true);
            }
            setVanilla(on);
            return;
        }
        boolean vanilla = state(Area.VANILLA) == State.ON;
        List<String> entries = entries();
        if (area == Area.CHAT) {
            setChat(on);
            if (on) {
                exclude(entries, area, false);
            }
        } else {
            if (on && !draft.translateOther()) {
                // The old switch covers six cards; those that were dark because of it stay dark.
                draft.toggleTranslateOther();
                for (Area other : Area.values()) {
                    if (other != Area.CHAT && other != Area.VANILLA) {
                        exclude(entries, other, true);
                    }
                }
            }
            exclude(entries, area, !on);
        }
        draft.setDisabledKinds(String.join(",", entries));
        if (on) {
            // What was dark before must not light up along with the card that was pressed.
            setVanilla(vanilla);
        }
    }

    private void setChat(boolean on) {
        if (draft.translateChat() != on) {
            draft.toggleTranslateChat();
        }
    }

    private void setVanilla(boolean on) {
        if (draft.translateVanilla() != on) {
            draft.toggleTranslateVanilla();
        }
    }

    private static void exclude(List<String> entries, Area area, boolean excluded) {
        entries.removeIf(entry -> area.kinds.containsAll(TranslationKindPolicy.kinds(entry)));
        if (excluded) {
            entries.add(area.group);
        }
    }

    private List<String> entries() {
        String stored = policy().storageForm();
        List<String> entries = new ArrayList<String>();
        if (!stored.isEmpty()) {
            entries.addAll(Arrays.asList(stored.split(",")));
        }
        return entries;
    }

    /** Asked several times per frame, so the list is only parsed again once it has changed. */
    private TranslationKindPolicy policy() {
        String configured = draft.disabledKinds();
        if (parsedFrom == null || !parsedFrom.equals(configured)) {
            policy = TranslationKindPolicy.parse(configured);
            parsedFrom = configured;
        }
        return policy;
    }
}
