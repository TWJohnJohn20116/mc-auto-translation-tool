package org.universaltranslator.core.ui;

import java.util.Locale;

/**
 * Accent colours of the self-drawn screens.
 *
 * <p>The accent is used both as a fill and as a text colour, so each one has a bright shade for the
 * dark theme and a deep shade for the light theme; one shade could not be readable on both.
 */
public enum UiAccent {
    CYAN("cyan", 0xFF55D6FF, 0xFF8AE4FF, 0xFF0A6F90, 0xFF085A75),
    BLUE("blue", 0xFF7AB0FF, 0xFFA3C9FF, 0xFF2A5CC4, 0xFF214B9F),
    PURPLE("purple", 0xFFB79CFF, 0xFFCDB9FF, 0xFF6A42C1, 0xFF56349F),
    PINK("pink", 0xFFFF8FC4, 0xFFFFB1D6, 0xFFAD2C68, 0xFF8E2255),
    ORANGE("orange", 0xFFFFB05C, 0xFFFFC688, 0xFF984A00, 0xFF7B3C00),
    GREEN("green", 0xFF6BE38A, 0xFF95EDAC, 0xFF1C6F37, 0xFF15592B);

    /** Cached once: {@code values()} clones the whole array on every call. */
    private static final UiAccent[] VALUES = values();

    private final String configName;
    private final int dark;
    private final int darkHover;
    private final int light;
    private final int lightHover;

    UiAccent(String configName, int dark, int darkHover, int light, int lightHover) {
        this.configName = configName;
        this.dark = dark;
        this.darkHover = darkHover;
        this.light = light;
        this.lightHover = lightHover;
    }

    public String configName() {
        return configName;
    }

    public int color(boolean lightTheme) {
        return lightTheme ? light : dark;
    }

    int hoverColor(boolean lightTheme) {
        return lightTheme ? lightHover : darkHover;
    }

    /** Never throws: a hand-edited file must not fail to load over a cosmetic value. */
    public static UiAccent fromConfig(String value) {
        if (value != null) {
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            for (UiAccent accent : VALUES) {
                if (accent.configName.equals(normalized)) {
                    return accent;
                }
            }
        }
        return CYAN;
    }
}
