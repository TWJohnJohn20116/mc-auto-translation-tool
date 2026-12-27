package org.universaltranslator.core.ui;

/** Colours of the self-drawn screens. Every colour except the backdrop is fully opaque ARGB. */
public final class UiTheme {
    private static final UiTheme[] DARK = build(false);
    private static final UiTheme[] LIGHT = build(true);

    public final int backdrop;
    public final int panel;
    public final int chrome;
    public final int border;
    public final int rowLine;
    public final int rowHover;
    public final int tabActive;
    public final int control;
    public final int controlHover;
    public final int trackOff;
    public final int knobOff;
    public final int disabledFill;
    public final int accent;
    public final int accentHover;
    public final int onAccent;
    public final int text;
    public final int textMuted;
    public final int textDisabled;
    public final int success;
    public final int warning;
    public final int error;
    public final int errorHover;
    /** The miniature game screen. The game looks the same in either theme, so these do not change. */
    public final int scene;
    public final int sceneLine;
    public final int sceneDash;
    public final int sceneText;
    public final int sceneAccent;

    private UiTheme(boolean light, UiAccent colour) {
        backdrop = light ? 0x70303A44 : 0x90070B10;
        panel = light ? 0xFFF8FAFC : 0xFF0E141B;
        chrome = light ? 0xFFECF0F4 : 0xFF121A23;
        border = light ? 0xFFB7C2CD : 0xFF2A3644;
        rowLine = light ? 0xFFDFE5EA : 0xFF1C2631;
        rowHover = light ? 0xFFE9EFF4 : 0xFF17212C;
        tabActive = light ? 0xFFD9E2EA : 0xFF1B2835;
        control = light ? 0xFFE0E7ED : 0xFF1F2C39;
        controlHover = light ? 0xFFCDD8E1 : 0xFF2C3D4E;
        trackOff = light ? 0xFFA5B2BE : 0xFF3A4958;
        knobOff = light ? 0xFFFFFFFF : 0xFFB8C4CF;
        disabledFill = light ? 0xFFEDF0F3 : 0xFF18212B;
        accent = colour.color(light);
        accentHover = colour.hoverColor(light);
        onAccent = light ? 0xFFFFFFFF : 0xFF0E141B;
        text = light ? 0xFF17212B : 0xFFE6EDF3;
        textMuted = light ? 0xFF465564 : 0xFF9FB0C0;
        textDisabled = light ? 0xFF8794A1 : 0xFF64748A;
        success = light ? 0xFF1B6E36 : 0xFF6BE38A;
        warning = light ? 0xFF7F4C00 : 0xFFFFC46B;
        error = light ? 0xFFAE241D : 0xFFFF7B7B;
        errorHover = light ? 0xFF8A1812 : 0xFFFFA3A3;
        scene = 0xFF22313D;
        sceneLine = 0xFF4A5C6D;
        sceneDash = 0xFF7F92A4;
        sceneText = 0xFFFFFFFF;
        sceneAccent = colour.color(false);
    }

    /** Built once per combination, so reading the theme on every frame costs nothing. */
    static UiTheme of(boolean light, UiAccent accent) {
        return (light ? LIGHT : DARK)[accent.ordinal()];
    }

    private static UiTheme[] build(boolean light) {
        UiAccent[] accents = UiAccent.values();
        UiTheme[] themes = new UiTheme[accents.length];
        for (int index = 0; index < accents.length; index++) {
            themes[index] = new UiTheme(light, accents[index]);
        }
        return themes;
    }

    int tone(UiTone tone) {
        switch (tone) {
            case SUCCESS:
                return success;
            case WARNING:
                return warning;
            case ERROR:
                return error;
            default:
                return textMuted;
        }
    }
}
