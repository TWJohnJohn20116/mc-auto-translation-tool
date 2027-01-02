package org.universaltranslator.core.ui;

/** How the self-drawn screens look: light or dark, and the accent colour. Immutable. */
public final class UiAppearance {
    public static final String THEME_KEY = "ui-theme";
    public static final String ACCENT_KEY = "ui-accent";
    public static final UiAppearance DEFAULT = new UiAppearance(false, UiAccent.CYAN);

    private final boolean light;
    private final UiAccent accent;

    public UiAppearance(boolean light, UiAccent accent) {
        this.light = light;
        this.accent = accent == null ? UiAccent.CYAN : accent;
    }

    /** Anything but "light" is the dark theme, which is what the screens looked like before. */
    public static UiAppearance fromConfig(String theme, String accent) {
        return new UiAppearance(theme != null && "light".equalsIgnoreCase(theme.trim()),
                UiAccent.fromConfig(accent));
    }

    public boolean light() {
        return light;
    }

    public UiAccent accent() {
        return accent;
    }

    public String themeName() {
        return light ? "light" : "dark";
    }

    public UiAppearance withLight(boolean value) {
        return new UiAppearance(value, accent);
    }

    public UiAppearance withAccent(UiAccent value) {
        return new UiAppearance(light, value);
    }

    public UiTheme theme() {
        return UiTheme.of(light, accent);
    }
}
