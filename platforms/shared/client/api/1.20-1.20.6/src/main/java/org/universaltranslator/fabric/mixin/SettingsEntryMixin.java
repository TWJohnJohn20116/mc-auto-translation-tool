package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.universaltranslator.fabric.LanguageScreen;
import org.universaltranslator.fabric.LanguageScreenButton;

/** Settings entry in the title of the language screen, which has no search box before Minecraft 1.21.11. */
@Mixin(LanguageSelectScreen.class)
abstract class SettingsEntryMixin extends Screen implements LanguageScreen {
    @Unique
    private LanguageScreenButton universalTranslator$settings;

    protected SettingsEntryMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void universalTranslator$addSettings(CallbackInfo callback) {
        universalTranslator$settings =
                addRenderableWidget(new LanguageScreenButton((Screen) (Object) this));
        universalTranslator$settings.placeInTitle(this.width);
    }

    /** Runs on a resize from Minecraft 1.20.5 on; before that the game sets the whole screen up again. */
    @Inject(method = "repositionElements", at = @At("TAIL"), require = 0)
    private void universalTranslator$placeSettings(CallbackInfo callback) {
        if (universalTranslator$settings != null) {
            universalTranslator$settings.placeInTitle(this.width);
        }
    }
}
