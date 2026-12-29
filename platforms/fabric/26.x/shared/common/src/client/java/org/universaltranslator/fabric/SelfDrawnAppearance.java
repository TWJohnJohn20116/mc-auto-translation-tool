package org.universaltranslator.fabric;

import org.universaltranslator.core.ui.UiAppearance;

/** The look shared by the button of the language screen and every self-drawn screen. */
final class SelfDrawnAppearance {
    private SelfDrawnAppearance() {
    }

    static UiAppearance current() {
        FabricConfig config = FabricTranslationRuntime.diagnosticsConfig();
        return config == null ? UiAppearance.DEFAULT : config.appearance();
    }

    /** Takes effect on the next frame and is stored right away, independently of Save. */
    static void change(UiAppearance appearance) {
        FabricTranslationRuntimeBase.updateAppearance(appearance);
    }
}
