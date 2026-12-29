package org.universaltranslator.fabric.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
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

    @Inject(method = "addContents", at = @At("TAIL"))
    private void universalTranslator$addSettings(CallbackInfo callback) {
        universalTranslator$settings =
                addRenderableWidget(new LanguageScreenButton((Screen) (Object) this));
    }

    /** Runs at the end of every init and on each resize. */
    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void universalTranslator$placeSettings(CallbackInfo callback) {
        if (universalTranslator$settings != null) {
            universalTranslator$settings.placeInTitle(this.width);
        }
    }
}
